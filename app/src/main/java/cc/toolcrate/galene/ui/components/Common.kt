package cc.toolcrate.galene.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import cc.toolcrate.galene.ui.theme.LocalOff
import cc.toolcrate.galene.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A section's name: `titleSmall` in ink, a heading to screen readers, no rule above it (docs/family-look.md). */
@Composable
fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(top = 32.dp, bottom = 12.dp).semantics { heading() },
    )
}

/**
 * Progress as a row of tally ticks (docs/family-look.md, "Tally ticks"): [count] segments 3 dp apart,
 * 10 dp tall, 1 dp corners; the first [fraction] of them in the accent, the rest `off`. New ticks fill
 * once, left to right, unless the phone asks for no animation.
 */
@Composable
fun TickBar(fraction: Float, modifier: Modifier = Modifier, count: Int = 25) {
    val target = (fraction.coerceIn(0f, 1f) * count).roundToInt()
    val reduced = LocalReducedMotion.current
    val filled by animateFloatAsState(
        target.toFloat(),
        animationSpec = if (reduced) snap() else tween(150 * 2, easing = FastOutSlowInEasing),
        label = "ticks",
    )
    val on = MaterialTheme.colorScheme.primary
    val off = LocalOff.current
    Canvas(modifier.fillMaxWidth().height(10.dp)) {
        val gap = 3.dp.toPx()
        val w = (size.width - gap * (count - 1)) / count
        val r = CornerRadius(1.dp.toPx())
        for (i in 0 until count) {
            drawRoundRect(
                color = if (i < filled.roundToInt()) on else off,
                topLeft = Offset(i * (w + gap), 0f),
                size = Size(w, size.height),
                cornerRadius = r,
            )
        }
    }
}

/** A passage (a calm line to read) with a 2 dp accent line down its left side, 14 dp from the text. */
@Composable
fun PassageLine(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Row(modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(14.dp))
        content()
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) =
    HorizontalDivider(modifier.fillMaxWidth(), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

@Composable
fun Gap(height: Dp) = Spacer(Modifier.height(height))
