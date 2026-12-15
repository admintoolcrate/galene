package cc.toolcrate.galene.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.ui.theme.GaleneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The sea line can be tuned without dragging: TalkBack's Brighter and Deeper actions, and the scale. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun show(sound: Sound): MutableList<Sound> {
        val chosen = mutableListOf<Sound>()
        rule.setContent { GaleneTheme { HomeScreen(PlayerState(sound = sound), HomeActions(selectSound = { chosen += it })) } }
        return chosen
    }

    private fun act(label: String) {
        val node = rule.onNodeWithContentDescription("The sea line", substring = true).fetchSemanticsNode()
        val action = node.config[SemanticsActions.CustomActions].first { it.label == label }
        rule.runOnIdle { action.action() }
    }

    @Test fun brighterAndDeeperActions() {
        val chosen = show(Sound.Pink)
        act("Brighter")
        act("Deeper")
        assertEquals(listOf(Sound.White, Sound.Brown), chosen)
    }

    @Test fun theScalePicksAColour() {
        val chosen = show(Sound.Brown)
        rule.onNodeWithText("violet").performClick()
        assertEquals(listOf(Sound.Violet), chosen)
    }

    @Test fun natureSoundsAreListed() {
        val chosen = show(Sound.Brown)
        rule.onNodeWithText("Crickets").performScrollTo().performClick()
        assertEquals(listOf(Sound.Crickets), chosen)
    }
}
