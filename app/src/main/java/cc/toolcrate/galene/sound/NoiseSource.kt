package cc.toolcrate.galene.sound

import kotlin.random.Random

/**
 * Endless noise of one sound, made sample by sample from random numbers. The filters are the
 * same ones toolcrate.cc's noise generator uses (Paul Kellet's pink filter, a leaky integrator
 * for brown, a first difference for blue and violet). [gain] evens out loudness, so switching
 * sound doesn't jump: every sound comes out at about the same RMS level ([TARGET_RMS]).
 */
class NoiseSource(val sound: Sound, private val random: Random = Random.Default) : Source {
    init { require(sound.category == Category.Noise) { "$sound is not a noise colour" } }

    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f; private var b3 = 0f
    private var b4 = 0f; private var b5 = 0f; private var b6 = 0f
    private var prevPink = 0f
    private var prevWhite = 0f
    private var brown = 0f
    private val gain = GAINS.getValue(sound)

    private fun white(): Float = random.nextFloat() * 2f - 1f

    private fun pink(white: Float): Float {
        b0 = 0.99886f * b0 + white * 0.0555179f
        b1 = 0.99332f * b1 + white * 0.0750759f
        b2 = 0.96900f * b2 + white * 0.1538520f
        b3 = 0.86650f * b3 + white * 0.3104856f
        b4 = 0.55000f * b4 + white * 0.5329522f
        b5 = -0.7616f * b5 - white * 0.0168980f
        val out = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f
        b6 = white * 0.115926f
        return out
    }

    /** Noise colours are the same in both ears, as in the web tool. */
    override var left = 0f; private set
    override var right = 0f; private set

    override fun step() {
        left = next(); right = left
    }

    /** One sample, roughly in -1..1 (clamped there). */
    fun next(): Float {
        val w = white()
        val raw = when (sound) {
            Sound.White -> w
            Sound.Pink -> pink(w)
            Sound.Blue -> {
                // Differencing shifts the slope by +6 dB/octave: pink (-3) becomes blue (+3).
                val p = pink(w)
                val d = p - prevPink
                prevPink = p
                d
            }
            Sound.Brown -> {
                brown = (brown + 0.02f * w) / 1.02f
                brown
            }
            Sound.Violet -> {
                val d = w - prevWhite
                prevWhite = w
                d
            }
            else -> 0f
        }
        return (raw * gain).coerceIn(-1f, 1f)
    }

    fun fill(out: FloatArray, from: Int = 0, to: Int = out.size) {
        for (i in from until to) out[i] = next()
    }

    companion object {
        /** About -17 dBFS: leaves room for peaks, loud enough at full volume. */
        const val TARGET_RMS = 0.14f

        // Measured RMS of each raw filter output (NoiseSourceTest checks they still hold):
        // white 0.577, pink 1.755, brown 0.0573, blue 1.047 (pink differenced), violet 0.816.
        private val GAINS = mapOf(
            Sound.White to TARGET_RMS / 0.5774f,
            Sound.Pink to TARGET_RMS / 1.755f,
            Sound.Brown to TARGET_RMS / 0.0573f,
            Sound.Blue to TARGET_RMS / 1.047f,
            Sound.Violet to TARGET_RMS / 0.8165f,
        )
    }
}
