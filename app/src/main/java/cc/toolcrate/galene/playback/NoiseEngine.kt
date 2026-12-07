package cc.toolcrate.galene.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.os.Process
import cc.toolcrate.galene.sound.ClipLibrary
import cc.toolcrate.galene.sound.Mixer
import cc.toolcrate.galene.sound.Sound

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
    private var thread: Thread? = null
    @Volatile private var running = false
    private var onSilent: (() -> Unit)? = null
    private var volume = 1f

    val isRunning: Boolean get() = running

    /** Start (or keep going) with [sound], fading in over [fadeMs]. */
    fun start(sound: Sound, fadeMs: Int = Mixer.FADE_MS) {
        synchronized(lock) {
            onSilent = null
            val m = mixer
            if (running && m != null) {
                m.setSound(sound)
                m.fadeTo(1f, fadeMs)
                return
            }
            val fresh = Mixer(sampleRate, sound, clips = clips).also { it.fadeTo(1f, fadeMs) }
            mixer = fresh
            val t = buildTrack()
            t.setVolume(volume)
            track = t
            running = true
            t.play()
            thread = Thread({ loop(t, fresh) }, "galene-noise").also { it.start() }
        }
    }

    fun setSound(sound: Sound) {
        synchronized(lock) { mixer?.setSound(sound) }
    }

    /** Speaker level, 0..1 (already shaped for the ear by the caller). Takes effect at once. */
    fun setVolume(level: Float) {
        synchronized(lock) {
            volume = level.coerceIn(0f, 1f)
            track?.setVolume(volume)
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

    /** Stop at once, without a fade (the service is going away). */
    fun release() {
        synchronized(lock) { running = false; onSilent = null }
        thread?.join(500)
        thread = null
    }

    private fun loop(t: AudioTrack, m: Mixer) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val buf = FloatArray(CHUNK * 2) // stereo, interleaved
        try {
            while (running) {
                var finished: (() -> Unit)? = null
                synchronized(lock) {
                    m.render(buf)
                    if (m.isSilent && onSilent != null) {
                        finished = onSilent; onSilent = null; running = false
                    }
                }
                t.write(buf, 0, buf.size, AudioTrack.WRITE_BLOCKING)
                finished?.let { cb ->
                    // Let what's already queued (all fading or silent) play out, then let go.
                    t.stop()
                    main.post(cb)
                }
            }
        } finally {
            runCatching { t.pause(); t.flush() }
            t.release()
            synchronized(lock) {
                if (track === t) { track = null; mixer = null }
            }
        }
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
    }
}
