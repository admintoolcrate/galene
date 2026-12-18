package cc.toolcrate.galene.playback

import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import cc.toolcrate.galene.sound.Layer
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Mixer
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.Tone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlaybackTest {
    private class FakeSound : Playback.Output {
        val log = mutableListOf<String>()
        var pendingDone: (() -> Unit)? = null
        var level = -1f
        var appliedTone = Tone.Original
        var refuse = false
        override fun start(mix: Mix, fadeMs: Int): Boolean {
            if (refuse) return false
            log += "start ${name(mix)}"; pendingDone = null
            return true
        }
        override fun setMix(mix: Mix) { log += "sound ${name(mix)}" }
        override fun setVolume(level: Float) { this.level = level }
        override fun setTone(tone: Tone) { appliedTone = tone }
        override fun fadeOutAndStop(fadeMs: Int, done: () -> Unit) { log += "fade $fadeMs"; pendingDone = done }
        override fun prepare(mix: Mix) { log += "prepare ${name(mix)}" }
        /** A sound alone logs as its name, as before mixing; a mix as its saved text. */
        private fun name(mix: Mix) = if (mix.isSolo) mix.lead.toString() else mix.encode()
    }

    private var now = 0L
    private val sound = FakeSound()
    private var serviceStarts = 0
    // A scope whose job is never run: Playback's once-a-second loop is stepped by hand.
    private val scope = CoroutineScope(Job().apply { cancel() })
    private val p = Playback(
        ApplicationProvider.getApplicationContext(), prefs = null, engine = sound,
        ticker = { now }, scope = scope, startService = { serviceStarts++ },
    )

    @Test fun withNothingToLoadWhenLoadedRunsAtOnce() {
        var ran = false
        p.whenLoaded { ran = true }
        assertTrue(ran)
    }

    @Test fun playPauseStop() {
        p.play()
        assertEquals(Status.Playing, p.state.value.status)
        assertEquals("start ${Sound.Default}", sound.log.last())
        assertEquals(1, serviceStarts)
        p.pause()
        assertEquals(Status.Paused, p.state.value.status)
        p.toggle()
        assertEquals(Status.Playing, p.state.value.status)
        p.stop()
        assertEquals(Status.Stopped, p.state.value.status)
        assertTrue(sound.log.last().startsWith("fade"))
    }

    @Test fun mixingWhilePausedNeitherPlaysNorSounds() {
        p.play(); p.pause()
        sound.log.clear()
        p.toggleSound(Sound.Rain)
        p.setLevel(Sound.Rain, 30)
        p.tuneColour(Sound.Pink)
        assertEquals(Status.Paused, p.state.value.status)
        assertFalse(sound.log.any { it.startsWith("sound") || it.startsWith("start") })
        assertEquals(listOf(Layer(Sound.Pink, 100), Layer(Sound.Rain, 30)), p.state.value.mix.layers)
        assertEquals(Sound.Pink, p.state.value.sound)
        p.play()
        assertEquals("start pink:100,rain:30", sound.log.last())
        p.toggleSound(Sound.Rain)
        assertEquals("sound Pink", sound.log.last())
    }

    @Test fun presetsSaveLoadAndStep() {
        p.toggleSound(Sound.Rain)
        p.savePreset("  Night\n")
        assertEquals("Night", p.state.value.title)
        p.selectSound(Sound.Pink)
        p.savePreset("Desk")
        p.savePreset("desk") // the same name replaces it
        assertEquals(listOf("Night", "desk"), p.state.value.presets.map { it.name })
        p.nextSound() // with presets, next goes through them
        assertEquals("Night", p.state.value.title)
        assertEquals(Mix.solo(Sound.Brown).with(Sound.Rain), p.state.value.mix)
        p.nextSound()
        assertEquals("desk", p.state.value.title)
        p.deletePreset(p.state.value.presets.first())
        assertEquals(listOf("desk"), p.state.value.presets.map { it.name })
        p.deletePreset(Preset.ReadyMade.first()) // ready-made ones stay
        assertEquals(listOf("desk"), p.state.value.presets.map { it.name })
    }

    @Test fun soloIsTemporaryAndMuteAndBalanceAreSavedInMix() {
        p.toggleSound(Sound.Rain)
        p.toggleMute(Sound.Rain)
        p.setBalance(Sound.Rain, 75)
        val original = p.state.value.mix
        p.play()
        p.toggleSolo(Sound.Rain)
        assertEquals(Sound.Rain, p.state.value.soloLayer)
        assertEquals(original, p.state.value.mix)
        assertEquals(0f, p.state.value.audibleMix.gains()[Sound.Brown]!!, 0f)
        assertEquals(0.6f, p.state.value.audibleMix.gains()[Sound.Rain]!!, 1e-6f)
        p.savePreset("Night")
        assertEquals(original, p.state.value.presets.first().mix)
        p.clearSolo()
        assertEquals(original, p.state.value.audibleMix)
        p.toggleSolo(Sound.Rain)
        p.stop()
        assertEquals(null, p.state.value.soloLayer)
    }

    @Test fun loadingPresetClearsSolo() {
        p.toggleSound(Sound.Rain)
        p.toggleSolo(Sound.Rain)
        p.playPreset(Preset.ReadyMade.first())
        assertEquals(null, p.state.value.soloLayer)
        assertEquals(Preset.ReadyMade.first().mix, p.state.value.audibleMix)
    }

    @Test fun editPresetPreservesOrderAndDoesNotStartPlayback() {
        p.selectSound(Sound.Brown)
        p.savePreset("Night")
        p.selectSound(Sound.Pink)
        p.savePreset("Desk")
        val night = p.state.value.presets.first()
        p.editPreset(night, "  Evening  ", false)
        val renamed = p.state.value.presets.first()
        assertEquals("Evening", renamed.name)
        assertEquals(night.mix, renamed.mix)
        assertEquals(listOf("Evening", "Desk"), p.state.value.presets.map { it.name })
        p.selectSound(Sound.Rain)
        p.editPreset(renamed, "Evening", true)
        assertEquals(Mix.solo(Sound.Rain), p.state.value.presets.first().mix)
        assertEquals(Status.Stopped, p.state.value.status)
        assertEquals(Sound.Rain, p.state.value.sound)
    }

    @Test fun editPresetRejectsDuplicateBlankAndStaleEntries() {
        p.savePreset("Night")
        p.savePreset("Desk")
        val before = p.state.value.presets
        p.editPreset(before.first(), " desk ", false)
        p.editPreset(before.first(), " ", true)
        p.editPreset(Preset.ReadyMade.first(), "Other", true)
        p.editPreset(Preset("Unknown", Mix.solo(Sound.Sea)), "Other", true)
        assertEquals(before, p.state.value.presets)
    }

    @Test fun replacingSavedPresetKeepsItsPositionEvenAtCapacity() {
        repeat(Preset.MAX) { p.savePreset("Mix $it") }
        p.selectSound(Sound.Rain)
        p.savePreset("mix 0")
        assertEquals(Preset.MAX, p.state.value.presets.size)
        assertEquals("mix 0", p.state.value.presets.first().name)
        assertEquals(Mix.solo(Sound.Rain), p.state.value.presets.first().mix)
        assertEquals("Mix 1", p.state.value.presets[1].name)
    }

    @Test fun aPresetTapPlaysAtOnce() {
        p.playPreset(Preset.ReadyMade.first())
        assertEquals(Status.Playing, p.state.value.status)
        assertEquals("Fussy baby", p.state.value.title)
        assertEquals("start brown:100,fan:50", sound.log.last())
    }

    @Test fun colourChangesReachTheSoundOnlyWhilePlaying() {
        p.selectSound(Sound.White)
        assertFalse(sound.log.any { it.startsWith("sound") })
        p.play()
        assertEquals("start White", sound.log.last())
        // With no presets of your own, next and previous go through the ready-made ones.
        p.nextSound()
        assertEquals("Fussy baby", p.state.value.title)
        assertEquals("sound brown:100,fan:50", sound.log.last())
        p.previousSound()
        assertEquals(Preset.ReadyMade.last().name, p.state.value.title)
    }

    @Test fun toneChangesWithoutStartingOrRestartingPlayback() {
        p.setTone(Tone.Soft)
        assertEquals(Status.Stopped, p.state.value.status)
        assertEquals(Tone.Soft, sound.appliedTone)
        p.play()
        val log = sound.log.toList()
        p.setTone(Tone.Deep)
        assertEquals(Tone.Deep, p.state.value.tone)
        assertEquals(Tone.Deep, sound.appliedTone)
        assertEquals(log, sound.log)
        assertEquals(Status.Playing, p.state.value.status)
    }

    @Test fun volumeIsShapedForTheEar() {
        p.setVolume(50)
        assertEquals(0.25f, sound.level, 1e-6f)
        p.setVolume(150)
        assertEquals(100, p.state.value.volume)
        assertEquals(1f, sound.level, 1e-6f)
    }

    @Test fun sleepTimerCountsWhilePlayingThenFadesAndStops() {
        p.setTimer(15)
        assertEquals(15, p.state.value.timerMinutes)
        p.play()
        now += 5 * 60_000; p.onTick()
        assertEquals(10 * 60_000L, p.state.value.timerLeftMs)
        p.pause()
        now += 60 * 60_000 // a long pause doesn't use the timer up
        p.play()
        now += 10 * 60_000 - Mixer.SLEEP_FADE_MS; p.onTick()
        assertTrue(p.state.value.fadingOut)
        assertEquals("fade ${Mixer.SLEEP_FADE_MS}", sound.log.last())
        sound.pendingDone!!.invoke()
        assertEquals(Status.Stopped, p.state.value.status)
        assertFalse(p.state.value.fadingOut)
        assertEquals(15, p.state.value.timerMinutes) // kept for next time
    }

    @Test fun selectedSleepFadeBeginsAtTheRightTime() {
        p.setSleepFade(180)
        p.setTimer(15)
        p.play()
        now += 12 * 60_000 - 1
        p.onTick()
        assertFalse(p.state.value.fadingOut)
        now++
        p.onTick()
        assertTrue(p.state.value.fadingOut)
        assertEquals("fade 180000", sound.log.last())
        p.setSleepFade(5)
        assertEquals(5, p.state.value.sleepFadeSeconds)
        assertEquals("fade 180000", sound.log.last())
        sound.pendingDone!!.invoke()
        assertEquals(Status.Stopped, p.state.value.status)
    }

    @Test fun longerFadeIsCappedByShortTimer() {
        p.setSleepFade(300)
        p.setTimer(1)
        p.play()
        p.onTick()
        assertEquals("fade 60000", sound.log.last())
        assertTrue(p.state.value.fadingOut)
    }

    @Test fun changingFadeDoesNotResetTimer() {
        p.setTimer(15)
        p.play()
        now += 13 * 60_000
        p.setSleepFade(180)
        assertEquals(120000L, p.state.value.timerLeftMs)
        assertEquals("fade 120000", sound.log.last())
        assertEquals(15, p.state.value.timerMinutes)
    }

    @Test fun staleFadeCannotStopAnotherFade() {
        p.setSleepFade(60)
        p.setTimer(1)
        p.play()
        p.onTick()
        val old = sound.pendingDone!!
        p.play()
        p.onTick()
        val current = sound.pendingDone!!
        old()
        assertEquals(Status.Playing, p.state.value.status)
        assertTrue(p.state.value.fadingOut)
        current()
        assertEquals(Status.Stopped, p.state.value.status)
    }

    @Test fun playingDuringTheFadeBringsItBack() {
        p.setTimer(15)
        p.play()
        now += 15 * 60_000 - 5_000; p.onTick()
        assertTrue(p.state.value.fadingOut)
        val done = sound.pendingDone!!
        p.play()
        assertFalse(p.state.value.fadingOut)
        assertEquals(Status.Playing, p.state.value.status)
        assertEquals(15 * 60_000L, p.state.value.timerLeftMs)
        done() // the old fade's callback arriving late must not stop the new session
        assertEquals(Status.Playing, p.state.value.status)
    }

    @Test fun pauseDuringTheFadeStops() {
        p.setTimer(15)
        p.play()
        now += 15 * 60_000 - 5_000; p.onTick()
        p.pause()
        assertEquals(Status.Stopped, p.state.value.status)
    }

    @Test fun headphonesOutPauses() {
        p.play()
        p.becomingNoisy()
        assertEquals(Status.Paused, p.state.value.status)
    }

    @Test fun noAudioOutputStaysStopped() {
        sound.refuse = true
        p.play()
        assertEquals(Status.Stopped, p.state.value.status)
        assertEquals(0, serviceStarts)
        sound.refuse = false
        p.play()
        assertEquals(Status.Playing, p.state.value.status)
    }

    @Test fun aRefusedServiceStartDoesNotCrash() {
        val q = Playback(
            ApplicationProvider.getApplicationContext(), prefs = null, engine = sound,
            ticker = { now }, scope = scope, startService = { throw IllegalStateException("background") },
        )
        q.play()
        assertEquals(Status.Playing, q.state.value.status)
    }

    @Test fun aShortInterruptionPausesThenResumes() {
        p.play()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(Status.Paused, p.state.value.status)
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Playing, p.state.value.status)
    }

    @Test fun losingTheSoundForGoodPausesAndStaysPaused() {
        p.play()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS)
        assertEquals(Status.Paused, p.state.value.status)
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Paused, p.state.value.status)
    }

    @Test fun pausedByHandBeforeAnInterruptionStaysPaused() {
        p.play()
        p.pause()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Paused, p.state.value.status)
    }

    @Test fun headphonesOutDuringACallRequiresPlayAndKeepsTheTimer() {
        p.setTimer(15)
        p.play()
        now += 60_000
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        p.becomingNoisy()
        now += 2 * 60_000
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Paused, p.state.value.status)
        assertEquals(1, sound.log.count { it.startsWith("start ") })
        assertEquals(14 * 60_000L, p.state.value.timerLeftMs)

        p.play()
        now += 60_000
        p.onTick()
        assertEquals(Status.Playing, p.state.value.status)
        assertEquals(13 * 60_000L, p.state.value.timerLeftMs)
    }

    @Test fun pauseCommandDuringAnInterruptionCancelsResume() {
        p.play()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        p.pause()
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Paused, p.state.value.status)
        assertEquals(1, serviceStarts)
    }

    @Test fun stoppedDuringAnInterruptionStaysStopped() {
        p.play()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        p.stop()
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Stopped, p.state.value.status)
    }

    @Test fun anInterruptionDuringTheSleepFadeStops() {
        p.setTimer(15)
        p.play()
        now += 15 * 60_000 - 5_000; p.onTick()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(Status.Stopped, p.state.value.status)
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(Status.Stopped, p.state.value.status)
    }

    @Test fun theTimerHoldsThroughAnInterruption() {
        p.setTimer(30)
        p.play()
        now += 10 * 60_000; p.onTick()
        p.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        now += 20 * 60_000 // a long call
        p.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        p.onTick()
        assertEquals(20 * 60_000L, p.state.value.timerLeftMs)
    }

    @Test fun changingTheTimerWhilePausedHoldsTheNewLength() {
        p.setTimer(15)
        p.play()
        now += 5 * 60_000
        p.pause()
        p.setTimer(45)
        assertEquals(45 * 60_000L, p.state.value.timerLeftMs)
        now += 60 * 60_000
        p.play()
        assertEquals(45 * 60_000L, p.state.value.timerLeftMs)
    }

    @Test fun stoppingResetsTheTimerToItsFullLength() {
        p.setTimer(30)
        p.play()
        now += 20 * 60_000; p.onTick()
        p.stop()
        assertEquals(0L, p.state.value.timerLeftMs)
        p.play()
        assertEquals(30 * 60_000L, p.state.value.timerLeftMs)
    }

    @Test fun theSecondCheckRunsOnlyWithATimer() {
        // A scope that keeps launched jobs alive without running them.
        val q = Playback(
            ApplicationProvider.getApplicationContext(), prefs = null, engine = sound,
            ticker = { now }, scope = TestScope(StandardTestDispatcher()), startService = {},
        )
        q.play()
        assertFalse(q.ticking) // no timer: nothing to count, nothing woken every second
        q.setTimer(15)
        assertTrue(q.ticking)
        q.setTimer(0)
        assertFalse(q.ticking)
        q.setTimer(30)
        q.pause()
        assertFalse(q.ticking)
        q.play()
        assertTrue(q.ticking)
        q.stop()
        assertFalse(q.ticking)
    }

    @Test fun aSoundChosenWhileStoppedIsMadeReady() {
        p.selectSound(Sound.Fire)
        assertEquals("prepare Fire", sound.log.last())
        p.play()
        p.selectSound(Sound.Birds) // while playing it crossfades instead
        assertEquals("sound Birds", sound.log.last())
    }
}
