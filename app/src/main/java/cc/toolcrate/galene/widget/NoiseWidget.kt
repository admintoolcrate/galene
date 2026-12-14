package cc.toolcrate.galene.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import cc.toolcrate.galene.GaleneApp
import cc.toolcrate.galene.MainActivity
import cc.toolcrate.galene.R
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.data.ThemeChoice
import cc.toolcrate.galene.playback.PlaybackService
import cc.toolcrate.galene.playback.PlayerState
import cc.toolcrate.galene.playback.Status
import cc.toolcrate.galene.ui.theme.Mono
import cc.toolcrate.galene.ui.theme.accentOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The home-screen widget (docs/family-look.md, "Widgets"): the sound that's set, whether it's
 * playing, and one button, Play or Pause. Tapping anywhere else opens Galene. Its ground is the
 * page colour at the opacity the Widget transparency setting leaves; text stays ink.
 */
class NoiseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as GaleneApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val appearance = app.prefs.appearance.first()
                app.playback.whenLoaded { push(context, app.playback.state.value, appearance) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** What the widget shows; it is redrawn only when one of these changes. */
        data class Shown(val status: Status, val fading: Boolean, val sound: String, val appearance: Appearance)

        fun shown(state: PlayerState, appearance: Appearance) =
            Shown(state.status, state.fadingOut, state.sound.key, appearance)

        /** Draws every Galene widget on the home screen, if there are any. */
        fun push(context: Context, state: PlayerState, appearance: Appearance) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, NoiseWidget::class.java))
            if (ids.isEmpty()) return
            manager.updateAppWidget(ids, views(context, state, appearance))
        }

        fun views(context: Context, state: PlayerState, appearance: Appearance): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget)
            val playing = state.status == Status.Playing && !state.fadingOut
            v.setTextViewText(R.id.widget_sound, state.sound.label)
            v.setTextViewText(
                R.id.widget_status,
                context.getString(
                    when {
                        state.fadingOut -> R.string.status_fading
                        state.status == Status.Playing -> R.string.status_playing
                        state.status == Status.Paused -> R.string.status_paused
                        else -> R.string.status_ready
                    },
                ),
            )
            val button = context.getString(if (playing) R.string.pause else R.string.play)
            v.setTextViewText(R.id.widget_button_text, button)
            v.setContentDescription(R.id.widget_button, "$button, ${state.sound.label}")

            // 0 % transparent is the page colour itself; 100 % leaves only the text.
            v.setInt(R.id.widget_ground, "setImageAlpha", alphaFor(appearance.widgetTransparency))
            colour(context, v, appearance)

            v.setOnClickPendingIntent(
                R.id.widget_button,
                PendingIntent.getForegroundService(
                    context, 1,
                    Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_TOGGLE),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            v.setOnClickPendingIntent(
                R.id.widget_open,
                PendingIntent.getActivity(
                    context, 2,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            return v
        }

        /**
         * The widget's colours: the page, ink and muted text, and the accent for its one button with the
         * page colour on it. With a chosen theme they are fixed; following the phone, Android 12 and later
         * switch them with the phone, and earlier versions take the phone's mode now.
         */
        private fun colour(context: Context, v: RemoteViews, appearance: Appearance) {
            val accent = accentOf(appearance.accent)
            fun set(id: Int, method: String, pick: (Boolean) -> Color) {
                val theme = appearance.theme
                when {
                    theme != null -> v.setInt(id, method, pick(theme == ThemeChoice.Dark).toArgb())
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                        v.setColorInt(id, method, pick(false).toArgb(), pick(true).toArgb())
                    else -> v.setInt(id, method, pick(phoneIsDark(context)).toArgb())
                }
            }
            set(R.id.widget_ground, "setColorFilter", Mono::page)
            set(R.id.widget_sound, "setTextColor", Mono::ink)
            set(R.id.widget_status, "setTextColor", Mono::muted)
            set(R.id.widget_button_ground, "setColorFilter", accent::accent)
            set(R.id.widget_button_text, "setTextColor", Mono::page)
        }

        private fun phoneIsDark(context: Context): Boolean =
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        /** The ground's alpha, 0..255, for a transparency of 0..100 %. */
        fun alphaFor(transparency: Int): Int = ((100 - transparency.coerceIn(0, 100)) * 255 + 50) / 100
    }
}
