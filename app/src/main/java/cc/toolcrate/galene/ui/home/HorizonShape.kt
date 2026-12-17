package cc.toolcrate.galene.ui.home

import cc.toolcrate.galene.sound.Category
import cc.toolcrate.galene.sound.Mix
import cc.toolcrate.galene.sound.Sound
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/*
 * The sea line's shape (docs/family-look.md, "Each app's own"; toolcrate-family's
 * design/identities.md, "Galene: the sea line"): one horizon, drawn from the sound. Pure Kotlin, so
 * it's unit-tested; HomeScreen draws it.
 *
 * A noise colour is a sum of a few long waves whose sizes lean the way the colour does: brown is
 * one slow swell, white is a busier sea, violet the choppiest. Each nature sound has a shape of its
 * own. Every line stays smooth (no more than eight waves across the screen, no sharp points): the
 * owner found the finer lines jagged. Nothing here makes sound.
 */

/** How far the line rises or falls at [x] (0..1 across the screen) at [t] seconds, in -1..1. */
fun horizonAt(sound: Sound, x: Float, t: Float): Float = when {
    sound.category == Category.Noise -> colourLine(sound.slopeDbPerOctave ?: 0, x, t)
    else -> natureLine(sound, x, t)
}

/** [n] heights across the screen, each in -1..1. */
fun horizon(sound: Sound, t: Float, n: Int = 240): FloatArray =
    FloatArray(n) { horizonAt(sound, it / (n - 1f), t) }

private const val PARTS = 8

/**
 * Fixed, unrelated starting phases, so the line looks random but is the same every time. Not a
 * straight run (k times a constant): that lines the waves up into a sawtooth with a cliff in it.
 */
private val phase = FloatArray(PARTS) { k -> ((k * k * 0.6180339f + k * 0.4142135f) % 1f) * 2f * PI.toFloat() }

private fun colourLine(slope: Int, x: Float, t: Float): Float {
    // Amplitude of the k-th wave: k^(slope/6 - 1), so brown is nearly one long swell and violet
    // gives its shorter waves as much as its long ones.
    val lean = slope / 6.0 - 1.0
    var sum = 0f
    var norm = 0f
    for (k in 1..PARTS) {
        val a = k.toDouble().pow(lean).toFloat()
        // Small waves move faster than big ones: brown rolls, white and violet shiver.
        val speed = 0.1f + 0.04f * k
        sum += a * sin(2f * PI.toFloat() * (k * 0.9f * x) + phase[k - 1] + speed * t)
        norm += a
    }
    // A soft limit, not a clip: a clipped crest is a sharp corner.
    return tanh(sum / norm * 1.8f)
}

private fun wave(x: Float, cycles: Float, t: Float, speed: Float, offset: Float = 0f) =
    sin(2f * PI.toFloat() * (cycles * x) - speed * t + offset)

private fun natureLine(sound: Sound, x: Float, t: Float): Float = when (sound) {
    // Long swells that build and break.
    Sound.Sea -> 0.7f * wave(x, 1.6f, t, 0.5f) + 0.25f * wave(x, 3.3f, t, 0.8f, 1f)
    // A level line with soft dips where drops land (apart, or they run together into a flat line).
    Sound.Rain -> -0.45f * spikes(x, t, 9, 1.6f, width = 0.0016f)
    // Slow rises and falls, gusting.
    Sound.Wind -> 0.6f * wave(x, 0.8f, t, 0.3f) * (0.6f + 0.4f * wave(x, 0.3f, t, 0.15f))
    // Small ripples running along.
    Sound.Brook -> 0.3f * wave(x, 5f, t, 2.2f) + 0.15f * wave(x, 7.3f, t, 3f, 2f)
    // Level, with a few short calls rising from it.
    Sound.Birds -> 0.6f * spikes(x, t, 5, 0.9f, width = 0.0022f)
    // A steady, even pulse.
    Sound.Crickets -> 0.2f * sin(2f * PI.toFloat() * 8f * x - 6f * t).let { it * it * it }
    // Rounded tongues rising and falling, upward only.
    Sound.Fire -> 0.75f * wave(x, 2.5f, t, 1.4f).let { it * it } * (0.5f + 0.5f * wave(x, 2.1f, t, 0.9f, 1f)).coerceAtLeast(0f)
    // Little rounded bumps rising.
    Sound.Bubbles -> 0.34f * bubbles(x, t)
    // A busy churn over a slow surge.
    Sound.Waterfall -> 0.4f * wave(x, 0.7f, t, 0.4f) + 0.15f * wave(x, 6f, t, 4f) + 0.1f * wave(x, 8f, t, 5.5f, 1.3f)
    // Nearly level, with one long, slow roll passing.
    Sound.Thunder -> 0.08f * wave(x, 3f, t, 1.2f) + 0.75f * exp(-((x - ((0.05f * t) % 1.4f - 0.2f)).let { it * it }) / 0.03f).toFloat()
    // Level, with a few small rings fading along it.
    Sound.Chimes -> 0.6f * spikes(x, t, 4, 0.5f, width = 0.004f) * sin(2f * PI.toFloat() * 8f * x)
    // Clusters of small ripples in a gust, then paired pulses on the rails.
    Sound.Leaves -> 0.2f * wave(x, 2f, t, 0.7f) + 0.16f * wave(x, 6f, t, 2.4f) * wave(x, 2f, t, 1f)
    Sound.Train -> 0.16f * wave(x, 4f, t, 1.5f) + 0.10f * wave(x, 8f, t, 3f)
    // A low, even ripple that never changes.
    Sound.Fan -> 0.12f * wave(x, 6f, t, 3f)
    else -> 0f
}

/** Narrow bumps at [count] places that drift along: drops or calls. */
private fun spikes(x: Float, t: Float, count: Int, speed: Float, width: Float): Float {
    var y = 0f
    for (i in 0 until count) {
        val at = ((phase[i % PARTS] / (2f * PI.toFloat())) + i.toFloat() / count + speed * t * 0.01f * (1 + i % 3)) % 1f
        val d = x - at
        y += exp(-(d * d) / width).toFloat() * if (i % 2 == 0) 1f else 0.6f
    }
    return tanh(y)
}

private fun bubbles(x: Float, t: Float): Float {
    var y = 0f
    for (i in 0 until 12) {
        val at = ((i + 0.5f) / 12f + 0.02f * sin(t * 0.7f + i)) % 1f
        val d = (x - at) * 24f
        // A rounded bump that meets the level line without a corner; where two meet they add.
        if (abs(d) < 1f) y += (0.5f + 0.5f * kotlin.math.cos(PI.toFloat() * d)) * (0.5f + 0.5f * ((i * 7) % 5) / 4f)
    }
    return y
}

/**
 * The line for a whole mix: each sound's shape, weighted by how loud it is in the mix. A mix of
 * brown and rain rolls, pocked with drops; nothing playing above zero is a level line.
 */
fun horizon(mix: Mix, t: Float, n: Int = 240): FloatArray {
    val gains = mix.gains().filterValues { it > 0f }
    val total = gains.values.sum()
    val out = FloatArray(n)
    if (total == 0f) return out
    for ((sound, g) in gains) {
        val p = horizon(sound, t, n)
        for (i in 0 until n) out[i] += p[i] * g / total
    }
    return out
}
