package cc.toolcrate.galene.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.Process
import cc.toolcrate.galene.sound.ClipLibrary
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Mixer
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.Tone

/**
 * Streams sound to the speaker, made a little at a time (recordings come decoded from
 * [clips]). One [AudioTrack] and one thread exist only while there's sound;
 * pausing and stopping fade out, then release both.
 */
class NoiseEngine(
    private val clips: ClipLibrary = ClipLibrary.None,
    private val sampleRate: Int = SAMPLE_RATE,
) {
    private val lock = Object()
    private val main = Handler(Looper.getMainLooper())
    private var mixer: Mixer? = null
    private var track: AudioTrack? = null
    @Volatile private var running = false
    private var onSilent: (() -> Unit)? = null
    @Volatile private var volume = 1f
    private var tone = Tone.Original

    /**
     * Start (or keep going) with [mix], fading in over [fadeMs]. False if Android wouldn't
     * give an audio output (it can refuse when the audio system is busy or restarting).
     */
    fun start(sound: Sound, fadeMs: Int = Mixer.FADE_MS): Boolean = start(Mix.solo(sound), fadeMs)

    fun start(mix: Mix, fadeMs: Int = Mixer.FADE_MS): Boolean {
        synchronized(lock) {
            onSilent = null
            val m = mixer
            if (running && m != null) {
                m.setMix(mix)
                m.fadeTo(1f, fadeMs)
                return true
            }
            val t = openTrack() ?: return false
            val fresh = Mixer(sampleRate, mix, clips = clips).also {
                it.setVolume(volume, 0)
                it.setTone(tone, 0)
                it.fadeTo(1f, fadeMs)
            }
            mixer = fresh
            track = t
            running = true
            Thread({ loop(t, fresh) }, "galene-noise").start()
            return true
        }
    }

    /** A playing track, or null if Android refused one. Volume is applied in the mixer. */
    private fun openTrack(): AudioTrack? {
        var t: AudioTrack? = null
        return try {
            buildTrack().also { t = it; it.play() }
        } catch (e: RuntimeException) {
            t?.let { runCatching { it.release() } }
            null
        }
    }

    /**
     * Start decoding [sound] if it's a recording, so Play is heard at once instead of after
     * the decode. Synthesized sounds need nothing.
     */
    fun prepare(sound: Sound) {
        if (sound.recording != null) clips.clip(sound)
    }

    fun prepare(mix: Mix) = mix.sounds.forEach(::prepare)

    fun setSound(sound: Sound) = setMix(Mix.solo(sound))

    fun setMix(mix: Mix) {
        synchronized(lock) { mixer?.setMix(mix) }
    }

    /** Speaker level, 0..1 (already shaped for the ear by the caller), with a short ramp. */
    fun setVolume(level: Float) {
        synchronized(lock) {
            volume = level.coerceIn(0f, 1f)
            mixer?.setVolume(volume)
        }
    }

    fun setTone(value: Tone) {
        synchronized(lock) {
            tone = value
            mixer?.setTone(value)
        }
    }

    /** Fade out over [fadeMs], then release the output and call [done] on the main thread. */
    fun fadeOutAndStop(fadeMs: Int = Mixer.FADE_MS, done: () -> Unit = {}) {
        synchronized(lock) {
            val m = mixer
            if (!running || m == null) { main.post(done); return }
            onSilent = done
            m.fadeTo(0f, fadeMs)
        }
    }

    private fun loop(first: AudioTrack, m: Mixer) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        var t = first
        val buf = FloatArray(CHUNK * 2) // stereo, interleaved
        try {
            while (true) {
                var finished: (() -> Unit)? = null
                synchronized(lock) {
                    if (!running || mixer !== m) return
                    m.render(buf)
                    if (m.isSilent && onSilent != null) {
                        finished = onSilent; onSilent = null; running = false
                    }
                }
                val written = writeAllSamples(buf.size) { offset, count ->
                    t.write(buf, offset, count, AudioTrack.WRITE_BLOCKING)
                }
                if (!written) {
                    // The output went away (the audio system restarted, the route changed):
                    // a new one, rather than spinning on a dead one.
                    val cb = finished
                    if (cb != null) { main.post(cb); break }
                    val next = replace(t, m)
                    if (next == null) {
                        val callback = synchronized(lock) {
                            if (mixer === m) {
                                running = false
                                onSilent.also { onSilent = null }
                            } else null
                        }
                        callback?.let { main.post(it) }
                        break
                    }
                    t = next
                    continue
                }
                finished?.let { cb ->
                    // Let the end of the fade play out: queue a buffer's worth of silence behind
                    // it, so letting go of the track below drops only silence, never the fade.
                    buf.fill(0f)
                    var frames = t.bufferSizeInFrames
                    while (frames > 0) {
                        val n = minOf(frames, CHUNK)
                        if (!writeAllSamples(n * 2) { offset, count ->
                                t.write(buf, offset, count, AudioTrack.WRITE_BLOCKING)
                            }) break
                        frames -= n
                    }
                    main.post(cb)
                }
                if (finished != null) break
            }
        } finally {
            runCatching { t.pause(); t.flush() }
            runCatching { t.release() }
            synchronized(lock) {
                if (mixer === m) { track = null; mixer = null; running = false }
            }
        }
    }

    /** Let [old] go and open a new track, trying again every little while until one comes. */
    private fun replace(old: AudioTrack, owner: Mixer): AudioTrack? {
        runCatching { old.release() }
        while (synchronized(lock) { running && mixer === owner && onSilent == null }) {
            try {
                Thread.sleep(RETRY_MS)
            } catch (e: InterruptedException) {
                return null
            }
            if (!synchronized(lock) { running && mixer === owner && onSilent == null }) return null
            val fresh = openTrack() ?: continue
            synchronized(lock) {
                if (running && mixer === owner && track === old && onSilent == null) {
                    track = fresh
                    return fresh
                }
            }
            runCatching { fresh.release() }
            return null
        }
        return null
    }

    private fun buildTrack(): AudioTrack {
        val min = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_FLOAT)
        // About a quarter of a second queued: enough to ride out a busy moment with the screen
        // off, short enough that pause and volume feel immediate.
        val bytes = maxOf(min, sampleRate / 4 * 8) // a quarter second of stereo float
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    companion object {
        /** The recordings are prepared at this rate too. */
        const val SAMPLE_RATE = 48_000
        private const val CHUNK = 1024
        private const val RETRY_MS = 250L
    }
}
