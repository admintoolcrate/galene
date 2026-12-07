package cc.toolcrate.galene.sound

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MixerTest {
    private val rate = 48_000
    private var seed = 1
    private fun mixer(c: NoiseColour = NoiseColour.Pink) = Mixer(rate, c) { Random(seed++) }

    private fun render(m: Mixer, ms: Int): FloatArray = FloatArray(m.samples(ms)).also { m.render(it) }

    private fun rmsDb(x: FloatArray, from: Int, to: Int): Double {
        var s = 0.0
        for (i in from until to) s += x[i] * x[i]
        return 20 * log10(sqrt(s / (to - from)))
    }

    @Test fun startsSilentThenFadesIn() {
        val m = mixer()
        assertTrue(m.isSilent)
        assertTrue(render(m, 10).all { it == 0f })
        m.fadeTo(1f, Mixer.FADE_MS)
        val out = render(m, 1000)
        assertEquals(1f, m.envelope.value)
        // The first 5 ms are much quieter than the last 100: a fade, not a click.
        val n5 = m.samples(5)
        assertTrue(rmsDb(out, 0, n5) < rmsDb(out, out.size - m.samples(100), out.size) - 20)
    }

    @Test fun fadesOutToSilence() {
        val m = mixer()
        m.fadeTo(1f, 0)
        render(m, 100)
        m.fadeTo(0f, Mixer.FADE_MS)
        assertFalse(m.isSilent)
        render(m, Mixer.FADE_MS)
        assertTrue(m.isSilent)
        assertTrue(render(m, 10).all { it == 0f })
    }

    @Test fun colourChangeCrossfadesWithoutADipOrJump() {
        val m = mixer(NoiseColour.White)
        m.fadeTo(1f, 0)
        render(m, 500)
        m.setColour(NoiseColour.Brown)
        assertEquals(NoiseColour.Brown, m.colour)
        val out = render(m, Mixer.CROSSFADE_MS + 200)
        val win = m.samples(100)
        val levels = (0 until out.size / win).map { rmsDb(out, it * win, (it + 1) * win) }
        val target = 20 * log10(NoiseSource.TARGET_RMS.toDouble())
        levels.forEach { assertTrue("level $it during crossfade", abs(it - target) < 2.5) }
    }

    @Test fun colourChangeWhileSilentIsImmediate() {
        val m = mixer(NoiseColour.White)
        m.setColour(NoiseColour.Violet)
        assertEquals(NoiseColour.Violet, m.colour)
        m.setColour(NoiseColour.Violet) // no-op
        assertEquals(NoiseColour.Violet, m.colour)
    }

    @Test fun rapidColourChangesLandOnTheLast() {
        val m = mixer(NoiseColour.White)
        m.fadeTo(1f, 0)
        m.setColour(NoiseColour.Pink)
        render(m, 100)
        m.setColour(NoiseColour.Blue)
        render(m, Mixer.CROSSFADE_MS + 10)
        assertEquals(NoiseColour.Blue, m.colour)
    }
}
