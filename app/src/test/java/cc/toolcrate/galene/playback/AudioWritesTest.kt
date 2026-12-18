package cc.toolcrate.galene.playback

import org.junit.Assert.*
import org.junit.Test

class AudioWritesTest {
    @Test fun partialWritesKeepEverySample() {
        val requests = mutableListOf<Pair<Int, Int>>()
        assertTrue(writeAllSamples(10) { offset, count ->
            requests += offset to count
            minOf(4, count)
        })
        assertEquals(listOf(0 to 10, 4 to 6, 8 to 2), requests)
    }

    @Test fun deadTrackAndRepeatedZeroTerminate() {
        assertFalse(writeAllSamples(10) { _, _ -> -6 })
        var calls = 0
        assertFalse(writeAllSamples(10) { _, _ -> calls++; 0 })
        assertEquals(3, calls)
    }

    @Test fun temporaryZeroDoesNotDropAudio() {
        var calls = 0
        assertTrue(writeAllSamples(10) { _, count -> if (++calls == 1) 0 else count })
        assertEquals(2, calls)
    }
}
