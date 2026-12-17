package cc.toolcrate.galene.ui.theme

import androidx.compose.ui.graphics.Color
import cc.toolcrate.galene.data.AccentChoice

/**
 * The ToolCrate family palette (docs/family-look.md, "Colour"): black on white, or white on true
 * black, with neutral greys and one quiet accent the person chooses (Mono, plain ink, by default). There is no red anywhere: errors are said in words, in ink.
 */
object Mono {
    // Light
    val Page = Color(0xFFFFFFFF)
    val Card = Color(0xFFF7F7F7)
    val Raised = Color(0xFFF0F0F0)
    val High = Color(0xFFF3F3F3)
    val Ink = Color(0xFF111111)
    val Muted = Color(0xFF6E6E6E)
    val Line = Color(0xFFD0D0D0)
    /** The edge of a button, field, chip or choice: 3:1 against the page. */
    val Outline = Color(0xFF8E8E8E)
    val Hairline = Color(0xFFEAEAEA)
    val Off = Color(0xFFEBEBEB)

    // Dark: true black, and an off-white ink that doesn't glare.
    val NightPage = Color(0xFF000000)
    val NightCard = Color(0xFF0E0E0E)
    val NightRaised = Color(0xFF171717)
    val NightHigh = Color(0xFF121212)
    val NightInk = Color(0xFFEDEDED)
    val NightMuted = Color(0xFF8E8E8E)
    val NightLine = Color(0xFF363636)
    val NightOutline = Color(0xFF636363)
    val NightHairline = Color(0xFF1C1C1C)
    val NightOff = Color(0xFF1E1E1E)

    fun page(dark: Boolean) = if (dark) NightPage else Page
    fun ink(dark: Boolean) = if (dark) NightInk else Ink
    fun muted(dark: Boolean) = if (dark) NightMuted else Muted
    fun off(dark: Boolean) = if (dark) NightOff else Off
}

/** One accent theme: its accent and tint by day and at night. Text on the accent is the page colour. */
class Accent(private val day: Color, private val night: Color, private val dayTint: Color, private val nightTint: Color) {
    fun accent(dark: Boolean) = if (dark) night else day
    fun tint(dark: Boolean) = if (dark) nightTint else dayTint
}

/** The five accent themes, the same in every ToolCrate app (docs/family-look.md, "Accent themes"). */
fun accentOf(choice: AccentChoice): Accent = when (choice) {
    AccentChoice.Mono -> Accent(Color(0xFF111111), Color(0xFFEDEDED), Color(0xFFE7E7E7), Color(0xFF262626))
    AccentChoice.Slate -> Accent(Color(0xFF3D5A73), Color(0xFF9FB3C6), Color(0xFFECEEF1), Color(0xFF191D20))
    AccentChoice.Sage -> Accent(Color(0xFF4C6A55), Color(0xFFA5BFAB), Color(0xFFEDF0EE), Color(0xFF1A1F1B))
    AccentChoice.Dusk -> Accent(Color(0xFF5A5675), Color(0xFFB4B0CC), Color(0xFFEEEEF1), Color(0xFF1D1C21))
    AccentChoice.Tide -> Accent(Color(0xFF2E6A6C), Color(0xFF8EC3C2), Color(0xFFEAF0F0), Color(0xFF171F1F))
}
