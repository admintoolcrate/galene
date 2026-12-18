package cc.toolcrate.galene.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.data.ThemeChoice
import cc.toolcrate.galene.ui.about.AboutScreen
import cc.toolcrate.galene.ui.settings.SettingsActions
import cc.toolcrate.galene.ui.settings.SettingsScreen
import cc.toolcrate.galene.widget.NoiseWidget
import cc.toolcrate.galene.ui.home.HomeActions
import cc.toolcrate.galene.ui.home.HomeScreen
import cc.toolcrate.galene.ui.theme.GaleneTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import cc.toolcrate.galene.data.AccentChoice
import cc.toolcrate.galene.ui.components.CoverPage
import cc.toolcrate.galene.ui.components.GaleneIdentity
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Shared: draw [content] in the activity and save the whole window. */
internal fun shoot(
    rule: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>,
    dir: String,
    name: String,
    content: @Composable () -> Unit,
    accent: AccentChoice = AccentChoice.Default,
    before: () -> Unit = {},
) {
    rule.setContent { GaleneTheme(accent = accent) { content() } }
    rule.waitForIdle()
    before()
    rule.waitForIdle()
    val v = rule.activity.window.decorView
    val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
    v.draw(Canvas(bmp))
    val out = File(dir).apply { mkdirs() }
    File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
}

internal val playing = PlayerState(
    status = Status.Playing, sound = Sound.Brown, volume = 60, timerMinutes = 30, timerLeftMs = 28 * 60_000L + 14_000,
)

/** Brown with rain under it, and two saved presets. */
internal val mixing = playing.copy(
    layers = Mix.solo(Sound.Brown).with(Sound.Rain, 55),
    presets = listOf(
        Preset("Night", Mix.solo(Sound.Brown).with(Sound.Rain, 40).with(Sound.Fire, 30)),
        Preset("Focus", Mix.solo(Sound.Pink).with(Sound.Brook, 50)),
    ),
)

/**
 * Real screens, tall enough to see everything, for reviewing the design.
 * ./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.screenshots.Screenshots'
 * → app/build/screenshots
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h1500dp-xxhdpi")
class Screenshots {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val dir = "build/screenshots"

    private fun set(prefix: String) {
        shoot(rule, dir, "$prefix-home-playing", { HomeScreen(playing, HomeActions()) })
    }

    private fun settings(prefix: String, appearance: Appearance = Appearance(widgetTransparency = 30)) =
        shoot(rule, dir, "$prefix-settings", { SettingsScreen(appearance, playing, SettingsActions()) })

    /** The home-screen widget as a launcher would draw it, on a plain grey for a wallpaper. */
    private fun widget(name: String, appearance: Appearance, state: PlayerState = playing) = shoot(rule, dir, name, {
        Box(Modifier.fillMaxSize().background(Color(0xFF8A8A8A))) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    NoiseWidget.views(ctx, state, appearance).apply(ctx, android.widget.FrameLayout(ctx))
                },
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(88.dp),
            )
        }
    })

    @Test fun light() = set("light")
    @Test fun dark() { RuntimeEnvironment.setQualifiers("+night"); set("dark") }
    @Test fun big() { RuntimeEnvironment.setFontScale(2f); set("big") }

    @Test fun stopped() = shoot(rule, dir, "light-home-ready", { HomeScreen(PlayerState(sound = Sound.Pink), HomeActions()) })
    @Test fun paused() = shoot(rule, dir, "light-home-paused", {
        HomeScreen(playing.copy(status = Status.Paused, timerLeftMs = 12 * 60_000L), HomeActions())
    })
    @Test fun nature() = shoot(rule, dir, "light-home-nature", { HomeScreen(playing.copy(sound = Sound.Sea), HomeActions()) })
    @Test fun trainAndLeaves() = shoot(rule, dir, "light-home-train-leaves", {
        val layers = Mix.solo(Sound.Train).with(Sound.Leaves, 45)
        HomeScreen(playing.copy(sound = layers.lead, layers = layers), HomeActions())
    })
    @Test fun natureDark() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "dark-home-nature", { HomeScreen(playing.copy(sound = Sound.Fire), HomeActions()) }) }
    @Test fun about() = shoot(rule, dir, "light-about", { AboutScreen {} })
    @Test fun settingsLight() = settings("light")
    @Test fun settingsDark() { RuntimeEnvironment.setQualifiers("+night"); settings("dark", Appearance(theme = ThemeChoice.Dark, widgetTransparency = 60)) }
    @Test fun settingsBig() { RuntimeEnvironment.setFontScale(2f); settings("big") }
    @Test fun widgetLight() = widget("light-widget", Appearance())
    @Test fun widgetHalf() = widget("light-widget-half", Appearance(widgetTransparency = 50), PlayerState(sound = Sound.Rain))
    @Test fun widgetDark() = widget("dark-widget", Appearance(theme = ThemeChoice.Dark, widgetTransparency = 20))
    @Test fun widgetTide() = widget("light-widget-tide", Appearance(theme = ThemeChoice.Light, accent = AccentChoice.Tide))
    @Test fun sage() = shoot(rule, dir, "light-home-sage", { HomeScreen(playing, HomeActions()) }, AccentChoice.Sage)
    @Test fun slateDark() {
        RuntimeEnvironment.setQualifiers("+night")
        shoot(rule, dir, "dark-settings-slate", {
            SettingsScreen(Appearance(theme = ThemeChoice.Dark, accent = AccentChoice.Slate), playing, SettingsActions())
        }, AccentChoice.Slate)
    }
    @Test fun mixLight() = shoot(rule, dir, "light-home-mix", { HomeScreen(mixing, HomeActions()) })
    @Test fun mixDark() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "dark-home-mix", { HomeScreen(mixing, HomeActions()) }) }
    @Test fun mixBig() { RuntimeEnvironment.setFontScale(2f); shoot(rule, dir, "big-home-mix", { HomeScreen(mixing, HomeActions()) }) }
    @Test fun fullMixReplacement() = shoot(rule, dir, "light-replace-mix", {
        val mix = Mix.solo(Sound.Sea).with(Sound.Rain).with(Sound.Wind).with(Sound.Fire)
        HomeScreen(playing.copy(sound = mix.lead, layers = mix), HomeActions())
    }, before = {
        rule.onNodeWithText("Replace mix").performScrollTo().performClick()
        rule.onNodeWithText("Choose one sound to replace the current mix. Saved presets stay unchanged.").performScrollTo()
    })
    @Test fun expandedMixer() = shoot(rule, dir, "light-mixer-details", { HomeScreen(mixing, HomeActions()) }, before = {
        rule.onNodeWithText("Rain controls").performScrollTo().performClick()
    })
    @Test fun cover() = shoot(rule, dir, "cover", { CoverPage(GaleneIdentity) })
    @Test fun aboutDark() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "dark-about", { AboutScreen {} }) }
}

/**
 * Google Play phone screenshots: 1080 x 1920 (9:16), real screens.
 * ./gradlew testDebugUnitTest -Pscreenshots=true --tests 'cc.toolcrate.galene.screenshots.StoreScreenshots'
 * → app/build/store-screenshots, then copy to docs/play-store/screenshots.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
class StoreScreenshots {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val dir = "build/store-screenshots"

    /** Bring a section to the top of the scrolling viewport, not merely its bottom edge. */
    private fun frameSection(label: String) {
        val section = rule.onNodeWithText(label)
        section.performScrollTo()
        rule.waitForIdle()
        val viewport = rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
        val delta = section.fetchSemanticsNode().boundsInRoot.top - viewport.fetchSemanticsNode().boundsInRoot.top
        if (delta > 0) viewport.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, delta) }
        rule.waitForIdle()
    }

    // Dark first (docs/family-look.md, "Dark first").
    @Test fun s1() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "1-playing", { HomeScreen(mixing.copy(presets = emptyList()), HomeActions()) }) }
    @Test fun s2() = shoot(rule, dir, "2-colours", {
        val baby = Preset.ReadyMade.first().mix
        HomeScreen(playing.copy(sound = baby.lead, layers = baby, timerMinutes = 0, timerLeftMs = 0), HomeActions())
    }, before = { frameSection("Mixes") })
    @Test fun s3() = shoot(rule, dir, "3-nature", { HomeScreen(mixing, HomeActions()) }, before = {
        frameSection("Sound library")
    })
    @Test fun s4() = shoot(rule, dir, "4-timer", { HomeScreen(playing, HomeActions()) }, before = {
        rule.onNodeWithText("Sleep timer").performScrollTo().performClick()
        rule.onNodeWithText("Custom").performScrollTo()
    })
    @Test fun s5() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "5-night", { HomeScreen(playing.copy(sound = Sound.Rain), HomeActions()) }) }
    @Test fun s6() = shoot(rule, dir, "6-about", { AboutScreen {} })
    @Test fun s7() = shoot(rule, dir, "7-settings", {
        SettingsScreen(Appearance(widgetTransparency = 30), playing.copy(sound = Sound.Sea), SettingsActions())
    }, before = { frameSection("Audio") })
}

// A compact phone and large font are explicit review targets, not just tall review canvases.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h568dp-xxhdpi")
class CompactScreenshots {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun compactHome() = shoot(rule, "build/screenshots", "compact-home", { HomeScreen(mixing, HomeActions()) })
    @Test fun compactLargeText() {
        RuntimeEnvironment.setFontScale(2f)
        shoot(rule, "build/screenshots", "compact-large-text", { HomeScreen(mixing, HomeActions()) })
    }
}
