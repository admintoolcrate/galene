package cc.toolcrate.galene.site

import cc.toolcrate.galene.sound.Preset
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The website says what the app does: its ready-made mixes are the app's own (on the home page word for word). */
class SiteTest {
    private val docs = File("../docs")

    @Test fun theHomePageListsEveryReadyMadeMix() {
        val home = File(docs, "index.html").readText().replace("&#39;", "'")
        val guide = File(docs, "guide.md").readText()
        Preset.ReadyMade.forEach { p ->
            assertTrue("index.html is missing ${p.name}", "<dt>${p.name}</dt><dd>${p.line}</dd>" in home)
            assertTrue("guide.md is missing ${p.name}", "| ${p.name} | " in guide) // the guide says all that is in each
        }
    }
}
