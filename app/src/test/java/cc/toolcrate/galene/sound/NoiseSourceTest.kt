package cc.toolcrate.galene.sound

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoiseSourceTest {
    private val rate = 48_000
    private val bands = listOf(250.0, 500.0, 1000.0, 2000.0, 4000.0)

    private fun slopeOf(c: NoiseColour): Double {
        val src = NoiseSource(c, Random(7))
        return Spectrum.slope(Spectrum.power(src::next), rate, bands)
    }

    @Test fun eachColourHasItsSlope() {
        for (c in NoiseColour.entries) {
            val s = slopeOf(c)
            assertEquals("$c slope was $s dB/octave", c.slopeDbPerOctave.toDouble(), s, 1.0)
        }
    }

    private fun rmsDb(c: NoiseColour): Double {
        val src = NoiseSource(c, Random(3))
        repeat(rate) { src.next() }
        var sum = 0.0
        val n = rate * 20
        repeat(n) { val v = src.next(); sum += v * v }
        return 20 * log10(sqrt(sum / n))
    }

    @Test fun coloursAreEquallyLoud() {
        val target = 20 * log10(NoiseSource.TARGET_RMS.toDouble())
        for (c in NoiseColour.entries) {
            val db = rmsDb(c)
            assertTrue("$c is ${db - target} dB off", abs(db - target) < 1.0)
        }
    }

    @Test fun samplesStayInRangeAndRarelyClip() {
        for (c in NoiseColour.entries) {
            val src = NoiseSource(c, Random(11))
            var clipped = 0
            val n = rate * 10
            repeat(n) {
                val v = src.next()
                assertTrue(v in -1f..1f)
                if (abs(v) >= 0.999f) clipped++
            }
            assertTrue("$c clipped $clipped times", clipped < n / 10_000)
        }
    }

    @Test fun cyclingVisitsEveryColourAndReturns() {
        var c = NoiseColour.White
        val seen = mutableSetOf<NoiseColour>()
        repeat(NoiseColour.entries.size) { seen += c; c = c.next() }
        assertEquals(NoiseColour.entries.toSet(), seen)
        assertEquals(NoiseColour.White, c)
        assertEquals(NoiseColour.Violet, NoiseColour.White.previous())
        assertEquals(NoiseColour.Default, NoiseColour.fromKey("nonsense"))
        assertEquals(NoiseColour.Pink, NoiseColour.fromKey("pink"))
    }
}
