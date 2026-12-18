package cc.toolcrate.galene.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.Tone
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** What Galene keeps survives a round trip, and a bad file never stops the app. */
class PrefsTest {
    private val dir: File = Files.createTempDirectory("prefs").toFile()
    private val scopes = mutableListOf<CoroutineScope>()

    private fun prefs(file: File) = Prefs(
        PreferenceDataStoreFactory.create(
            corruptionHandler = StartAfresh,
            scope = CoroutineScope(Dispatchers.IO + SupervisorJob()).also { scopes += it },
            produceFile = { file },
        ),
    )

    @After fun tidy() {
        scopes.forEach { it.cancel() }
        dir.deleteRecursively()
    }

    @Test fun keepsTheLastSoundVolumeAndTimer() = runBlocking {
        val p = prefs(File(dir, "a.preferences_pb"))
        assertEquals(Settings(), p.load())
        p.save(Settings(Sound.Rain, 35, 45))
        assertEquals(Settings(Sound.Rain, 35, 45), p.load())
    }

    @Test fun keepsTheMixAndThePresets() = runBlocking {
        val p = prefs(File(dir, "m.preferences_pb"))
        val mix = Mix.solo(Sound.Brown).with(Sound.Rain, 40).with(Sound.Fire)
        p.save(Settings(mix.lead, 50, 30, mix))
        assertEquals(mix, p.load().mix)
        assertEquals(Sound.Brown, p.load().sound)
        assertEquals(emptyList<Preset>(), p.loadPresets())
        val presets = listOf(Preset("Night", mix), Preset("Desk", Mix.solo(Sound.Pink)))
        p.savePresets(presets)
        assertEquals(presets, p.loadPresets())
    }

    @Test fun keepsTheAppearance() = runBlocking {
        val p = prefs(File(dir, "b.preferences_pb"))
        assertEquals(Appearance(), p.appearance.first())
        p.setTheme(ThemeChoice.Dark)
        p.setAccent(AccentChoice.Sage)
        p.setCoverOnOpening(false)
        p.setWidgetTransparency(42)
        assertEquals(
            Appearance(ThemeChoice.Dark, AccentChoice.Sage, coverOnOpening = false, widgetTransparency = 40),
            p.appearance.first(),
        )
    }

    @Test fun aDamagedFileGivesTheDefaults() = runBlocking {
        val file = File(dir, "c.preferences_pb").apply { writeBytes(byteArrayOf(0x7f, 0x00, 0x13, 0x37, 0x42)) }
        val p = prefs(file)
        assertEquals(Settings(), p.load())
        assertEquals(Appearance(), p.appearance.first())
        // And it can be written again.
        p.save(Settings(Sound.Brown, 70, 15))
        assertEquals(Settings(Sound.Brown, 70, 15), p.load())
    }

    @Test fun anUnreadableFileGivesTheDefaultsAndWritesAreDropped() = runBlocking {
        // A folder where the file should be: every read and write fails.
        val file = File(dir, "d.preferences_pb").apply { mkdirs() }
        val p = prefs(file)
        assertEquals(Settings(), p.load())
        assertEquals(Appearance(), p.appearance.first())
        p.save(Settings(Sound.Sea, 20, 30)) // doesn't throw
        p.setTheme(ThemeChoice.Light)
    }

    @Test fun keepsToneAcrossLoads() = runBlocking {
        val p = prefs(File(dir, "tone.preferences_pb"))
        assertEquals(Tone.Original, p.load().tone)
        p.save(Settings(tone = Tone.Deep))
        assertEquals(Tone.Deep, p.load().tone)
        assertEquals(Tone.Original, Tone.fromKey("unknown"))
    }

    @Test fun keepsSleepFadeAndFallsBackForInvalidValues() = runBlocking {
        val p = prefs(File(dir, "fade.preferences_pb"))
        assertEquals(20, p.load().sleepFadeSeconds)
        p.save(Settings(sleepFadeSeconds = 180))
        assertEquals(180, p.load().sleepFadeSeconds)
        p.save(Settings(sleepFadeSeconds = -1))
        assertEquals(20, p.load().sleepFadeSeconds)
    }

    @Test fun keepsACustomTimer() = runBlocking {
        val p = prefs(File(dir, "custom.preferences_pb"))
        p.save(Settings(Sound.Pink, 70, 127))
        assertEquals(127, p.load().timerMinutes)
    }

    @Test fun outOfRangeValuesAreBroughtBack() = runBlocking {
        val p = prefs(File(dir, "e.preferences_pb"))
        p.save(Settings(Sound.Pink, 250, 481)) // outside the valid volume and timer ranges
        val s = p.load()
        assertEquals(100, s.volume)
        assertEquals(0, s.timerMinutes)
    }
}
