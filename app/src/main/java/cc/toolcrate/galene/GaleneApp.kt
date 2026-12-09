package cc.toolcrate.galene

import android.app.Application
import cc.toolcrate.galene.data.Prefs
import cc.toolcrate.galene.playback.Playback
import cc.toolcrate.galene.widget.NoiseWidget
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class GaleneApp : Application() {
    val prefs: Prefs by lazy { Prefs(this) }

    /** Made on first use, so starting the app does nothing until there's a screen. */
    val playback: Playback by lazy {
        Playback(this, prefs).also { p ->
            // Keep the widget in step with what's playing and with the appearance settings.
            MainScope().launch {
                combine(p.state, prefs.appearance, NoiseWidget::shown)
                    .distinctUntilChanged()
                    .collect { NoiseWidget.push(this@GaleneApp, p.state.value, it.appearance) }
            }
        }
    }
}
