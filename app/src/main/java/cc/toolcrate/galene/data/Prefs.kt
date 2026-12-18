package cc.toolcrate.galene.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.SleepTimer
import cc.toolcrate.galene.sound.Tone
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * A damaged settings file is replaced with an empty one: Galene starts with its defaults
 * rather than failing to open.
 */
internal val StartAfresh = ReplaceFileCorruptionHandler { emptyPreferences() }

private val Context.galeneStore by preferencesDataStore(name = "galene", corruptionHandler = StartAfresh)

/** What Galene remembers of what's playing: the last mix (its lead [sound]), volume and sleep timer. */
data class Settings(
    val sound: Sound = Sound.Default,
    val volume: Int = DEFAULT_VOLUME,
    val timerMinutes: Int = 0,
    val mix: Mix = Mix.solo(sound),
    val tone: Tone = Tone.Original,
    val sleepFadeSeconds: Int = SleepTimer.DEFAULT_FADE_SECONDS,
) {
    companion object {
        const val DEFAULT_VOLUME = 60
    }
}

/** Light or Dark, once chosen; until then the app follows the phone. */
enum class ThemeChoice(val key: String) {
    Light("light"), Dark("dark");

    companion object {
        fun fromKey(key: String?): ThemeChoice? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The accent theme (docs/family-look.md, "Accent themes"): Mono until chosen. The family's Tide
 * was Galene's first default; the owner found it too blue, so Galene starts in plain ink.
 */
enum class AccentChoice(val key: String) {
    Mono("mono"), Slate("slate"), Sage("sage"), Dusk("dusk"), Tide("tide");

    companion object {
        val Default = Mono
        fun fromKey(key: String?): AccentChoice = entries.firstOrNull { it.key == key } ?: Default
    }
}

/** How Galene looks (Settings → Appearance, the same in every ToolCrate app). */
data class Appearance(
    /** null: follow the phone. */
    val theme: ThemeChoice? = null,
    val accent: AccentChoice = AccentChoice.Default,
    /** Off until chosen, so Galene opens straight to its page. */
    val coverOnOpening: Boolean = false,
    /** The widget's transparency, 0..100 in steps of 10: 0 is the page colour, 100 is clear. */
    val widgetTransparency: Int = 0,
) {
    /** True when the app should be dark, given whether the phone is. */
    fun dark(phoneIsDark: Boolean): Boolean = theme?.let { it == ThemeChoice.Dark } ?: phoneIsDark

    companion object {
        fun transparency(value: Int): Int = ((value.coerceIn(0, 100) + 5) / 10) * 10
    }
}

/**
 * Reads and writes the few things Galene keeps. Nothing here throws: a file that can't be read
 * gives the defaults, and a change that can't be written is simply not kept.
 */
class Prefs(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.galeneStore)

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    private val sound = stringPreferencesKey("sound")
    private val mix = stringPreferencesKey("mix")
    private val presets = stringPreferencesKey("presets")
    private val volume = intPreferencesKey("volume")
    private val timer = intPreferencesKey("timer_minutes")
    private val tone = stringPreferencesKey("tone")
    private val sleepFade = intPreferencesKey("sleep_fade_seconds")
    private val theme = stringPreferencesKey("theme")
    private val accent = stringPreferencesKey("accent")
    private val cover = booleanPreferencesKey("cover_on_opening")
    private val widgetTransparency = intPreferencesKey("widget_transparency")

    suspend fun load(): Settings {
        val p = data.first()
        // Before mixing there was only "sound": that sound alone.
        val m = Mix.decode(p[mix]) ?: Mix.solo(Sound.fromKey(p[sound]))
        return Settings(
            sound = m.lead,
            mix = m,
            volume = (p[volume] ?: Settings.DEFAULT_VOLUME).coerceIn(0, 100),
            timerMinutes = (p[timer] ?: 0).takeIf { it in 0..SleepTimer.MAX_MINUTES } ?: 0,
            tone = Tone.fromKey(p[tone]),
            sleepFadeSeconds = SleepTimer.fadeSeconds(p[sleepFade]),
        )
    }

    suspend fun save(s: Settings) = edit {
        it[sound] = s.mix.lead.key
        it[mix] = s.mix.encode()
        it[volume] = s.volume
        it[timer] = s.timerMinutes
        it[tone] = s.tone.key
        it[sleepFade] = SleepTimer.fadeSeconds(s.sleepFadeSeconds)
    }

    /** The saved mixes, by the names the person gave them. */
    suspend fun loadPresets(): List<Preset> = Preset.decode(data.first()[presets])

    suspend fun savePresets(list: List<Preset>) = edit { it[presets] = Preset.encode(list) }

    val appearance: Flow<Appearance> = data.map(::appearanceOf).distinctUntilChanged()

    private fun appearanceOf(p: Preferences) = Appearance(
        theme = ThemeChoice.fromKey(p[theme]),
        accent = AccentChoice.fromKey(p[accent]),
        coverOnOpening = p[cover] ?: false,
        widgetTransparency = Appearance.transparency(p[widgetTransparency] ?: 0),
    )

    suspend fun setTheme(choice: ThemeChoice) = edit { it[theme] = choice.key }
    suspend fun setAccent(choice: AccentChoice) = edit { it[accent] = choice.key }
    suspend fun setCoverOnOpening(on: Boolean) = edit { it[cover] = on }
    suspend fun setWidgetTransparency(percent: Int) =
        edit { it[widgetTransparency] = Appearance.transparency(percent) }

    /** A full disk or a file that can't be written: the change just isn't kept. */
    private suspend fun edit(change: (MutablePreferences) -> Unit) {
        try {
            store.edit(change)
        } catch (e: IOException) {
            // Nothing to tell the person: the app goes on with what it has.
        }
    }
}
