package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertTrue
import org.junit.Test

class BassReliefTest {
    private val rate = 48000
    private fun gain(hz: Int): Double {
        val filter = BassRelief(rate, 350f, 0.65f)
        var a = 0.0; var b = 0.0
        repeat(rate) { i ->
            val x = sin(2 * PI * hz * i / rate).toFloat()
            val y = filter.process(x)
            if (i >= rate / 2) { a += x * x; b += y * y }
        }
        return sqrt(b / a)
    }

    @Test fun retainsBassWithoutBoostingHighs() {
        assertTrue(gain(50) in 0.34..0.40)
        assertTrue(gain(1000) in 0.90..1.0)
        assertTrue(gain(8000) in 0.95..1.0)
    }
}
