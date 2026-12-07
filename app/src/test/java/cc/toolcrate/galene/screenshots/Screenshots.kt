package cc.toolcrate.galene.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.ui.about.AboutScreen
import cc.toolcrate.galene.ui.home.HomeActions
import cc.toolcrate.galene.ui.home.HomeScreen
import cc.toolcrate.galene.ui.theme.GaleneTheme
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
    before: () -> Unit = {},
) {
    rule.setContent { GaleneTheme { content() } }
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

    @Test fun light() = set("light")
    @Test fun dark() { RuntimeEnvironment.setQualifiers("+night"); set("dark") }
    @Test fun big() { RuntimeEnvironment.setFontScale(2f); set("big") }

    @Test fun stopped() = shoot(rule, dir, "light-home-ready", { HomeScreen(PlayerState(sound = Sound.Pink), HomeActions()) })
    @Test fun paused() = shoot(rule, dir, "light-home-paused", {
        HomeScreen(playing.copy(status = Status.Paused, timerLeftMs = 12 * 60_000L), HomeActions())
    })
    @Test fun nature() = shoot(rule, dir, "light-home-nature", { HomeScreen(playing.copy(sound = Sound.Sea), HomeActions()) })
    @Test fun natureDark() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "dark-home-nature", { HomeScreen(playing.copy(sound = Sound.Fire), HomeActions()) }) }
    @Test fun about() = shoot(rule, dir, "light-about", { AboutScreen {} })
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

    @Test fun s1() = shoot(rule, dir, "1-playing", { HomeScreen(playing, HomeActions()) })
    @Test fun s2() = shoot(rule, dir, "2-colours", { HomeScreen(playing.copy(sound = Sound.Pink), HomeActions()) }) {
        rule.onNodeWithText("Violet noise").performScrollTo()
    }
    @Test fun s3() = shoot(rule, dir, "3-nature", { HomeScreen(playing.copy(sound = Sound.Sea), HomeActions()) }) {
        rule.onNodeWithText("Fire").performScrollTo()
    }
    @Test fun s4() = shoot(rule, dir, "4-timer", { HomeScreen(playing, HomeActions()) }) {
        rule.onNodeWithText("No ads, no accounts. Everything stays on your phone.").performScrollTo()
    }
    @Test fun s5() { RuntimeEnvironment.setQualifiers("+night"); shoot(rule, dir, "5-night", { HomeScreen(playing.copy(sound = Sound.Rain), HomeActions()) }) }
    @Test fun s6() = shoot(rule, dir, "6-about", { AboutScreen {} })
}
