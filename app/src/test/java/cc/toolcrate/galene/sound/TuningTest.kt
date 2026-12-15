package cc.toolcrate.galene.sound

import org.junit.Assert.assertEquals
import org.junit.Test

/** The colour scale behind the sea line: up is brighter, down is deeper, one colour at a time. */
class TuningTest {
    @Test fun scaleRunsBrightestToDeepest() =
        assertEquals(listOf(Sound.Violet, Sound.Blue, Sound.White, Sound.Pink, Sound.Brown), Sound.Scale)

    @Test fun brighterAndDeeperStep() {
        assertEquals(Sound.Pink, Sound.Brown.brighter())
        assertEquals(Sound.White, Sound.Pink.brighter())
        assertEquals(Sound.Blue, Sound.White.brighter())
        assertEquals(Sound.Pink, Sound.White.deeper())
        assertEquals(Sound.Brown, Sound.Pink.deeper())
    }

    @Test fun stopsAtTheEnds() {
        assertEquals(Sound.Violet, Sound.Violet.brighter())
        assertEquals(Sound.Brown, Sound.Brown.deeper())
    }

    @Test fun fromNatureStartsAtWhite() {
        assertEquals(Sound.White, Sound.Sea.brighter())
        assertEquals(Sound.White, Sound.Fire.deeper())
    }

    @Test fun shortNames() {
        assertEquals("Brown", Sound.Brown.shortName)
        assertEquals("Sea", Sound.Sea.shortName)
    }
}
