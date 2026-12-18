package cc.toolcrate.galene.sound

/** Optional playback EQ; original is the unmodified mix, never a boost. */
enum class Tone(val key: String) {
    Original("original"), Soft("soft"), Deep("deep");

    companion object {
        fun fromKey(key: String?): Tone = entries.firstOrNull { it.key == key } ?: Original
    }
}

/**
 * Two continuously fed low-pass filters per channel, blended with the dry signal.
 * Interpolating weights (rather than changing filter coefficients) keeps the output
 * smooth during rapid changes. All weights are nonnegative and sum to one.
 */
internal class ToneFilter(rate: Int) {
    private val softL = OnePole(rate, 2400f); private val softR = OnePole(rate, 2400f)
    private val deepL = OnePole(rate, 650f); private val deepR = OnePole(rate, 650f)
    private val soft = Ramp(0f)
    private val deep = Ramp(0f)
    var left = 0f; private set
    var right = 0f; private set

    fun set(tone: Tone, frames: Int) {
        soft.moveTo(if (tone == Tone.Soft) 0.75f else 0f, frames)
        deep.moveTo(if (tone == Tone.Deep) 0.90f else 0f, frames)
    }

    fun process(l: Float, r: Float) {
        val s = soft.next()
        val d = deep.next()
        val dry = 1f - s - d
        left = dry * l + s * softL.process(l) + d * deepL.process(l)
        right = dry * r + s * softR.process(r) + d * deepR.process(r)
    }
}
