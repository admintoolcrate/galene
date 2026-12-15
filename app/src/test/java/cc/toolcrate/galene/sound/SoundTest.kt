package cc.toolcrate.galene.sound

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundTest {
    @Test fun nextAndPreviousStayInTheirCategory() {
        for (c in Category.entries) {
            val list = Sound.of(c)
            var s = list.first()
            val seen = mutableListOf<Sound>()
            repeat(list.size) { seen += s; s = s.next() }
            assertEquals(list, seen) // in order, every one once
            assertEquals(list.first(), s) // then round again
            assertEquals(list.last(), list.first().previous())
            list.forEach { assertEquals(it, it.next().previous()) }
        }
    }

    @Test fun savedKeysComeBack() {
        Sound.entries.forEach { assertEquals(it, Sound.fromKey(it.key)) }
        assertEquals(Sound.entries.size, Sound.entries.map { it.key }.toSet().size)
    }

    @Test fun oldAndUnknownKeys() {
        assertEquals(Sound.Bubbles, Sound.fromKey("stream"))
        assertEquals(Sound.Default, Sound.fromKey(null))
        assertEquals(Sound.Default, Sound.fromKey("thunder"))
    }

    @Test fun onlyNoiseHasASlope() {
        Sound.entries.forEach { assertEquals(it.category == Category.Noise, it.slopeDbPerOctave != null) }
        assertTrue(Sound.recorded.all { it.category == Category.Nature })
    }
}
