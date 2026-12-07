package cc.toolcrate.galene

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.toolcrate.galene.ui.about.AboutScreen
import cc.toolcrate.galene.ui.home.HomeActions
import cc.toolcrate.galene.ui.home.HomeScreen
import cc.toolcrate.galene.ui.theme.GaleneTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val playback = (application as GaleneApp).playback
        val actions = HomeActions(
            toggle = playback::toggle,
            stop = playback::stop,
            selectColour = playback::selectColour,
            setVolume = playback::setVolume,
            volumeSettled = playback::volumeSettled,
            setTimer = playback::setTimer,
        )
        setContent {
            GaleneTheme {
                val state by playback.state.collectAsStateWithLifecycle()
                var about by rememberSaveable { mutableStateOf(false) }
                if (about) {
                    BackHandler { about = false }
                    AboutScreen(onBack = { about = false })
                } else {
                    HomeScreen(state, HomeActions(
                        toggle = actions.toggle, stop = actions.stop, selectColour = actions.selectColour,
                        setVolume = actions.setVolume, volumeSettled = actions.volumeSettled,
                        setTimer = actions.setTimer, openAbout = { about = true },
                    ))
                }
            }
        }
    }
}
