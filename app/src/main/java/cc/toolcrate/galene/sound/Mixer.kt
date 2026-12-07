package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Makes the stream: the current colour, an equal-power crossfade when the colour changes,
 * and an overall fade [envelope] for starting, pausing, stopping and the sleep timer's end.
 * Pure Kotlin, so tests can listen to exactly what the speaker would get.
 *
 * Not thread-safe by itself; [cc.toolcrate.galene.playback.NoiseEngine] guards it.
 */
class Mixer(
    val sampleRate: Int,
    colour: NoiseColour,
    private val random: () -> Random = { Random.Default },
) {
    private var current = NoiseSource(colour, random())
    private var incoming: NoiseSource? = null
    private var xfadeAt = 0
    private var xfadeLength = 0

    /** Overall gain, 0..1. Starts silent; call [fadeTo] to bring it in. */
    val envelope = Ramp(0f)

    val colour: NoiseColour get() = incoming?.colour ?: current.colour

    /** Silent and staying silent: safe to stop the audio output. */
    val isSilent: Boolean get() = envelope.value == 0f && !envelope.isMoving

    fun samples(ms: Int): Int = (sampleRate.toLong() * ms / 1000).toInt()

    fun fadeTo(target: Float, ms: Int) = envelope.moveTo(target.coerceIn(0f, 1f), samples(ms))

    /** Switch colour by crossfading over [ms]. Switching again mid-crossfade starts from the newer one. */
    fun setColour(next: NoiseColour, ms: Int = CROSSFADE_MS) {
        if (next == colour) return
        incoming?.let { current = it } // a crossfade in progress: jump to its target
        if (isSilent) {
            current = NoiseSource(next, random()); incoming = null; return
        }
        incoming = NoiseSource(next, random())
        xfadeAt = 0
        xfadeLength = samples(ms).coerceAtLeast(1)
    }

    fun render(out: FloatArray, count: Int = out.size) {
        for (i in 0 until count) {
            val inc = incoming
            val s = if (inc == null) {
                current.next()
            } else {
                // Unrelated noises crossfaded with sin/cos keep a steady power (sin² + cos² = 1).
                val t = xfadeAt.toFloat() / xfadeLength
                val a = (PI / 2 * t).toFloat()
                val v = current.next() * cos(a) + inc.next() * sin(a)
                if (++xfadeAt >= xfadeLength) {
                    current = inc; incoming = null
                }
                v
            }
            out[i] = s * envelope.next()
        }
    }

    companion object {
        const val FADE_MS = 500
        const val CROSSFADE_MS = 1200
        /** The sleep timer lets the noise go gently. */
        const val SLEEP_FADE_MS = 20_000
    }
}
