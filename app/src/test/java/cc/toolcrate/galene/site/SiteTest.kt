package cc.toolcrate.galene.site

import cc.toolcrate.galene.sound.Preset
import cc.toolcrate.galene.sound.Sound
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The website says what the app does: its ready-made mixes are the app's own (on the home page word for word). */
class SiteTest {
    private val docs = File("../docs")

    @Test fun theHomePageCountsTheActualLibrary() {
        val home = File(docs, "index.html").readText()
        assertTrue("<dt>${Sound.entries.size} sounds</dt>" in home)
        assertTrue("<dt>${Sound.entries.size - Sound.recorded.size} made live</dt>" in home)
    }

    @Test fun theGalleryStartsWithTheFirstSlidesCaption() {
        val home = File(docs, "index.html").readText()
        val title = home.substringAfter("data-name=\"").substringBefore('"')
        val description = home.substringAfter("data-desc=\"").substringBefore('"')
        assertTrue(title.isNotBlank() && "id=\"caption-name\">$title</em>" in home)
        assertTrue(description.isNotBlank() && "id=\"caption-desc\">$description</span>" in home)
    }

    @Test fun theHomePageListsEveryReadyMadeMix() {
        val home = File(docs, "index.html").readText().replace("&#39;", "'")
        val guide = File(docs, "guide.md").readText()
        Preset.ReadyMade.forEach { p ->
            val icon = "assets/mix-${p.name.lowercase().replace(' ', '-')}.svg"
            assertTrue("Missing $icon", File(docs, icon).isFile && icon in home)
            assertTrue("index.html is missing ${p.name}", "<dt>${p.name}</dt><dd>${p.line}</dd>" in home)
            assertTrue("guide.md is missing ${p.name}", "| ${p.name} | " in guide) // the guide says all that is in each
        }
    }
}
