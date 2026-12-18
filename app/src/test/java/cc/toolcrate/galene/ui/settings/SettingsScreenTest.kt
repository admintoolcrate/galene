package cc.toolcrate.galene.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.ui.theme.GaleneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun choosesLongerSleepFade() {
        val choices = mutableListOf<Int>()
        rule.setContent {
            GaleneTheme {
                SettingsScreen(Appearance(), PlayerState(), SettingsActions(
                    setSleepFade = { choices += it },
                ))
            }
        }
        rule.onNodeWithText("3 min").performScrollTo().performClick()
        assertEquals(listOf(180), choices)
    }
}
