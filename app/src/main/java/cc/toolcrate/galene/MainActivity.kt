package cc.toolcrate.galene

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cc.toolcrate.galene.data.AccentChoice
import cc.toolcrate.galene.data.Appearance
import cc.toolcrate.galene.ui.about.AboutScreen
import cc.toolcrate.galene.ui.components.CoverGate
import cc.toolcrate.galene.ui.components.GaleneIdentity
import cc.toolcrate.galene.ui.components.isLauncherStart
import cc.toolcrate.galene.ui.home.HomeActions
import cc.toolcrate.galene.ui.home.HomeScreen
import cc.toolcrate.galene.ui.settings.SettingsActions
import cc.toolcrate.galene.ui.settings.SettingsScreen
import cc.toolcrate.galene.ui.theme.GaleneTheme
import kotlinx.coroutines.launch

/** Galene's three pages. No navigation library: the app is small. */
enum class Page { Home, Settings, About }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The phone's volume buttons set Galene's volume here even before Play, so it can be
        // turned down at night before anything sounds (not the ringer, as they would otherwise).
        volumeControlStream = AudioManager.STREAM_MUSIC
        val app = application as GaleneApp
        val playback = app.playback
        val prefs = app.prefs
        val launched = isLauncherStart(intent, savedInstanceState)
        setContent {
            // null until read: the theme follows the phone and the cover waits on the page colour.
            val appearance: Appearance? by prefs.appearance.collectAsStateWithLifecycle(initialValue = null)
            val phoneDark = isSystemInDarkTheme()
            val dark = appearance?.dark(phoneDark) ?: phoneDark
            var page by rememberSaveable { mutableStateOf(Page.Home) }

            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }

            GaleneTheme(dark = dark, accent = appearance?.accent ?: AccentChoice.Default) {
                val scope = rememberCoroutineScope()
                CoverGate(GaleneIdentity, launched, appearance?.coverOnOpening, MaterialTheme.colorScheme.background) {
                    val state by playback.state.collectAsStateWithLifecycle()
                    when (page) {
                        Page.Home -> HomeScreen(state, HomeActions(
                            toggle = playback::toggle,
                            stop = playback::stop,
                            selectSound = playback::selectSound,
                            toggleSound = playback::toggleSound,
                            setLevel = playback::setLevel,
                            levelSettled = playback::levelSettled,
                            toggleMute = playback::toggleMute,
                            toggleSolo = playback::toggleSolo,
                            clearSolo = playback::clearSolo,
                            setBalance = playback::setBalance,
                            tuneColour = playback::tuneColour,
                            loadPreset = playback::playPreset,
                            savePreset = playback::savePreset,
                            deletePreset = playback::deletePreset,
                            editPreset = playback::editPreset,
                            setVolume = playback::setVolume,
                            volumeSettled = playback::volumeSettled,
                            setTimer = playback::setTimer,
                            openSettings = { page = Page.Settings },
                        ))
                        Page.Settings -> {
                            BackHandler { page = Page.Home }
                            SettingsScreen(appearance ?: Appearance(), state, SettingsActions(
                                back = { page = Page.Home },
                                setTheme = { scope.launch { prefs.setTheme(it) } },
                                setAccent = { scope.launch { prefs.setAccent(it) } },
                                setCoverOnOpening = { scope.launch { prefs.setCoverOnOpening(it) } },
                                setWidgetTransparency = { scope.launch { prefs.setWidgetTransparency(it) } },
                                openAbout = { page = Page.About },
                                setTone = playback::setTone,
                                setSleepFade = playback::setSleepFade,
                            ))
                        }
                        Page.About -> {
                            BackHandler { page = Page.Settings }
                            AboutScreen(onBack = { page = Page.Settings })
                        }
                    }
                }
            }
        }
    }
}
