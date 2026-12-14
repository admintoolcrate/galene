package cc.toolcrate.galene.sound

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test fun durationsRoundUpAndNeverReadZero() {
        assertEquals("30:00", formatDuration(30 * 60_000L))
        assertEquals("0:01", formatDuration(1))
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:00", formatDuration(-5))
        assertEquals("1:30:00", formatDuration(90 * 60_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test fun minutesLeftRoundUp() {
        assertEquals(15, minutesLeft(15 * 60_000L))
        assertEquals(15, minutesLeft(14 * 60_000L + 1))
        assertEquals(14, minutesLeft(14 * 60_000L))
        assertEquals(1, minutesLeft(20_000))
        assertEquals(0, minutesLeft(0))
        assertEquals(0, minutesLeft(-1))
    }
}
