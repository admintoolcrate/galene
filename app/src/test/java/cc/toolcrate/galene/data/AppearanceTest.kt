package cc.toolcrate.galene.data

import cc.toolcrate.galene.widget.NoiseWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {
    @Test fun followsThePhoneUntilChosen() {
        assertTrue(Appearance().dark(phoneIsDark = true))
        assertFalse(Appearance().dark(phoneIsDark = false))
        assertFalse(Appearance(theme = ThemeChoice.Light).dark(phoneIsDark = true))
        assertTrue(Appearance(theme = ThemeChoice.Dark).dark(phoneIsDark = false))
    }

    @Test fun coverIsOffUntilChosen() = assertFalse(Appearance().coverOnOpening)

    @Test fun transparencyIsInStepsOfTen() {
        assertEquals(0, Appearance.transparency(-5))
        assertEquals(0, Appearance.transparency(4))
        assertEquals(10, Appearance.transparency(5))
        assertEquals(70, Appearance.transparency(72))
        assertEquals(100, Appearance.transparency(130))
    }

    @Test fun widgetGroundAlpha() {
        assertEquals(255, NoiseWidget.alphaFor(0))
        assertEquals(128, NoiseWidget.alphaFor(50))
        assertEquals(0, NoiseWidget.alphaFor(100))
    }

    @Test fun accentDefaultsToMonoAndRespectsSavedChoices() {
        assertEquals(AccentChoice.Mono, Appearance().accent)
        assertEquals(AccentChoice.Mono, AccentChoice.fromKey(null))
        assertEquals(AccentChoice.Mono, AccentChoice.fromKey("gold"))
        AccentChoice.entries.forEach { assertEquals(it, AccentChoice.fromKey(it.key)) }
    }

    @Test fun unknownThemeKeyFollowsThePhone() {
        assertNull(ThemeChoice.fromKey("sepia"))
        assertEquals(ThemeChoice.Dark, ThemeChoice.fromKey("dark"))
    }
}
