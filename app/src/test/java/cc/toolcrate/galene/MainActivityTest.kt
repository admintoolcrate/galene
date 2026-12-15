package cc.toolcrate.galene

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test fun volumeButtonsSetTheMediaVolume() {
        Robolectric.buildActivity(MainActivity::class.java).use { c ->
            c.setup()
            assertEquals(AudioManager.STREAM_MUSIC, c.get().volumeControlStream)
        }
    }
}
