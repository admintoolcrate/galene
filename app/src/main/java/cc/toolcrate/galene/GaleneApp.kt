package cc.toolcrate.galene

import android.app.Application
import cc.toolcrate.galene.data.Prefs
import cc.toolcrate.galene.playback.Playback

class GaleneApp : Application() {
    /** Made on first use, so starting the app does nothing until there's a screen. */
    val playback: Playback by lazy { Playback(this, Prefs(this)) }
}
