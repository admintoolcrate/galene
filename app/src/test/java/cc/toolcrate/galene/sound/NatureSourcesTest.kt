package cc.toolcrate.galene.sound

import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NatureSourcesTest {
    private val rate = 48_000
    /** The synthesized ones; recordings are checked in RecordingsTest. */
    private val nature = Sound.of(Category.Nature).filter { it.recording == null }

    /** [seconds] of the left channel. */
    private fun render(sound: Sound, seconds: Int, seed: Int = 5): FloatArray = renderStereo(sound, seconds, seed).first

    private fun renderStereo(sound: Sound, seconds: Int, seed: Int = 5): Pair<FloatArray, FloatArray> {
        val src = sound.source(rate, Random(seed))
        repeat(rate) { src.step() } // settle
        val l = FloatArray(rate * seconds); val r = FloatArray(rate * seconds)
        for (i in l.indices) { src.step(); l[i] = src.left; r[i] = src.right }
        return l to r
    }

    private fun rms(x: FloatArray, from: Int = 0, to: Int = x.size): Double {
        var s = 0.0
        for (i in from until to) s += x[i] * x[i]
        return sqrt(s / (to - from))
    }

    private fun db(v: Double) = 20 * log10(v)

    @Test fun natureSoundsAreAsLoudAsTheNoise() {
        val target = db(NoiseSource.TARGET_RMS.toDouble())
        val report = nature.associateWith { db(rms(render(it, 60))) - target }
        println("Nature loudness against the noise colours (dB): $report")
        report.forEach { (s, off) -> assertTrue("$s is ${"%.1f".format(off)} dB off", abs(off) < 1.5) }
    }

    @Test fun samplesStayInRangeWithoutClipping() {
        for (s in nature) {
            val x = render(s, 20)
            val clipped = x.count { abs(it) >= 0.999f }
            println("$s clipped $clipped"); assertTrue("$s clipped $clipped times", clipped == 0)
            assertTrue(x.all { it in -1f..1f && !it.isNaN() })
        }
    }

    /** Spread (dB) between the quietest and loudest of its one-second stretches. */
    private fun swell(x: FloatArray, windowMs: Int = 1000): Double {
        val w = rate * windowMs / 1000
        val levels = (0 until x.size / w).map { db(rms(x, it * w, (it + 1) * w)) }
        return levels.max() - levels.min()
    }

    @Test fun theSeaRisesAndFallsButRainStaysSteady() {
        val sea = swell(render(Sound.Sea, 60))
        val rain = swell(render(Sound.Rain, 60))
        println("swell: sea $sea dB, rain $rain dB")
        assertTrue("sea should swell (was $sea dB)", sea > 8)
        assertTrue("rain should be steady (was $rain dB)", rain < 4)
    }

    @Test fun proceduralWindDoesNotJumpInLevelBetweenSessions() {
        // Several distinct random sessions, including the formerly loud seed.
        // This is a raw stereo RMS test; EBU R 128 multi-seed playback QA is separate.
        if (Sound.Wind.recording != null) return
        val levels = listOf(5, 9, 17, 42, 317, 913, 1729).map { seed ->
            val (l, r) = renderStereo(Sound.Wind, 30, seed)
            db(sqrt((rms(l) * rms(l) + rms(r) * rms(r)) / 2))
        }
        val span = levels.max() - levels.min()
        assertTrue("wind session RMS spread $span dB", span < 3.5)
        val swell = swell(render(Sound.Wind, 60, 317))
        assertTrue("wind should still gust ($swell dB)", swell > 2)
    }

    @Test fun leavesSwellAndTheCarriageStaysSteady() {
        val leaves = swell(render(Sound.Leaves, 45))
        val train = swell(render(Sound.Train, 45))
        println("leaves: $leaves dB, train: $train dB")
        assertTrue("wind should move the canopy", leaves > 4)
        assertTrue("train should roll steadily", train < 6)
    }

    @Test fun natureSoundsNeverRepeat() {
        // Two stretches of the same sound a minute apart are unrelated: no loop.
        for (s in nature) {
            val x = render(s, 70)
            val a = x.copyOfRange(rate * 2, rate * 4)
            val b = x.copyOfRange(rate * 62, rate * 64)
            var dot = 0.0
            for (i in a.indices) dot += a[i] * b[i]
            val corr = dot / (rms(a) * rms(b) * a.size)
            assertTrue("$s repeats? correlation $corr", abs(corr) < 0.1)
        }
    }

    @Test fun natureIsStereo() {
        // Each ear has its own texture: the channels are far from identical.
        for (s in nature) {
            val (l, r) = renderStereo(s, 20)
            var dot = 0.0
            for (i in l.indices) dot += l[i] * r[i]
            val corr = dot / (rms(l) * rms(r) * l.size)
            println("$s left/right correlation $corr")
            assertTrue("$s is too nearly mono ($corr)", corr < 0.6)
        }
    }

    @Test fun waterAndWindHaveAudibleMidrange() {
        val limits = mapOf(Sound.Sea to 0.72, Sound.Rain to 0.60,
            Sound.Waterfall to 0.72, Sound.Wind to 0.45)
        for ((sound, limit) in limits) {
            val src = sound.source(rate, Random(5))
            repeat(rate) { src.step() }
            val n = 8192
            val p = Spectrum.power({ src.step(); src.left }, n = n, blocks = 200)
            val binHz = rate.toDouble() / n
            val bass = p.withIndex().filter { it.index * binHz < 250 }.sumOf { it.value } / p.sum()
            println("$sound: bass energy below 250 Hz = $bass")
            assertTrue("$sound is too bass-heavy ($bass)", bass < limit)
        }
    }

    @Test fun natureIsNotHissy() {
        // Little energy above 6 kHz: real water and wind a few metres off are soft on top.
        for (s in nature) {
            val src = s.source(rate, Random(9))
            val p = Spectrum.power({ src.step(); src.left }, n = 4096, blocks = 200)
            val binHz = rate.toDouble() / 4096
            val total = p.sum()
            val top = p.withIndex().filter { it.index * binHz > 6000 }.sumOf { it.value }
            val share = 10 * log10(top / total)
            println("$s: energy above 6 kHz is ${"%.1f".format(share)} dB of the total")
            assertTrue("$s is hissy ($share dB above 6 kHz)", share < -15)
        }
    }

    @Test fun nextAndPreviousStayInTheCategory() {
        assertEquals(Sound.Rain, Sound.Sea.next())
        assertEquals(Sound.Sea, Sound.Fan.next())
        assertEquals(Sound.Fan, Sound.Sea.previous())
        assertEquals(Sound.Fire, Sound.Crickets.next())
        assertEquals(Sound.White, Sound.Violet.next())
        assertEquals(Sound.Bubbles, Sound.fromKey("stream")) // its name before 0.3
    }

    /** With -Pscreenshots=true, writes 30 s of each sound to build/sounds to listen to. */
    @Test fun writeSamples() {
        if (System.getProperty("screenshots") != "true") return
        val dir = File("build/sounds").apply { mkdirs() }
        for (s in Sound.entries.filter { it.recording == null }) renderStereo(s, 30).let { (l, r) -> writeWav(File(dir, "${s.key}.wav"), l, r) }
    }

    private fun writeWav(f: File, l: FloatArray, r: FloatArray) {
        val x = FloatArray(l.size * 2) { if (it % 2 == 0) l[it / 2] else r[it / 2] }
        RandomAccessFile(f, "rw").use { out ->
            out.setLength(0)
            fun i32(v: Int) = out.write(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte()))
            fun i16(v: Int) = out.write(byteArrayOf(v.toByte(), (v shr 8).toByte()))
            out.writeBytes("RIFF"); i32(36 + x.size * 2); out.writeBytes("WAVEfmt ")
            i32(16); i16(1); i16(2); i32(rate); i32(rate * 4); i16(4); i16(16)
            out.writeBytes("data"); i32(x.size * 2)
            val buf = ByteArray(x.size * 2)
            for (i in x.indices) {
                val v = (x[i].coerceIn(-1f, 1f) * 32767).toInt()
                buf[2 * i] = v.toByte(); buf[2 * i + 1] = (v shr 8).toByte()
            }
            out.write(buf)
        }
    }
}
