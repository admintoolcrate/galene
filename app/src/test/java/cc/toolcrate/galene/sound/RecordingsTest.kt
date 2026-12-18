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

    @Test fun birdsTrebleReliefPreservesLowNotesAndReducesHighNotes() {
        fun ratio(hz: Int): Double {
            val clip = Clip().apply {
                frames = ShortArray(48_000 * 2) { i ->
                    (12000 * kotlin.math.sin(2 * kotlin.math.PI * hz * (i / 2) / 48_000)).toInt().toShort()
                }
            }
            val raw = LoopSource(clip, Random(3), 1)
            val soft = LoopSource(clip, Random(3), 1, softenBirds = true)
            var a = 0.0; var b = 0.0
            repeat(48_000) {
                raw.step(); soft.step()
                if (it >= 24000) { a += raw.left * raw.left; b += soft.left * soft.left }
                assertEquals(soft.left, soft.right, 1e-6f)
            }
            return kotlin.math.sqrt(b / a)
        }
        assertTrue(ratio(200) > 0.97)
        assertTrue(ratio(8000) < 0.62)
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
            assertTrue(r.url, r.url.matches(Regex("https://freesound\\\\.org/s/[0-9]+/")) ||
                r.url.matches(Regex("https://bigsoundbank\\\\.com/[a-z0-9-]+-s[0-9]+\\\\.html")))
            val head = File(assets, r.file).inputStream().use { it.readNBytes(4) }
            assertArrayEquals("${r.file} is Ogg", "OggS".toByteArray(), head)
            // Kept small: the APK carries them all.
            assertTrue("${r.file} is too big", File(assets, r.file).length() < 2_000_000)
        }
    }

    @Test fun decodedJoinBridgesOppositeEndsWithoutAChannelSwapOrDoubleTail() {
        val pcm = ShortArray(48_000 * 2 + 100)
        repeat(48_000) { i ->
            pcm[2 * i] = if (i < 24_000) 12000 else -12000
            pcm[2 * i + 1] = 9000
        }
        val end = joinDecodedLoop(pcm, 96_000)
        assertEquals(96_000 - 4800, end)
        assertEquals(pcm[end - 2], pcm[0])
        assertEquals(pcm[end - 1], pcm[1])
        for (i in 2..4801) assertTrue(kotlin.math.abs(pcm[i] - pcm[i - 2]) < 20)
        assertEquals(12_000, pcm[4800].toInt())
        assertEquals(9000, pcm[4801].toInt())
    }
}
