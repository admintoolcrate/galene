package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Makes the stream: the current sound, an equal-power crossfade when the sound changes,
 * and an overall fade [envelope] for starting, pausing, stopping and the sleep timer's end.
 * Pure Kotlin, so tests can listen to exactly what the speaker would get.
 *
 * Not thread-safe by itself; [cc.toolcrate.galene.playback.NoiseEngine] guards it.
 */
class Mixer(
    val sampleRate: Int,
    sound: Sound,
    private val random: () -> Random = { Random.Default },
    private val clips: ClipLibrary = ClipLibrary.None,
) {
    private var current = Playing(sound)
    private var incoming: Playing? = null
    private var xfadeAt = 0
    private var xfadeLength = 0

    /** Overall gain, 0..1. Starts silent; call [fadeTo] to bring it in. */
    val envelope = Ramp(0f)

    /** A source and the sound it makes. */
    private inner class Playing(val sound: Sound) {
        val source = sound.source(sampleRate, random(), clips)
    }

    val sound: Sound get() = incoming?.sound ?: current.sound

    /** Silent and staying silent: safe to stop the audio output. */
    val isSilent: Boolean get() = envelope.value == 0f && !envelope.isMoving

    fun samples(ms: Int): Int = (sampleRate.toLong() * ms / 1000).toInt()

    fun fadeTo(target: Float, ms: Int) = envelope.moveTo(target.coerceIn(0f, 1f), samples(ms))

    /** Switch sound by crossfading over [ms]. Switching again mid-crossfade starts from the newer one. */
    fun setSound(next: Sound, ms: Int = CROSSFADE_MS) {
        if (next == sound) return
        incoming?.let { current = it } // a crossfade in progress: jump to its target
        if (isSilent) {
            current = Playing(next); incoming = null; return
        }
        incoming = Playing(next)
        xfadeAt = 0
        xfadeLength = samples(ms).coerceAtLeast(1)
    }

    /** Fill [out] with [frames] stereo frames, interleaved left, right. */
    fun render(out: FloatArray, frames: Int = out.size / 2) {
        for (i in 0 until frames) {
            val cur = current.source
            cur.step()
            var l = cur.left
            var r = cur.right
            val inc = incoming
            if (inc != null) {
                // Unrelated sounds crossfaded with sin/cos keep a steady power (sin² + cos² = 1).
                val t = xfadeAt.toFloat() / xfadeLength
                val a = (PI / 2 * t).toFloat()
                val fo = cos(a); val fi = sin(a)
                inc.source.step()
                l = l * fo + inc.source.left * fi
                r = r * fo + inc.source.right * fi
                if (++xfadeAt >= xfadeLength) {
                    current = inc; incoming = null
                }
            }
            val g = envelope.next()
            out[2 * i] = l * g
            out[2 * i + 1] = r * g
        }
    }

    companion object {
        const val FADE_MS = 500
        const val CROSSFADE_MS = 1200
        /** The sleep timer lets the noise go gently. */
        const val SLEEP_FADE_MS = 20_000
    }
}
