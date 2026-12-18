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
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Mixer
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.Ticker
import cc.toolcrate.galene.sound.Tone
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
    /** The mix chosen, when there is one with [sound] as its lead; see [mix]. */
    val layers: Mix? = null,
    /** The saved mixes, in the order they were saved. */
    val presets: List<Preset> = emptyList(),
    val tone: Tone = Tone.Original,
    val sleepFadeSeconds: Int = SleepTimer.DEFAULT_FADE_SECONDS,
    val soloLayer: Sound? = null,
) {
    /**
     * Everything playing. [sound] is its lead; a state given only a sound (or copied with a new
     * one) plays that sound alone, so the two can never disagree.
     */
    val mix: Mix get() = layers?.takeIf { it.lead == sound } ?: Mix.solo(sound)

    /** Temporary isolation is never written to preferences or presets. */
    val audibleMix: Mix get() = mix.audition(soloLayer)

    /** Every preset: the person's own first, then the ready-made ones. */
    val allPresets: List<Preset> get() = presets + Preset.ReadyMade
    /** The preset this mix is, if it's one of them. */
    val preset: Preset? get() = allPresets.firstOrNull { it.mix == mix }
    /** What to call what's playing: the preset's name, or the sounds in it. */
    val title: String get() = preset?.name ?: mix.name
    /** The same, shorter where it can be ("Brown", not "Brown noise"): the home page's big name. */
    val shortTitle: String get() = preset?.name ?: mix.shortName
}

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
        fun start(mix: Mix, fadeMs: Int = Mixer.FADE_MS): Boolean
        fun setMix(mix: Mix)
        fun setVolume(level: Float)
        fun setTone(tone: Tone) {}
        fun fadeOutAndStop(fadeMs: Int = Mixer.FADE_MS, done: () -> Unit = {})
        /** Get [mix] ready ahead of Play (recordings are decoded), so it starts at once. */
        fun prepare(mix: Mix) {}
    }

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val timer = SleepTimer()
    private var tick: Job? = null
    // An old completion may arrive after playback restarts and a second fade begins.
    private var fadeGeneration = 0L
    private var resumeOnFocus = false
    /** Galene may play now. */
    private var hasFocus = false
    /** A focus request is with the system: granted, or lent to another app for a moment. */
    private var focusRequested = false
    private var loaded = prefs == null
    private var loading: Job? = null

    init {
        engine.setVolume(shaped(_state.value.volume))
        engine.setTone(_state.value.tone)
        if (prefs != null) loading = scope.launch {
            val s = prefs.load()
            // Something already happened while loading: keep what the person chose.
            if (!loaded) {
                loaded = true
                timer.set(s.timerMinutes, ticker.now())
                _state.update { it.copy(sound = s.mix.lead, layers = s.mix, volume = s.volume, timerMinutes = s.timerMinutes, tone = s.tone, sleepFadeSeconds = s.sleepFadeSeconds) }
                engine.prepare(s.mix)
                engine.setVolume(shaped(s.volume))
                engine.setTone(s.tone)
            }
            val saved = prefs.loadPresets()
            _state.update { if (it.presets.isEmpty()) it.copy(presets = saved) else it }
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
        if (!engine.start(st.audibleMix)) {
            // No audio output to be had: stay as we were rather than show a silent "Playing".
            if (st.status == Status.Stopped) abandonFocus()
            return
        }
        if (st.status == Status.Stopped) timer.set(st.timerMinutes, ticker.now())
        if (st.fadingOut) {
            fadeGeneration++
            timer.set(st.timerMinutes, ticker.now()) // play again: a fresh timer
        }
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
        fadeGeneration++
        timer.reset()
        resumeOnFocus = false
        engine.fadeOutAndStop()
        abandonFocus()
        _state.update { it.copy(status = Status.Stopped, fadingOut = false, timerLeftMs = 0, soloLayer = null) }
    }

    fun toggle() = if (_state.value.status == Status.Playing && !_state.value.fadingOut) pause() else play()

    /** Play [sound] alone. */
    fun selectSound(sound: Sound) = setMix(Mix.solo(sound))

    /** Play [mix]: what's new fades in, what's gone fades out. Never starts playback by itself. */
    fun setMix(mix: Mix) = setMix(mix, keep = true, preserveSolo = false)

    /** [keep]: save it now; a level slider saves only when it's let go ([levelSettled]). */
    private fun setMix(mix: Mix, keep: Boolean, preserveSolo: Boolean = true) {
        loaded = true
        val old = _state.value
        val solo = old.soloLayer?.takeIf { preserveSolo && it in mix }
        if (mix == old.mix && solo == old.soloLayer) return
        _state.update { it.copy(sound = mix.lead, layers = mix, soloLayer = solo) }
        applyAudibleMix()
        if (keep) save()
    }

    private fun applyAudibleMix() {
        val st = _state.value
        if (st.status == Status.Playing) engine.setMix(st.audibleMix) else engine.prepare(st.audibleMix)
    }

    fun toggleMute(sound: Sound) {
        val st = _state.value
        val layer = st.mix.layers.firstOrNull { it.sound == sound } ?: return
        setMix(st.mix.withMute(sound, !layer.muted), keep = true)
    }

    fun setBalance(sound: Sound, balance: Int) =
        setMix(_state.value.mix.withBalance(sound, balance), keep = false)

    fun toggleSolo(sound: Sound) {
        val st = _state.value
        if (sound !in st.mix || st.mix.isSolo) return
        _state.update { it.copy(soloLayer = if (st.soloLayer == sound) null else sound) }
        applyAudibleMix()
    }

    fun clearSolo() {
        if (_state.value.soloLayer == null) return
        _state.update { it.copy(soloLayer = null) }
        applyAudibleMix()
    }

    /** Add [sound] to the mix, or take it out. */
    fun toggleSound(sound: Sound) = setMix(_state.value.mix.toggled(sound))

    fun setLevel(sound: Sound, level: Int) = setMix(_state.value.mix.withLevel(sound, level), keep = false)

    fun levelSettled() = save()

    /** The colour scale and the sea line: set the mix's noise colour. */
    fun tuneColour(colour: Sound) = setMix(_state.value.mix.withColour(colour))

    /** Tap a preset: its mix, playing at once (unlike tuning, this is asking for sound). */
    fun playPreset(preset: Preset) {
        setMix(preset.mix)
        play()
    }

    /**
     * Next and previous (notification, headphones): through the person's presets when there are
     * any, else the ready-made ones.
     */
    fun nextSound() = step(+1)
    fun previousSound() = step(-1)

    private fun step(by: Int) {
        val st = _state.value
        val list = st.presets.ifEmpty { Preset.ReadyMade }
        val i = list.indexOfFirst { it.mix == st.mix }
        val n = list.size
        val next = if (i < 0) (if (by > 0) 0 else n - 1) else (i + by + n) % n
        setMix(list[next].mix)
    }

    /** Keep the current mix as [name]; a preset with the same name is replaced. */
    fun savePreset(name: String) {
        val clean = Preset.cleanName(name).ifEmpty { _state.value.mix.name }
        val st = _state.value
        val index = st.presets.indexOfFirst { it.name.equals(clean, ignoreCase = true) }
        if (index >= 0) {
            setPresets(st.presets.toMutableList().apply { set(index, Preset(clean, st.mix)) })
        } else if (st.presets.size < Preset.MAX) {
            setPresets(st.presets + Preset(clean, st.mix))
        }
    }

    /**
     * Rename a personal preset, optionally replacing its contents with the current mix.
     * Keep its position; neither edit starts playback or changes the live mix.
     * Reject stale entries, empty names and case-insensitive collisions.
     */
    fun editPreset(preset: Preset, name: String, useCurrentMix: Boolean) {
        if (preset.readyMade) return
        val st = _state.value
        val index = st.presets.indexOf(preset)
        val clean = Preset.cleanName(name)
        if (index < 0 || clean.isEmpty() || st.presets.withIndex().any {
                it.index != index && it.value.name.equals(clean, ignoreCase = true)
            }) return
        val edited = preset.copy(name = clean, mix = if (useCurrentMix) st.mix else preset.mix)
        setPresets(st.presets.toMutableList().apply { set(index, edited) })
    }

    fun deletePreset(preset: Preset) { if (!preset.readyMade) setPresets(_state.value.presets - preset) }

    private fun setPresets(list: List<Preset>) {
        _state.update { it.copy(presets = list) }
        val p = prefs ?: return
        scope.launch { p.savePresets(list) }
    }

    fun setVolume(volume: Int) {
        loaded = true
        val v = volume.coerceIn(0, 100)
        _state.update { it.copy(volume = v) }
        engine.setVolume(shaped(v))
    }

    /** Saved when the slider is let go, not on every step. */
    fun volumeSettled() = save()

    fun setTone(tone: Tone) {
        loaded = true
        _state.update { it.copy(tone = tone) }
        engine.setTone(tone)
        save()
    }

    /** Change the next sleep fade without restarting or extending the active timer. */
    fun setSleepFade(seconds: Int) {
        loaded = true
        _state.update { it.copy(sleepFadeSeconds = SleepTimer.fadeSeconds(seconds)) }
        save()
        // If a fade is already underway, keep its original end time and envelope.
        if (_state.value.status == Status.Playing && !_state.value.fadingOut) onTick()
    }

    fun setTimer(minutes: Int) {
        loaded = true
        val st = _state.value
        timer.set(minutes, ticker.now())
        if (st.status == Status.Playing) timer.resume(ticker.now())
        _state.update { it.copy(timerMinutes = timer.minutes) }
        if (st.fadingOut) {
            // A new choice during the sleep fade: bring the noise back and start again.
            fadeGeneration++
            engine.start(st.audibleMix)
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
        if (timer.isSet && !st.fadingOut && left <= st.sleepFadeSeconds * 1000L) {
            val generation = ++fadeGeneration
            _state.update { it.copy(fadingOut = true) }
            // Never extend a short timer to the full selected fade duration.
            engine.fadeOutAndStop(left.toInt().coerceAtLeast(Mixer.FADE_MS)) {
                if (fadeGeneration == generation && _state.value.fadingOut) stop()
            }
        }
    }

    private fun save() {
        val p = prefs ?: return
        val st = _state.value
        scope.launch { p.save(Settings(st.mix.lead, st.volume, st.timerMinutes, st.mix, st.tone, st.sleepFadeSeconds)) }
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
    override fun start(mix: Mix, fadeMs: Int): Boolean = e.start(mix, fadeMs)
    override fun setMix(mix: Mix) = e.setMix(mix)
    override fun setVolume(level: Float) = e.setVolume(level)
    override fun setTone(tone: Tone) = e.setTone(tone)
    override fun fadeOutAndStop(fadeMs: Int, done: () -> Unit) = e.fadeOutAndStop(fadeMs, done)
    override fun prepare(mix: Mix) = e.prepare(mix)
}

private fun startPlaybackService(context: Context) {
    ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
}
