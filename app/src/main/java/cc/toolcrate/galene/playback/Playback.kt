package cc.toolcrate.galene.playback

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import cc.toolcrate.galene.data.Prefs
import cc.toolcrate.galene.data.Settings
import cc.toolcrate.galene.sound.Mixer
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.Ticker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Status { Stopped, Playing, Paused }

data class PlayerState(
    val status: Status = Status.Stopped,
    val sound: Sound = Sound.Default,
    /** 0..100, as the slider shows it. */
    val volume: Int = Settings.DEFAULT_VOLUME,
    /** The sleep timer's length; 0 is off. */
    val timerMinutes: Int = 0,
    /** Time left on the sleep timer while it's in use (playing or paused), else 0. */
    val timerLeftMs: Long = 0,
    /** The sleep timer is letting the noise go. */
    val fadingOut: Boolean = false,
)

/**
 * The one place that decides what's playing. The screen, the notification, the lock screen,
 * headphone buttons and audio focus all come through here; [PlaybackService] keeps it in the
 * foreground while there's anything to control.
 */
class Playback(
    private val context: Context,
    private val prefs: Prefs?,
    private val engine: Output = EngineSound(NoiseEngine(AssetClips(context.assets))),
    private val ticker: Ticker = Ticker { SystemClock.elapsedRealtime() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val startService: (Context) -> Unit = ::startPlaybackService,
) {
    /** What [Playback] needs from the audio side; tests swap in a fake. */
    interface Output {
        /** Start sounding; false if the phone wouldn't give Galene an audio output. */
        fun start(sound: Sound, fadeMs: Int = Mixer.FADE_MS): Boolean
        fun setSound(sound: Sound)
        fun setVolume(level: Float)
        fun fadeOutAndStop(fadeMs: Int = Mixer.FADE_MS, done: () -> Unit = {})
        /** Get [sound] ready ahead of Play (a recording is decoded), so it starts at once. */
        fun prepare(sound: Sound) {}
    }

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val timer = SleepTimer()
    private var tick: Job? = null
    private var resumeOnFocus = false
    /** Galene may play now. */
    private var hasFocus = false
    /** A focus request is with the system: granted, or lent to another app for a moment. */
    private var focusRequested = false
    private var loaded = prefs == null
    private var loading: Job? = null

    init {
        engine.setVolume(shaped(_state.value.volume))
        if (prefs != null) loading = scope.launch {
            val s = prefs.load()
            // Something already happened while loading: keep what the person chose.
            if (!loaded) {
                loaded = true
                timer.set(s.timerMinutes, ticker.now())
                _state.update { it.copy(sound = s.sound, volume = s.volume, timerMinutes = s.timerMinutes) }
                engine.prepare(s.sound)
                engine.setVolume(shaped(s.volume))
            }
        }
    }

    /**
     * Runs [action] once the last sound, volume and timer have been read: at once if they have.
     * For a press from outside the app (the widget, the notification) after the app was closed,
     * so it plays the last sound and not the default one.
     */
    fun whenLoaded(action: () -> Unit) {
        val job = loading
        if (job == null || job.isCompleted) action() else scope.launch { job.join(); action() }
    }

    fun play() {
        val st = _state.value
        if (st.status == Status.Playing && !st.fadingOut) return
        loaded = true
        if (!requestFocus()) return
        resumeOnFocus = false
        if (!engine.start(st.sound)) {
            // No audio output to be had: stay as we were rather than show a silent "Playing".
            if (st.status == Status.Stopped) abandonFocus()
            return
        }
        if (st.status == Status.Stopped) timer.set(st.timerMinutes, ticker.now())
        if (st.fadingOut) timer.set(st.timerMinutes, ticker.now()) // play again: a fresh timer
        timer.resume(ticker.now())
        _state.update { it.copy(status = Status.Playing, fadingOut = false) }
        refreshTimer()
        startTicking()
        // Android can refuse a foreground service from the background (Android 12 and later);
        // when it's already running, as it is after a pause, nothing is lost.
        runCatching { startService(context) }
    }

    fun pause() {
        // Pause and headphones-out also cancel a pending return from a call.
        resumeOnFocus = false
        if (_state.value.status != Status.Playing) return
        timer.pause(ticker.now())
        tick?.cancel()
        engine.fadeOutAndStop()
        // A pause during the sleep fade is a stop: the timer had already run out.
        if (_state.value.fadingOut) { stop(); return }
        _state.update { it.copy(status = Status.Paused) }
        refreshTimer()
    }

    fun stop() {
        if (_state.value.status == Status.Stopped) return
        tick?.cancel()
        timer.reset()
        resumeOnFocus = false
        engine.fadeOutAndStop()
        abandonFocus()
        _state.update { it.copy(status = Status.Stopped, fadingOut = false, timerLeftMs = 0) }
    }

    fun toggle() = if (_state.value.status == Status.Playing && !_state.value.fadingOut) pause() else play()

    fun selectSound(sound: Sound) {
        loaded = true
        _state.update { it.copy(sound = sound) }
        if (_state.value.status == Status.Playing) engine.setSound(sound) else engine.prepare(sound)
        save()
    }

    fun nextSound() = selectSound(_state.value.sound.next())
    fun previousSound() = selectSound(_state.value.sound.previous())

    fun setVolume(volume: Int) {
        loaded = true
        val v = volume.coerceIn(0, 100)
        _state.update { it.copy(volume = v) }
        engine.setVolume(shaped(v))
    }

    /** Saved when the slider is let go, not on every step. */
    fun volumeSettled() = save()

    fun setTimer(minutes: Int) {
        loaded = true
        val st = _state.value
        timer.set(minutes, ticker.now())
        if (st.status == Status.Playing) timer.resume(ticker.now())
        _state.update { it.copy(timerMinutes = timer.minutes) }
        if (st.fadingOut) {
            // A new choice during the sleep fade: bring the noise back and start again.
            engine.start(st.sound)
            _state.update { it.copy(fadingOut = false) }
        }
        refreshTimer()
        if (_state.value.status == Status.Playing) startTicking()
        save()
    }

    /** Headphones came out: pause rather than suddenly play from the speaker. */
    fun becomingNoisy() = pause()

    private fun refreshTimer() {
        val st = _state.value
        val left = if (st.status == Status.Stopped || !timer.isSet) 0 else timer.remaining(ticker.now())
        _state.update { it.copy(timerLeftMs = left) }
    }

    /** True while the once-a-second check runs; for tests. */
    internal val ticking: Boolean get() = tick?.isActive == true

    /**
     * The once-a-second check, only while playing with the sleep timer on: without a timer
     * there's nothing to count, so the phone isn't woken every second all night.
     */
    private fun startTicking() {
        tick?.cancel()
        if (!timer.isSet) return
        tick = scope.launch {
            while (isActive) {
                onTick()
                delay(TICK_MS)
            }
        }
    }

    /** Once a second while playing; public so tests can step it. */
    internal fun onTick() {
        val st = _state.value
        if (st.status != Status.Playing) return
        refreshTimer()
        val left = timer.remaining(ticker.now())
        if (timer.isSet && !st.fadingOut && left <= Mixer.SLEEP_FADE_MS) {
            _state.update { it.copy(fadingOut = true) }
            engine.fadeOutAndStop(left.toInt().coerceAtLeast(Mixer.FADE_MS)) {
                if (_state.value.fadingOut) stop()
            }
        }
    }

    private fun save() {
        val p = prefs ?: return
        val st = _state.value
        scope.launch { p.save(Settings(st.sound, st.volume, st.timerMinutes)) }
    }

    // Audio focus: another app's sound (a call, a video) pauses Galene; a short interruption
    // brings it back after.
    private val audioManager by lazy { context.getSystemService(AudioManager::class.java) }
    private val focusRequest by lazy {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setOnAudioFocusChangeListener { change -> scope.launch { onFocusChange(change) } }
            .build()
    }

    private fun requestFocus(): Boolean {
        if (hasFocus) return true
        val am = audioManager ?: return true
        // While a call has the sound, this is refused and Galene stays quiet.
        hasFocus = am.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (hasFocus) focusRequested = true
        return hasFocus
    }

    private fun abandonFocus() {
        if (focusRequested) audioManager?.abandonAudioFocusRequest(focusRequest)
        focusRequested = false
        hasFocus = false
    }

    /** Called by Android when another app takes or gives back the sound; public for tests. */
    internal fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Another app's for good: pause, and don't come back on our own.
                resumeOnFocus = false
                pause()
                abandonFocus()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Pressing Play during a call must ask again, not play over it.
                hasFocus = false
                if (_state.value.status == Status.Playing && !_state.value.fadingOut) {
                    pause(); resumeOnFocus = true
                } else if (_state.value.fadingOut) {
                    stop()
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasFocus = true
                if (resumeOnFocus && _state.value.status == Status.Paused) play()
                resumeOnFocus = false
            }
        }
    }

    companion object {
        private const val TICK_MS = 1000L

        /** The slider is linear to the eye; the ear hears loudness roughly as the square. */
        fun shaped(volume: Int): Float {
            val v = volume.coerceIn(0, 100) / 100f
            return v * v
        }
    }
}

private class EngineSound(private val e: NoiseEngine) : Playback.Output {
    override fun start(sound: Sound, fadeMs: Int): Boolean = e.start(sound, fadeMs)
    override fun setSound(sound: Sound) = e.setSound(sound)
    override fun setVolume(level: Float) = e.setVolume(level)
    override fun fadeOutAndStop(fadeMs: Int, done: () -> Unit) = e.fadeOutAndStop(fadeMs, done)
    override fun prepare(sound: Sound) = e.prepare(sound)
}

private fun startPlaybackService(context: Context) {
    ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
}
