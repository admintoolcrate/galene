package cc.toolcrate.galene.ui.theme

import androidx.compose.ui.graphics.Color
import cc.toolcrate.galene.data.AccentChoice
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Text reads at 4.5:1; the edge of a button, field, chip or choice shows at 3:1 (WCAG 1.4.3, 1.4.11). */
class ContrastTest {
    private fun luminance(c: Color): Double {
        fun ch(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val hi = max(luminance(a), luminance(b)); val lo = min(luminance(a), luminance(b))
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun textAndOutlinesHaveEnoughContrast() {
        for (dark in listOf(false, true)) {
            val s = galeneColors(dark, AccentChoice.Mono)
            for (bg in listOf(s.background, s.surfaceContainerLow)) {
                assertTrue("ink, dark=$dark", contrast(s.onBackground, bg) >= 4.5)
                assertTrue("muted, dark=$dark", contrast(s.onSurfaceVariant, bg) >= 4.5)
                assertTrue("outline, dark=$dark", contrast(s.outline, bg) >= 3.0)
            }
        }
    }
}
