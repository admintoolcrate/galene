package cc.toolcrate.galene.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.SleepTimer
import kotlinx.coroutines.flow.first

private val Context.store by preferencesDataStore(name = "galene")

/** What Galene remembers: the last sound, volume and sleep timer. Nothing else is stored. */
data class Settings(
    val sound: Sound = Sound.Default,
    val volume: Int = DEFAULT_VOLUME,
    val timerMinutes: Int = 0,
) {
    companion object {
        const val DEFAULT_VOLUME = 60
    }
}

class Prefs(private val context: Context) {
    private val sound = stringPreferencesKey("sound")
    private val volume = intPreferencesKey("volume")
    private val timer = intPreferencesKey("timer_minutes")

    suspend fun load(): Settings {
        val p = context.store.data.first()
        return Settings(
            sound = Sound.fromKey(p[sound]),
            volume = (p[volume] ?: Settings.DEFAULT_VOLUME).coerceIn(0, 100),
            timerMinutes = (p[timer] ?: 0).takeIf { it in SleepTimer.Choices } ?: 0,
        )
    }

    suspend fun save(s: Settings) {
        context.store.edit {
            it[sound] = s.sound.key
            it[volume] = s.volume
            it[timer] = s.timerMinutes
        }
    }
}
