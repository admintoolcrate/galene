package cc.toolcrate.galene.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A section heading: small, quiet, a heading to screen readers. */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() },
    )
}

@Composable
fun Hairline(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier.fillMaxWidth(), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

@Composable
fun Gap(height: Dp) = Spacer(Modifier.height(height))

/**
 * How a colour's power changes with pitch, as a line: flat for white, falling for pink and
 * brown, rising for blue and violet. A shape cue, so colours are never told apart by name alone.
 */
@Composable
fun SlopeGlyph(slopeDbPerOctave: Int, color: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = 2.dp.toPx()
        // ±6 dB/octave spans most of the box; ±3 half of it.
        val rise = (slopeDbPerOctave / 6f) * (h * 0.36f)
        val mid = h / 2
        drawLine(color, Offset(w * 0.1f, mid + rise), Offset(w * 0.9f, mid - rise), stroke, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.35f), Offset(w * 0.1f, h * 0.9f), Offset(w * 0.9f, h * 0.9f), 1.dp.toPx())
    }
}
