package cc.toolcrate.galene.playback

import cc.toolcrate.galene.sound.Clip
import cc.toolcrate.galene.sound.ClipLibrary
import cc.toolcrate.galene.sound.Sound
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NoiseEngineTest {
    @Test fun preparingDecodesOnlyRecordings() {
        val asked = mutableListOf<Sound>()
        val engine = NoiseEngine(ClipLibrary { asked += it; Clip() })
        Sound.entries.forEach(engine::prepare)
        assertEquals(Sound.recorded, asked)
    }
}
