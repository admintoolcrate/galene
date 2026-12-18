package cc.toolcrate.galene.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.ui.theme.GaleneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The sea line tunes without dragging (TalkBack's Brighter and Deeper); sounds tap into the mix. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HomeScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    /** Shows [sound] alone; what each action was called with goes into the returned log. */
    private fun show(sound: Sound, state: PlayerState = PlayerState(sound = sound)): MutableList<String> {
        val log = mutableListOf<String>()
        rule.setContent {
            GaleneTheme {
                HomeScreen(state, HomeActions(
                    selectSound = { log += "alone $it" },
                    toggleSound = { log += "toggle $it" },
                    tuneColour = { log += "colour $it" },
                    savePreset = { log += "save $it" },
                    loadPreset = { log += "load ${it.name}" },
                    deletePreset = { log += "delete ${it.name}" },
                    editPreset = { preset, name, replace -> log += "edit ${preset.name} $name $replace" },
                    setTimer = { log += "timer $it" },
                    toggleMute = { log += "mute $it" },
                    toggleSolo = { log += "solo $it" },
                    setBalance = { sound, value -> log += "balance $sound $value" },
                ))
            }
        }
        return log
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
        assertEquals(listOf("colour White", "colour Brown"), chosen)
    }

    @Test fun noiseColourCanBeTunedWithoutDragging() {
        val log = show(Sound.Pink)
        rule.onNodeWithText("Brighter").performScrollTo().performClick()
        rule.onNodeWithText("Deeper").performScrollTo().performClick()
        assertEquals(listOf("colour White", "colour Brown"), log)
    }

    @Test fun fullNatureMixExplainsUnavailableTuningAndCanBeReplaced() {
        val mix = Mix.solo(Sound.Sea).with(Sound.Rain).with(Sound.Wind).with(Sound.Fire)
        val log = show(Sound.Sea, PlayerState(sound = Sound.Sea, layers = mix))
        rule.onNodeWithText("Brighter").assertIsNotEnabled()
        rule.onNodeWithText("Deeper").assertIsNotEnabled()
        rule.onNodeWithText("Remove a sound before adding a noise colour.").assertExists()
        rule.onNodeWithText("Crickets").performScrollTo().assertIsNotEnabled()
        rule.onNodeWithText("Replace mix").performScrollTo().performClick()
        rule.onNodeWithText("Crickets").performScrollTo().assertIsEnabled().performClick()
        rule.onNodeWithText("Replace mix").assertExists()
        assertEquals(listOf("alone Crickets"), log)
    }

    @Test fun aSoundTapsIntoTheMixAndHoldsToPlayAlone() {
        val log = show(Sound.Brown)
        rule.onNodeWithText("Crickets").performScrollTo().performClick()
        rule.onNodeWithText("Fire").performScrollTo().performTouchInput { longClick() }
        assertEquals(listOf("toggle Crickets", "alone Fire"), log)
    }

    @Test fun transportRemainsVisibleWhileBrowsing() {
        show(Sound.Brown)
        rule.onNodeWithText("Crickets").performScrollTo()
        rule.onNodeWithText("Play").assertExists()
        rule.onNodeWithText("Play").performClick()
    }

    @Test fun soundLibraryCanBeFiltered() {
        show(Sound.Brown)
        rule.onNodeWithText("Sound library").performScrollTo()
        // The group headings and chips share labels in the unfiltered list.
        rule.onNodeWithText("All").performScrollTo().performClick()
        rule.onNode(hasText("Outdoors") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
            .performScrollTo().performClick()
        rule.onNodeWithText("Crickets").assertExists()
        rule.onNodeWithText("Waterfall").assertDoesNotExist()
    }

    @Test fun customTimerCanBeEntered() {
        val log = show(Sound.Brown)
        rule.onNodeWithText("Sleep timer").performScrollTo().performClick()
        rule.onNodeWithText("Custom").performScrollTo().performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("127")
        rule.onNodeWithText("Set timer").performClick()
        assertEquals(listOf("timer 127"), log)
    }

    @Test fun layerControlsAreDiscoverableAndAccessible() {
        val log = show(Sound.Brown, PlayerState(layers = Mix.solo(Sound.Brown).with(Sound.Rain)))
        rule.onNodeWithContentDescription("Mute Rain").assertDoesNotExist()
        rule.onNodeWithText("Rain controls").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Mute Rain").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Solo Rain").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Stereo balance for Rain").performScrollTo().assertExists()
        rule.onNodeWithText("Reset to centre").performScrollTo().assertExists()
        assertEquals(listOf("mute Rain", "solo Rain"), log)
    }

    @Test fun editPresetCanRenameAndUseCurrentMix() {
        val night = Preset("Night", Mix.solo(Sound.Brown))
        val log = show(Sound.Pink, PlayerState(sound = Sound.Pink, presets = listOf(night)))
        rule.onNodeWithText("Manage presets").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Edit Night").performScrollTo().performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement("Evening")
        rule.onNodeWithText("Use current mix instead").performClick()
        rule.onNodeWithText("Save").performClick()
        assertEquals(listOf("edit Night Evening true"), log)
    }

    @Test fun visiblePresetCardRespondsToTapAndHold() {
        val night = Preset("Night", Mix.solo(Sound.Brown))
        val log = mutableListOf<String>()
        rule.setContent {
            GaleneTheme {
                Column {
                    QuickMixes(PlayerState(sound = Sound.Pink, presets = listOf(night)), HomeActions(
                        loadPreset = { log += it.name },
                    ))
                }
            }
        }
        rule.onNodeWithText("Night").performClick()
        rule.onNodeWithText("Night").performTouchInput { longClick() }
        rule.onNodeWithText("Edit preset").assertExists()
        assertEquals(listOf("Night"), log)
    }

    @Test fun aMixCanBeSavedAndPresetsLoaded() {
        val night = Preset("Night", Mix.solo(Sound.Brown).with(Sound.Rain))
        val log = show(Sound.Brown, PlayerState(sound = Sound.Pink, layers = Mix.solo(Sound.Pink).with(Sound.Sea), presets = listOf(night)))
        rule.onNodeWithText("Save as preset").performScrollTo().performClick()
        rule.onNode(hasSetTextAction() and hasText("Pink + Sea")).assertExists() // the name it suggests
        rule.onNodeWithText("Save").performClick()
        // The horizontal shelf is inside a vertical scroller. Exercise its accessibility
        // actions here; separate visible-shelf test below verifies actual touch dispatch.
        rule.onNodeWithText("Night").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Manage presets").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Edit Night").performScrollTo().performClick()
        rule.onNodeWithText("Delete").performClick()
        rule.onNodeWithText("Delete").performClick()
        rule.onNodeWithText("Fussy baby").performSemanticsAction(SemanticsActions.OnClick)
        rule.onNodeWithText("Delete").assertDoesNotExist()
        assertEquals(listOf("save Pink + Sea", "load Night", "delete Night", "load Fussy baby"), log)
    }
}
