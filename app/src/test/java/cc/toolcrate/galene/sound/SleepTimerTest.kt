package cc.toolcrate.galene.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {
    private val min = 60_000L

    @Test fun offNeverEnds() {
        val t = SleepTimer()
        t.resume(0)
        assertFalse(t.isDone(Long.MAX_VALUE / 2))
        assertEquals(0, t.remaining(1000))
    }

    @Test fun countsOnlyWhilePlaying() {
        val t = SleepTimer()
        t.set(30, 0)
        assertEquals(30 * min, t.remaining(10 * min)) // not started yet
        t.resume(10 * min)
        assertEquals(20 * min, t.remaining(20 * min))
        t.pause(20 * min)
        assertEquals(20 * min, t.remaining(90 * min)) // held while paused
        t.resume(90 * min)
        assertFalse(t.isDone(109 * min))
        assertTrue(t.isDone(110 * min))
        assertEquals(0, t.remaining(200 * min))
    }

    @Test fun changingWhilePlayingStartsFromNow() {
        val t = SleepTimer()
        t.set(15, 0); t.resume(0)
        t.set(45, 10 * min); t.resume(10 * min) // resume is a no-op while running
        assertEquals(45 * min, t.remaining(10 * min))
        assertTrue(t.isDone(55 * min))
    }

    @Test fun resetRestoresTheFullLength() {
        val t = SleepTimer()
        t.set(15, 0); t.resume(0)
        t.reset()
        assertEquals(15 * min, t.remaining(100 * min))
        t.resume(100 * min)
        assertEquals(5 * min, t.remaining(110 * min))
    }

    @Test fun formatting() {
        assertEquals("30:00", formatDuration(30 * min))
        assertEquals("0:01", formatDuration(1))
        assertEquals("0:00", formatDuration(0))
        assertEquals("1:30:00", formatDuration(90 * min))
        assertEquals("12:05", formatDuration(12 * min + 4_200))
    }
}
