package cc.toolcrate.galene.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.toolcrate.galene.sound.Sound
import kotlin.math.PI
import kotlin.math.sin

/**
 * A sound's icon on a small tile: line drawings, 1.5 dp, round ends, in ink. The colours are one
 * wave each, slow and wide for brown, finer step by step to violet (what the sea line does, in
 * small); the nature sounds are pictures. Decoration only: the sound's name is always beside it.
 */
@Composable
fun SoundTile(sound: Sound, modifier: Modifier = Modifier, selected: Boolean = false, size: Dp = 40.dp) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier
            .size(size)
            .background(if (selected) cs.primary else cs.surface, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        SoundIcon(sound, if (selected) cs.onPrimary else cs.onSurface, Modifier.size(size * 0.6f))
    }
}

@Composable
fun SoundIcon(sound: Sound, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val w = size.width
        val h = size.height
        fun path(build: Path.() -> Unit) = drawPath(Path().apply(build), color, style = stroke)

        when (sound) {
            // The colours: cycles across the icon, and how tall: brown rolls, violet shivers.
            Sound.Brown -> colourWave(color, stroke, cycles = 1f, amp = 0.30f)
            Sound.Pink -> colourWave(color, stroke, cycles = 2f, amp = 0.26f)
            Sound.White -> colourWave(color, stroke, cycles = 3f, amp = 0.22f)
            Sound.Blue -> colourWave(color, stroke, cycles = 4.5f, amp = 0.18f)
            Sound.Violet -> colourWave(color, stroke, cycles = 7f, amp = 0.14f)

            Sound.Sea -> {
                // A wave curling over, and a calmer one under it.
                path {
                    moveTo(0.04f * w, 0.56f * h)
                    cubicTo(0.2f * w, 0.56f * h, 0.26f * w, 0.18f * h, 0.52f * w, 0.18f * h)
                    cubicTo(0.72f * w, 0.18f * h, 0.78f * w, 0.36f * h, 0.66f * w, 0.42f * h)
                    cubicTo(0.58f * w, 0.46f * h, 0.52f * w, 0.36f * h, 0.58f * w, 0.32f * h)
                }
                path {
                    moveTo(0.04f * w, 0.8f * h)
                    cubicTo(0.24f * w, 0.7f * h, 0.36f * w, 0.9f * h, 0.52f * w, 0.8f * h)
                    cubicTo(0.68f * w, 0.7f * h, 0.8f * w, 0.9f * h, 0.96f * w, 0.8f * h)
                }
            }
            Sound.Rain -> {
                // A cloud, with drops slanting from it.
                path {
                    moveTo(0.22f * w, 0.5f * h)
                    cubicTo(0.06f * w, 0.5f * h, 0.06f * w, 0.26f * h, 0.24f * w, 0.26f * h)
                    cubicTo(0.28f * w, 0.08f * h, 0.56f * w, 0.06f * h, 0.62f * w, 0.22f * h)
                    cubicTo(0.84f * w, 0.18f * h, 0.94f * w, 0.5f * h, 0.74f * w, 0.5f * h)
                    close()
                }
                for (x in listOf(0.3f, 0.5f, 0.7f)) line(color, x * w, 0.64f * h, (x - 0.06f) * w, 0.9f * h)
            }
            Sound.Wind -> {
                path {
                    moveTo(0.06f * w, 0.34f * h); lineTo(0.6f * w, 0.34f * h)
                    cubicTo(0.8f * w, 0.34f * h, 0.8f * w, 0.1f * h, 0.62f * w, 0.12f * h)
                }
                path {
                    moveTo(0.06f * w, 0.54f * h); lineTo(0.78f * w, 0.54f * h)
                    cubicTo(0.98f * w, 0.54f * h, 0.98f * w, 0.82f * h, 0.8f * w, 0.8f * h)
                }
                line(color, 0.06f * w, 0.74f * h, 0.46f * w, 0.74f * h)
            }
            Sound.Brook -> {
                // Water running between two stones.
                drawOval(color, Offset(0.08f * w, 0.62f * h), androidx.compose.ui.geometry.Size(0.3f * w, 0.2f * h), style = stroke)
                drawOval(color, Offset(0.62f * w, 0.66f * h), androidx.compose.ui.geometry.Size(0.26f * w, 0.16f * h), style = stroke)
                for (y in listOf(0.22f, 0.42f)) path {
                    moveTo(0.06f * w, y * h)
                    cubicTo(0.24f * w, (y - 0.1f) * h, 0.34f * w, (y + 0.1f) * h, 0.5f * w, y * h)
                    cubicTo(0.66f * w, (y - 0.1f) * h, 0.76f * w, (y + 0.1f) * h, 0.94f * w, y * h)
                }
            }
            Sound.Birds -> {
                fun bird(cx: Float, cy: Float, s: Float) = path {
                    moveTo((cx - s) * w, cy * h)
                    quadraticTo((cx - s * 0.5f) * w, (cy - s * 0.8f) * h, cx * w, cy * h)
                    quadraticTo((cx + s * 0.5f) * w, (cy - s * 0.8f) * h, (cx + s) * w, cy * h)
                }
                bird(0.36f, 0.66f, 0.28f)
                bird(0.74f, 0.34f, 0.18f)
            }
            Sound.Crickets -> {
                // Grass under a crescent moon.
                path {
                    moveTo(0.2f * w, 0.94f * h); quadraticTo(0.22f * w, 0.66f * h, 0.1f * w, 0.48f * h)
                    moveTo(0.38f * w, 0.94f * h); quadraticTo(0.4f * w, 0.6f * h, 0.5f * w, 0.4f * h)
                    moveTo(0.56f * w, 0.94f * h); quadraticTo(0.58f * w, 0.72f * h, 0.7f * w, 0.6f * h)
                }
                path {
                    moveTo(0.8f * w, 0.06f * h)
                    cubicTo(0.6f * w, 0.1f * h, 0.6f * w, 0.38f * h, 0.84f * w, 0.4f * h)
                    cubicTo(0.72f * w, 0.32f * h, 0.72f * w, 0.14f * h, 0.8f * w, 0.06f * h)
                    close()
                }
            }
            Sound.Fire -> {
                path {
                    moveTo(0.54f * w, 0.04f * h)
                    cubicTo(0.58f * w, 0.28f * h, 0.84f * w, 0.38f * h, 0.82f * w, 0.64f * h)
                    cubicTo(0.8f * w, 0.86f * h, 0.64f * w, 0.94f * h, 0.5f * w, 0.94f * h)
                    cubicTo(0.34f * w, 0.94f * h, 0.18f * w, 0.84f * h, 0.18f * w, 0.64f * h)
                    cubicTo(0.18f * w, 0.5f * h, 0.28f * w, 0.42f * h, 0.32f * w, 0.3f * h)
                    cubicTo(0.37f * w, 0.42f * h, 0.42f * w, 0.46f * h, 0.46f * w, 0.48f * h)
                    cubicTo(0.43f * w, 0.3f * h, 0.47f * w, 0.16f * h, 0.54f * w, 0.04f * h)
                    close()
                }
                path {
                    moveTo(0.5f * w, 0.92f * h)
                    cubicTo(0.37f * w, 0.9f * h, 0.37f * w, 0.72f * h, 0.52f * w, 0.6f * h)
                    cubicTo(0.63f * w, 0.72f * h, 0.63f * w, 0.9f * h, 0.5f * w, 0.92f * h)
                }
            }
            Sound.Waterfall -> {
                // Water over a ledge, falling, and the pool at the foot.
                path {
                    moveTo(0.06f * w, 0.14f * h); lineTo(0.4f * w, 0.14f * h)
                    cubicTo(0.5f * w, 0.14f * h, 0.52f * w, 0.24f * h, 0.52f * w, 0.34f * h)
                }
                for (x in listOf(0.46f, 0.58f, 0.7f)) line(color, x * w, 0.4f * h, x * w, 0.7f * h)
                path {
                    moveTo(0.2f * w, 0.84f * h)
                    cubicTo(0.36f * w, 0.76f * h, 0.46f * w, 0.92f * h, 0.6f * w, 0.84f * h)
                    cubicTo(0.74f * w, 0.76f * h, 0.84f * w, 0.92f * h, 0.96f * w, 0.84f * h)
                }
            }
            Sound.Thunder -> {
                // A cloud with a bolt under it.
                path {
                    moveTo(0.22f * w, 0.46f * h)
                    cubicTo(0.06f * w, 0.46f * h, 0.06f * w, 0.22f * h, 0.24f * w, 0.22f * h)
                    cubicTo(0.28f * w, 0.04f * h, 0.56f * w, 0.02f * h, 0.62f * w, 0.18f * h)
                    cubicTo(0.84f * w, 0.14f * h, 0.94f * w, 0.46f * h, 0.74f * w, 0.46f * h)
                    close()
                }
                path {
                    moveTo(0.52f * w, 0.54f * h); lineTo(0.4f * w, 0.74f * h); lineTo(0.54f * w, 0.74f * h); lineTo(0.44f * w, 0.96f * h)
                }
            }
            Sound.Chimes -> {
                // A bar, with tubes of different lengths hanging from it.
                line(color, 0.14f * w, 0.1f * h, 0.86f * w, 0.1f * h)
                for ((x, len) in listOf(0.24f to 0.5f, 0.42f to 0.72f, 0.6f to 0.6f, 0.78f to 0.42f)) {
                    line(color, x * w, 0.1f * h, x * w, 0.2f * h)
                    drawRoundRect(
                        color, Offset((x - 0.04f) * w, 0.22f * h), androidx.compose.ui.geometry.Size(0.08f * w, len * h),
                        androidx.compose.ui.geometry.CornerRadius(0.04f * w), style = stroke,
                    )
                }
            }
            Sound.Leaves -> path {
                moveTo(w * .2f, h * .8f)
                cubicTo(0f, h * .31f, w * .46f, h * .22f, w * .88f, h * .08f)
                cubicTo(w * .9f, h * .66f, w * .65f, h * .92f, w * .2f, h * .8f)
                moveTo(w * .08f, h * .94f)
                lineTo(w * .6f, h * .42f)
            }
            Sound.Train -> path {
                moveTo(w * .2f, h * .72f)
                lineTo(w * .2f, h * .25f)
                quadraticTo(w * .2f, h * .02f, w * .5f, h * .02f)
                quadraticTo(w * .8f, h * .02f, w * .8f, h * .25f)
                lineTo(w * .8f, h * .72f)
                close()
                moveTo(w * .2f, h * .43f)
                lineTo(w * .8f, h * .43f)
                moveTo(w * .33f, h * .72f)
                lineTo(w * .13f, h * .95f)
                moveTo(w * .67f, h * .72f)
                lineTo(w * .87f, h * .95f)
            }
            Sound.Fan -> {
                // Three blades round a hub, in a ring.
                drawCircle(color, 0.44f * w, Offset(0.5f * w, 0.5f * h), style = stroke)
                drawCircle(color, 0.06f * w, Offset(0.5f * w, 0.5f * h), style = stroke)
                for (k in 0 until 3) {
                    val a = (k * 120f - 90f) * (Math.PI.toFloat() / 180f)
                    val b = a + 0.9f
                    path {
                        moveTo(0.5f * w + 0.08f * w * kotlin.math.cos(a), 0.5f * h + 0.08f * h * kotlin.math.sin(a))
                        quadraticTo(
                            0.5f * w + 0.36f * w * kotlin.math.cos(a), 0.5f * h + 0.36f * h * kotlin.math.sin(a),
                            0.5f * w + 0.3f * w * kotlin.math.cos(b), 0.5f * h + 0.3f * h * kotlin.math.sin(b),
                        )
                    }
                }
            }
            Sound.Bubbles -> for ((x, y, r) in listOf(Triple(0.34f, 0.7f, 0.18f), Triple(0.66f, 0.46f, 0.13f), Triple(0.42f, 0.24f, 0.09f), Triple(0.74f, 0.14f, 0.05f))) {
                drawCircle(color, r * w, Offset(x * w, y * h), style = stroke)
            }
        }
    }
}

private fun DrawScope.line(color: Color, x0: Float, y0: Float, x1: Float, y1: Float) =
    drawLine(color, Offset(x0, y0), Offset(x1, y1), 1.5.dp.toPx(), StrokeCap.Round)

/** A sine across the icon: [cycles] waves, [amp] of the height up and down. */
private fun DrawScope.colourWave(color: Color, stroke: Stroke, cycles: Float, amp: Float) {
    val w = size.width
    val h = size.height
    val p = Path()
    val n = 64
    for (i in 0..n) {
        val x = i / n.toFloat()
        val y = 0.5f - amp * sin(2f * PI.toFloat() * cycles * x)
        if (i == 0) p.moveTo(x * w, y * h) else p.lineTo(x * w, y * h)
    }
    drawPath(p, color, style = stroke)
}
