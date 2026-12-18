package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToneTest {
    private val rate = 48000

    private fun gain(tone: Tone, hz: Int): Double {
        val filter = ToneFilter(rate).apply { set(tone, 0) }
        var input = 0.0
        var output = 0.0
        repeat(rate) { i ->
            val x = sin(2 * PI * hz * i / rate).toFloat() * 0.5f
            filter.process(x, -x)
            if (i >= rate / 2) {
                input += x * x
                output += filter.left * filter.left
                assertEquals(-filter.left, filter.right, 1e-6f)
            }
        }
        return sqrt(output / input)
    }

    @Test fun originalIsBitTransparent() {
        val filter = ToneFilter(rate)
        repeat(1000) { i ->
            val x = sin(i.toDouble()).toFloat()
            filter.process(x, -x)
            assertEquals(x, filter.left, 0f)
            assertEquals(-x, filter.right, 0f)
        }
    }

    @Test fun toneSoftensHighsWithoutBoostingLows() {
        assertTrue(gain(Tone.Soft, 8000) < 0.5)
        assertTrue(gain(Tone.Deep, 8000) < gain(Tone.Soft, 8000))
        assertTrue(gain(Tone.Deep, 80) in 0.95..1.001)
        assertTrue(gain(Tone.Soft, 80) in 0.95..1.001)
    }

    @Test fun rapidChangesRemainContinuousAndBounded() {
        val filter = ToneFilter(rate)
        repeat(1000) { filter.process(0.5f, -0.5f) }
        repeat(10000) { i ->
            if (i % 40 == 0) filter.set(Tone.entries[(i / 40) % 3], 7200)
            filter.process(0.5f, -0.5f)
            assertTrue(abs(filter.left - 0.5f) < 0.001f)
            assertTrue(abs(filter.right + 0.5f) < 0.001f)
        }
    }
}
