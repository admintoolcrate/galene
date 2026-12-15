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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import cc.toolcrate.galene.sound.Sound
import androidx.compose.ui.graphics.StrokeCap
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

/**
 * How a sound's power changes with pitch, as a line: flat for white, falling for pink and
 * brown, rising for blue and violet. A shape cue, so sounds are never told apart by name alone.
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

/** The small mark beside each sound: a slope for noise colours, a line drawing for nature. */
@Composable
fun SoundGlyph(sound: Sound, color: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    sound.slopeDbPerOctave?.let { SlopeGlyph(it, color, modifier, size); return }
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun wave(y: Float, amp: Float, x0: Float = 0.1f, x1: Float = 0.9f, humps: Int = 2) = Path().apply {
            val step = (x1 - x0) * w / (humps * 2)
            moveTo(x0 * w, y)
            for (i in 0 until humps * 2) {
                val sx = x0 * w + i * step
                quadraticTo(sx + step / 2, y + if (i % 2 == 0) -amp else amp, sx + step, y)
            }
        }
        when (sound) {
            Sound.Sea -> {
                drawPath(wave(h * 0.42f, h * 0.16f), color, style = stroke)
                drawPath(wave(h * 0.72f, h * 0.12f, 0.25f, 0.75f, 1), color, style = stroke)
            }
            Sound.Rain -> for ((x, y) in listOf(0.25f to 0.2f, 0.55f to 0.1f, 0.4f to 0.55f, 0.72f to 0.48f, 0.2f to 0.7f)) {
                drawLine(color, Offset(x * w + w * 0.08f, y * h), Offset(x * w, y * h + h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
            }
            Sound.Wind -> {
                drawPath(Path().apply {
                    moveTo(w * 0.1f, h * 0.38f); lineTo(w * 0.62f, h * 0.38f)
                    cubicTo(w * 0.85f, h * 0.38f, w * 0.85f, h * 0.12f, w * 0.68f, h * 0.14f)
                }, color, style = stroke)
                drawPath(Path().apply {
                    moveTo(w * 0.1f, h * 0.62f); lineTo(w * 0.72f, h * 0.62f)
                    cubicTo(w * 0.95f, h * 0.62f, w * 0.95f, h * 0.88f, w * 0.76f, h * 0.86f)
                }, color, style = stroke)
            }
            Sound.Bubbles -> for ((x, y, r) in listOf(Triple(0.32f, 0.7f, 0.13f), Triple(0.62f, 0.5f, 0.1f), Triple(0.42f, 0.28f, 0.07f), Triple(0.7f, 0.18f, 0.05f))) {
                drawCircle(color, r * w, Offset(x * w, y * h), style = stroke)
            }
            Sound.Birds -> {
                // Two birds in flight, the far one smaller.
                fun bird(cx: Float, cy: Float, s: Float) = Path().apply {
                    moveTo(cx - s * w, cy * h)
                    quadraticTo(cx - s * w * 0.5f, cy * h - s * h * 0.7f, cx, cy * h)
                    quadraticTo(cx + s * w * 0.5f, cy * h - s * h * 0.7f, cx + s * w, cy * h)
                }
                drawPath(bird(w * 0.38f, 0.6f, 0.26f), color, style = stroke)
                drawPath(bird(w * 0.74f, 0.32f, 0.15f), color, style = stroke)
            }
            Sound.Crickets -> {
                // Grass at night: three blades under a crescent moon.
                drawPath(Path().apply {
                    moveTo(w * 0.22f, h * 0.9f); quadraticTo(w * 0.24f, h * 0.6f, w * 0.14f, h * 0.42f)
                    moveTo(w * 0.4f, h * 0.9f); quadraticTo(w * 0.42f, h * 0.55f, w * 0.5f, h * 0.36f)
                    moveTo(w * 0.58f, h * 0.9f); quadraticTo(w * 0.6f, h * 0.68f, w * 0.7f, h * 0.56f)
                }, color, style = stroke)
                drawPath(Path().apply {
                    moveTo(w * 0.8f, h * 0.08f)
                    cubicTo(w * 0.62f, h * 0.12f, w * 0.62f, h * 0.36f, w * 0.82f, h * 0.38f)
                    cubicTo(w * 0.72f, h * 0.32f, w * 0.72f, h * 0.14f, w * 0.8f, h * 0.08f)
                    close()
                }, color, style = stroke)
            }
            Sound.Brook -> {
                drawPath(wave(h * 0.3f, h * 0.08f, humps = 3), color, style = stroke)
                drawPath(wave(h * 0.52f, h * 0.08f, humps = 3), color, style = stroke)
                drawPath(wave(h * 0.74f, h * 0.08f, humps = 3), color, style = stroke)
            }
            Sound.Fire -> {
                // A flame leaning a little, with a smaller tongue inside it.
                drawPath(Path().apply {
                    moveTo(w * 0.55f, h * 0.08f)
                    cubicTo(w * 0.58f, h * 0.3f, w * 0.82f, h * 0.4f, w * 0.8f, h * 0.64f)
                    cubicTo(w * 0.78f, h * 0.86f, w * 0.62f, h * 0.92f, w * 0.5f, h * 0.92f)
                    cubicTo(w * 0.36f, h * 0.92f, w * 0.2f, h * 0.84f, w * 0.2f, h * 0.64f)
                    cubicTo(w * 0.2f, h * 0.5f, w * 0.3f, h * 0.42f, w * 0.34f, h * 0.32f)
                    cubicTo(w * 0.38f, h * 0.42f, w * 0.42f, h * 0.46f, w * 0.46f, h * 0.48f)
                    cubicTo(w * 0.44f, h * 0.32f, w * 0.48f, h * 0.18f, w * 0.55f, h * 0.08f)
                    close()
                }, color, style = stroke)
                drawPath(Path().apply {
                    moveTo(w * 0.5f, h * 0.9f)
                    cubicTo(w * 0.38f, h * 0.88f, w * 0.38f, h * 0.72f, w * 0.52f, h * 0.6f)
                    cubicTo(w * 0.62f, h * 0.72f, w * 0.62f, h * 0.88f, w * 0.5f, h * 0.9f)
                }, color, style = stroke)
            }
            else -> {}
        }
    }
}
