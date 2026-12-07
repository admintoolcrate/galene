package cc.toolcrate.galene.sound

import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingsTest {
    private val assets = File("src/main/assets/sounds")

    /** A clip of [n] frames whose left channel counts up and right counts down. */
    private fun clip(n: Int) = Clip().apply {
        frames = ShortArray(n * 2) { if (it % 2 == 0) (it / 2).toShort() else (-(it / 2)).toShort() }
    }

    @Test fun silentUntilDecodedThenFadesIn() {
        val c = Clip()
        val src = LoopSource(c, Random(1), fadeFrames = 100)
        repeat(50) { src.step(); assertEquals(0f, src.left); assertEquals(0f, src.right) }
        c.frames = ShortArray(2000) { 16384 }
        src.step(); val first = src.left
        repeat(98) { src.step() }
        src.step(); val full = src.left
        assertTrue(first > 0f && first < 0.01f)
        assertEquals(0.5f, full, 1e-4f)
    }

    @Test fun loopsEndIntoStart() {
        val n = 1000
        val src = LoopSource(clip(n), Random(3), fadeFrames = 1)
        val seen = FloatArray(n * 3) { src.step(); src.left * 32768f }
        // Every step moves one frame on, and after the last frame comes the first.
        for (i in 1 until seen.size) {
            val d = (seen[i] - seen[i - 1]).let { if (it < 0) it + n else it }
            assertEquals("step $i", 1f, d, 1e-3f)
        }
    }

    @Test fun startsAtARandomPlace() {
        val c = clip(48_000)
        val a = LoopSource(c, Random(1), 1).also { it.step() }.left
        val b = LoopSource(c, Random(2), 1).also { it.step() }.left
        assertNotEquals(a, b)
    }

    @Test fun anUndecodableClipIsSilent() {
        val src = Sound.Fire.source(48_000, Random(1), ClipLibrary.None)
        repeat(100) { src.step(); assertEquals(0f, src.left) }
    }

    @Test fun everyRecordingIsBundledAndCredited() {
        val files = assets.listFiles()!!.map { it.name }.sorted()
        val wanted = Sound.recorded.map { it.recording!!.file }.sorted()
        assertEquals("assets/sounds holds exactly the recordings Sound names", wanted, files)
        for (s in Sound.recorded) {
            val r = s.recording!!
            assertEquals(Category.Nature, s.category)
            assertTrue(r.title.isNotBlank() && r.author.isNotBlank())
            assertTrue(r.url, r.url.startsWith("https://freesound.org/s/"))
            val head = File(assets, r.file).inputStream().use { it.readNBytes(4) }
            assertArrayEquals("${r.file} is Ogg", "OggS".toByteArray(), head)
            // Kept small: the APK carries them all.
            assertTrue("${r.file} is too big", File(assets, r.file).length() < 2_000_000)
        }
    }
}
