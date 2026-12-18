package cc.toolcrate.galene.sound

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MixerTest {
    private val rate = 48_000
    private var seed = 1
    private fun mixer(c: Sound = Sound.Pink) = Mixer(rate, c, random = { Random(seed++) })

    /** Renders [ms] of stereo and returns the left channel. */
    private fun render(m: Mixer, ms: Int): FloatArray {
        val frames = m.samples(ms)
        val st = FloatArray(frames * 2).also { m.render(it) }
        return FloatArray(frames) { st[2 * it] }
    }

    private fun rmsDb(x: FloatArray, from: Int, to: Int): Double {
        var s = 0.0
        for (i in from until to) s += x[i] * x[i]
        return 20 * log10(sqrt(s / (to - from)))
    }

    @Test fun fixedLoudnessTrimIsAppliedBeforeLayerVolume() {
        val raw = Sound.White.source(rate, Random(17))
        val m = Mixer(rate, Sound.White, random = { Random(17) })
        m.fadeTo(1f, 0)
        val out = render(m, 100)
        for (sample in out) {
            raw.step()
            assertEquals(raw.left * Loudness.gain(Sound.White), sample, 1e-6f)
        }
        m.setMix(Mix.solo(Sound.White).withLevel(Sound.White, 50), 0)
        for (sample in render(m, 100)) {
            raw.step()
            assertEquals(raw.left * Loudness.gain(Sound.White) * 0.5f, sample, 1e-6f)
        }
    }

    @Test fun loudnessTrimNeverBoostsAnySource() {
        Sound.entries.forEach { assertTrue(Loudness.gain(it) in 0.45f..1f) }
        assertEquals(1f, Loudness.gain(Sound.Fan), 0f)
        assertEquals(if (Sound.Wind.recording == null) -4.5f else 0f, Loudness.trimDb(Sound.Wind), 0f)
    }

    @Test fun mutedLayersAreSilentAndRestoreTheirLevel() {
        val base = Mix.solo(Sound.White)
        val m = Mixer(rate, base, random = { Random(7) })
        m.fadeTo(1f, 0)
        m.setMix(base.withMute(Sound.White, true))
        render(m, Mixer.LEVEL_RAMP_MS)
        assertTrue(render(m, 100).all { it == 0f })
        m.setMix(base)
        render(m, Mixer.LEVEL_RAMP_MS)
        assertTrue(render(m, 100).any { abs(it) > 0.02f })
    }

    @Test fun stereoBalanceIsRampedAndDoesNotBoost() {
        val clip = Clip().apply { frames = shortArrayOf(8000, 8000) }
        val base = Mix.solo(Sound.Fire)
        val m = Mixer(rate, base, clips = ClipLibrary { clip })
        m.fadeTo(1f, 0)
        render(m, 1000)
        val centre = FloatArray(200).also { m.render(it) }
        m.setMix(base.withBalance(Sound.Fire, -100))
        val ramp = FloatArray(m.samples(Mixer.LEVEL_RAMP_MS) * 2).also { m.render(it) }
        assertTrue(ramp[1] > 0f)
        val left = FloatArray(200).also { m.render(it) }
        assertEquals(centre[0], left[0], 1e-6f)
        assertEquals(0f, left[1], 0f)
        m.setMix(base.withBalance(Sound.Fire, 100))
        render(m, Mixer.LEVEL_RAMP_MS)
        val right = FloatArray(200).also { m.render(it) }
        assertEquals(0f, right[0], 0f)
        assertEquals(centre[1], right[1], 1e-6f)
    }

    @Test fun startsSilentThenFadesIn() {
        val m = mixer()
        assertTrue(m.isSilent)
        assertTrue(render(m, 10).all { it == 0f })
        m.fadeTo(1f, Mixer.FADE_MS)
        val out = render(m, 1000)
        assertEquals(1f, m.envelope.value)
        // The first 5 ms are much quieter than the last 100: a fade, not a click.
        val n5 = m.samples(5)
        assertTrue(rmsDb(out, 0, n5) < rmsDb(out, out.size - m.samples(100), out.size) - 20)
    }

    @Test fun fadesOutToSilence() {
        val m = mixer()
        m.fadeTo(1f, 0)
        render(m, 100)
        m.fadeTo(0f, Mixer.FADE_MS)
        assertFalse(m.isSilent)
        render(m, Mixer.FADE_MS)
        assertTrue(m.isSilent)
        assertTrue(render(m, 10).all { it == 0f })
    }

    @Test fun colourChangeCrossfadesWithoutADipOrJump() {
        val m = mixer(Sound.White)
        m.fadeTo(1f, 0)
        render(m, 500)
        m.setSound(Sound.Brown)
        assertEquals(Sound.Brown, m.sound)
        val out = render(m, Mixer.CROSSFADE_MS + 200)
        val win = m.samples(100)
        val levels = (0 until out.size / win).map { rmsDb(out, it * win, (it + 1) * win) }
        // The source RMS now differs intentionally after perceptual calibration. Compare
        // each window with the interpolated power of the two calibrated sources.
        val raw = NoiseSource.TARGET_RMS.toDouble()
        val white = Loudness.gain(Sound.White).toDouble()
        val brown = Loudness.gain(Sound.Brown).toDouble()
        levels.forEachIndexed { index, level ->
            val x = ((index * 100 + 50.0) / Mixer.CROSSFADE_MS).coerceIn(0.0, 1.0)
            val target = 20 * log10(raw * sqrt((1 - x) * white * white + x * brown * brown))
            assertTrue("level $level during crossfade, expected $target", abs(level - target) < 2.5)
        }
    }

    @Test fun colourChangeWhileSilentIsImmediate() {
        val m = mixer(Sound.White)
        m.setSound(Sound.Violet)
        assertEquals(Sound.Violet, m.sound)
        m.setSound(Sound.Violet) // no-op
        assertEquals(Sound.Violet, m.sound)
    }

    @Test fun rapidColourChangesLandOnTheLast() {
        val m = mixer(Sound.White)
        m.fadeTo(1f, 0)
        m.setSound(Sound.Pink)
        render(m, 100)
        m.setSound(Sound.Blue)
        render(m, Mixer.CROSSFADE_MS + 10)
        assertEquals(Sound.Blue, m.sound)
    }

    /** Levels in 100 ms windows across [out]. */
    private fun levels(m: Mixer, out: FloatArray): List<Double> {
        val win = m.samples(100)
        return (0 until out.size / win).map { rmsDb(out, it * win, (it + 1) * win) }
    }

    @Test fun addingASoundKeepsTheLoudness() {
        val m = mixer(Sound.Brown)
        m.fadeTo(1f, 0)
        render(m, 300)
        m.setMix(Mix.solo(Sound.Brown).with(Sound.Pink, 100).with(Sound.White, 100))
        val out = render(m, Mixer.CROSSFADE_MS + 300)
        val raw = NoiseSource.TARGET_RMS.toDouble()
        val brown = Loudness.gain(Sound.Brown).toDouble()
        val finalPower = listOf(Sound.Brown, Sound.Pink, Sound.White)
            .map { Loudness.gain(it).toDouble() }.map { it * it }.average()
        levels(m, out).forEachIndexed { index, level ->
            val x = ((index * 100 + 50.0) / Mixer.CROSSFADE_MS).coerceIn(0.0, 1.0)
            val target = 20 * log10(raw * sqrt((1 - x) * brown * brown + x * finalPower))
            assertTrue("level $level while mixing, expected $target", abs(level - target) < 2.5)
        }
        assertEquals(listOf(Sound.Brown, Sound.Pink, Sound.White), m.sounding)
    }

    @Test fun aSoundTakenOutFadesAndIsLetGo() {
        val m = Mixer(rate, Mix.solo(Sound.Brown).with(Sound.Pink, 100), random = { Random(seed++) })
        m.fadeTo(1f, 0)
        render(m, 100)
        m.setMix(Mix.solo(Sound.Brown))
        render(m, 100)
        assertEquals(listOf(Sound.Brown, Sound.Pink), m.sounding) // still fading
        render(m, Mixer.CROSSFADE_MS)
        assertEquals(listOf(Sound.Brown), m.sounding)
    }

    @Test fun aQuieterLayerIsQuieter() {
        val m = mixer(Sound.Pink)
        m.fadeTo(1f, 0)
        m.setMix(Mix.solo(Sound.Pink).withLevel(Sound.Pink, 50), 0)
        val out = render(m, 1000)
        val target = 20 * log10(NoiseSource.TARGET_RMS.toDouble()) - 6.0 + Loudness.trimDb(Sound.Pink)
        assertTrue(abs(rmsDb(out, 0, out.size) - target) < 1.0)
    }

    @Test fun waitsForAnIncomingRecordingBeforeFadingTheOldSound() {
        val clip = Clip()
        val m = Mixer(rate, Sound.White, random = { Random(seed++) }, clips = ClipLibrary { clip })
        m.fadeTo(1f, 0)
        m.setSound(Sound.Fire)
        val waiting = render(m, Mixer.CROSSFADE_MS + 200)
        assertTrue(Sound.White in m.sounding)
        assertTrue(levels(m, waiting).all { abs(it - (20 * log10(NoiseSource.TARGET_RMS.toDouble()) + Loudness.trimDb(Sound.White))) < 2.5 })
        clip.frames = ShortArray(4000) { 4096 }
        render(m, Mixer.CROSSFADE_MS + 100)
        assertEquals(listOf(Sound.Fire), m.sounding)
    }

    @Test fun aNewSelectionSupersedesAWaitingRecording() {
        val m = Mixer(rate, Sound.White, random = { Random(seed++) }, clips = ClipLibrary { Clip() })
        m.fadeTo(1f, 0)
        m.setSound(Sound.Fire)
        render(m, 100)
        m.setSound(Sound.Pink)
        render(m, Mixer.CROSSFADE_MS + 100)
        assertEquals(listOf(Sound.Pink), m.sounding)
    }

    @Test fun volumeGlidesToZeroWithoutChangingTransportState() {
        val m = mixer(Sound.White)
        m.fadeTo(1f, 0)
        m.setVolume(0f)
        val fade = render(m, Mixer.VOLUME_RAMP_MS)
        assertTrue(fade.take(100).any { abs(it) > 0.02f })
        assertEquals(0f, fade.last(), 0f)
        assertTrue(render(m, 10).all { it == 0f })
        assertFalse(m.isSilent)
        m.setVolume(1f)
        assertTrue(render(m, Mixer.VOLUME_RAMP_MS).any { abs(it) > 0.02f })
    }

    @Test fun naturalEventTailEndsSmoothly() {
        assertEquals(1f, eventTail(0.75f), 0f)
        assertEquals(0f, eventTail(1f), 0f)
        assertTrue(eventTail(0.999f) < 0.001f)
        assertTrue(eventTail(0.9f) < eventTail(0.8f))
    }

    @Test fun layerLevelEditsSettleQuickly() {
        val m = mixer(Sound.White)
        m.fadeTo(1f, 0)
        m.setMix(Mix.solo(Sound.White).withLevel(Sound.White, 0))
        val fade = render(m, Mixer.LEVEL_RAMP_MS)
        assertTrue(fade.take(100).any { abs(it) > 0.02f })
        assertTrue(render(m, 100).all { it == 0f })
        assertFalse(m.isSilent)
    }

    @Test fun sleepFadeReachesSilenceWithoutAFinalJump() {
        val n = 20 * rate
        val ramp = Ramp(1f)
        ramp.moveTo(0f, n)
        repeat(n - 1) { ramp.next() }
        assertEquals(1f / n, ramp.value, 1e-8f)
        assertEquals(0f, ramp.next(), 0f)
        assertFalse(ramp.isMoving)
    }

    @Test fun alignedPeaksStayBelowFullScaleAndPreserveStereoBalance() {
        val loud = Clip().apply { frames = shortArrayOf(30_000, -15_000) }
        val mix = Mix.solo(Sound.Fire).with(Sound.Birds, 100)
            .with(Sound.Brook, 100).with(Sound.Crickets, 100)
        val m = Mixer(rate, mix, clips = ClipLibrary { loud })
        m.fadeTo(1f, 0)
        val out = FloatArray(rate * 2)
        m.render(out)
        assertTrue(out.all { abs(it) <= 0.95f })
        assertTrue(out[out.size - 2] > 0.8f)
        assertTrue(1.8f * peakGain(1.8f, -0.9f) in 0.9f..0.95f)
        assertEquals(-0.5f, out.last() / out[out.size - 2], 1e-6f)
        assertEquals(1f, peakGain(0.7f, -0.8f), 0f)
    }
}
