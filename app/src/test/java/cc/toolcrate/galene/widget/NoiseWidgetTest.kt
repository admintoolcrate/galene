package cc.toolcrate.galene.widget

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import cc.toolcrate.galene.R
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.data.ThemeChoice
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.sound.Sound
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the widget says in each state, as a person (or TalkBack) would read it. */
@RunWith(RobolectricTestRunner::class)
class NoiseWidgetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun draw(state: PlayerState, appearance: Appearance = Appearance()): View =
        NoiseWidget.views(context, state, appearance).apply(context, FrameLayout(context))

    private fun View.text(id: Int) = findViewById<TextView>(id).text.toString()

    @Test fun readyShowsTheLastSoundAndPlay() {
        val v = draw(PlayerState(status = Status.Stopped, sound = Sound.Rain))
        assertEquals("Rain", v.text(R.id.widget_sound))
        assertEquals("Ready", v.text(R.id.widget_status))
        assertEquals("Play", v.text(R.id.widget_button_text))
        assertEquals("Play, Rain", v.findViewById<View>(R.id.widget_button).contentDescription)
    }

    @Test fun playingOffersPause() {
        val v = draw(PlayerState(status = Status.Playing, sound = Sound.Brown))
        assertEquals("Playing", v.text(R.id.widget_status))
        assertEquals("Pause", v.text(R.id.widget_button_text))
        assertEquals("Pause, Brown noise", v.findViewById<View>(R.id.widget_button).contentDescription)
    }

    @Test fun pausedOffersPlay() {
        val v = draw(PlayerState(status = Status.Paused, sound = Sound.Sea))
        assertEquals("Paused", v.text(R.id.widget_status))
        assertEquals("Play", v.text(R.id.widget_button_text))
    }

    @Test fun theSleepFadeOffersPlay() {
        // Pressing it during the fade brings the noise back, so it says Play.
        val v = draw(PlayerState(status = Status.Playing, fadingOut = true))
        assertEquals("Fading out", v.text(R.id.widget_status))
        assertEquals("Play", v.text(R.id.widget_button_text))
    }

    @Test fun aChosenThemeColoursTheText() {
        val light = draw(PlayerState(), Appearance(theme = ThemeChoice.Light))
        val dark = draw(PlayerState(), Appearance(theme = ThemeChoice.Dark))
        assertNotEquals(
            light.findViewById<TextView>(R.id.widget_sound).currentTextColor,
            dark.findViewById<TextView>(R.id.widget_sound).currentTextColor,
        )
    }

    @Test fun onlyWhatsShownRedrawsIt() {
        val a = Appearance()
        val playing = PlayerState(status = Status.Playing, timerMinutes = 30, timerLeftMs = 60_000)
        // The timer ticking doesn't redraw the widget; the status and sound do.
        assertEquals(NoiseWidget.shown(playing, a), NoiseWidget.shown(playing.copy(timerLeftMs = 59_000, volume = 10), a))
        assertNotEquals(NoiseWidget.shown(playing, a), NoiseWidget.shown(playing.copy(status = Status.Paused), a))
        assertNotEquals(NoiseWidget.shown(playing, a), NoiseWidget.shown(playing.copy(sound = Sound.Pink), a))
    }
}
