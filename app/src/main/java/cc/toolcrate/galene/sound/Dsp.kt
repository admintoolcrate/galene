package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.tan
import kotlin.random.Random

/* Small, allocation-free building blocks for the nature sounds. Pure Kotlin. */

/** A one-pole low-pass filter: gentle, never rings. */
class OnePole(private val sampleRate: Int, cutoffHz: Float) {
    private var a = 0f
    private var z = 0f
    private var hz = -1f

    init { set(cutoffHz) }

    fun set(cutoffHz: Float) {
        if (cutoffHz == hz) return
        hz = cutoffHz
        a = (1.0 - exp(-2.0 * PI * cutoffHz / sampleRate)).toFloat()
    }

    fun process(x: Float): Float {
        z += a * (x - z)
        return z
    }
}

/**
 * A state-variable filter (the trapezoidal form): low-pass, band-pass and high-pass at once,
 * stable while its frequency moves. Read [low], [band] or [high] after [process].
 */
class Svf(private val sampleRate: Int, hz: Float, q: Float) {
    private var a1 = 0f; private var a2 = 0f; private var a3 = 0f; private var k = 0f
    private var ic1 = 0f; private var ic2 = 0f
    var low = 0f; private set
    var band = 0f; private set
    var high = 0f; private set

    init { set(hz, q) }

    fun set(hz: Float, q: Float) {
        val f = hz.coerceIn(10f, sampleRate * 0.45f)
        val g = tan(PI * f / sampleRate).toFloat()
        k = 1f / q
        a1 = 1f / (1f + g * (g + k))
        a2 = g * a1
        a3 = g * a2
    }

    fun process(x: Float): Float {
        val v3 = x - ic2
        val v1 = a1 * ic1 + a2 * v3
        val v2 = ic2 + a2 * ic1 + a3 * v3
        ic1 = 2 * v1 - ic1
        ic2 = 2 * v2 - ic2
        low = v2; band = v1; high = x - k * v1 - v2
        return v2
    }
}

/**
 * A value that wanders between [min] and [max]: every so often (about [changesPerSecond]) it
 * picks a new random target, and glides towards it at about [glideHz]. Used for gusts,
 * flicker, the jumping ripples of a stream.
 */
class Drift(
    private val sampleRate: Int,
    private val random: Random,
    private val min: Float,
    private val max: Float,
    private val changesPerSecond: Float,
    glideHz: Float,
) {
    private val a = (1.0 - exp(-2.0 * PI * glideHz / sampleRate)).toFloat()
    private var target = pick()
    var value = target; private set
    private var countdown = 0

    private fun pick() = min + (max - min) * random.nextFloat()

    fun next(): Float {
        if (--countdown <= 0) {
            target = pick()
            countdown = (sampleRate / changesPerSecond * (0.5f + random.nextFloat())).toInt().coerceAtLeast(1)
        }
        value += a * (target - value)
        return value
    }
}

/** Paul Kellet's pink filter, unscaled (RMS about 1.75 for white input in -1..1). */
class Pink {
    private var b0 = 0f; private var b1 = 0f; private var b2 = 0f; private var b3 = 0f
    private var b4 = 0f; private var b5 = 0f; private var b6 = 0f

    fun process(white: Float): Float {
        b0 = 0.99886f * b0 + white * 0.0555179f
        b1 = 0.99332f * b1 + white * 0.0750759f
        b2 = 0.96900f * b2 + white * 0.1538520f
        b3 = 0.86650f * b3 + white * 0.3104856f
        b4 = 0.55000f * b4 + white * 0.5329522f
        b5 = -0.7616f * b5 - white * 0.0168980f
        val out = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362f
        b6 = white * 0.115926f
        return out
    }
}

/** Brown noise by leaky integration, unscaled (RMS about 0.057 for white input). */
class Brownian {
    private var z = 0f
    fun process(white: Float): Float {
        z = (z + 0.02f * white) / 1.02f
        return z
    }
}

internal fun Random.white(): Float = nextFloat() * 2f - 1f

/** True with probability [perSecond]/[sampleRate]: a Poisson process, one sample at a time. */
internal fun Random.happens(perSecond: Float, sampleRate: Int): Boolean = nextFloat() < perSecond / sampleRate

/**
 * Bubbles: the sound of water. Each bubble is a short ping whose pitch rises a little as it
 * dies away, the model of a real air bubble in water (after K. van den Doel, "Physically-based
 * models for liquid sounds", 2005): a bubble of radius r rings at about 3/r Hz, damped at
 * δ = 0.043 f + 0.0014 f^1.5 per second, its pitch rising as f(t) = f0 (1 + 0.1 δ t).
 * Many of them together make a stream, rain on a puddle, or the fizz of a breaking wave.
 *
 * Pings run on rotating phasors, retuned every [NatureSources.CONTROL_EVERY] samples: no sin()
 * per sample, no allocation.
 */
class Bubbles(private val sampleRate: Int, max: Int) {
    private val x = FloatArray(max); private val y = FloatArray(max)
    private val cr = FloatArray(max); private val sr = FloatArray(max)
    private val amp = FloatArray(max); private val decay = FloatArray(max)
    private val freq = FloatArray(max); private val rise = FloatArray(max)
    private var n = 0

    /** Start a bubble ringing at [hz] with peak level [level]. Replaces the quietest. */
    fun spawn(hz: Float, level: Float) {
        var i = 0
        for (k in 1 until amp.size) if (amp[k] < amp[i]) i = k
        val damping = 0.043f * hz + 0.0014f * hz * kotlin.math.sqrt(hz)
        freq[i] = hz
        rise[i] = hz * 0.1f * damping / sampleRate // Hz added per sample
        decay[i] = exp(-damping / sampleRate)
        amp[i] = level
        x[i] = 1f; y[i] = 0f
        tune(i)
    }

    private fun tune(i: Int) {
        val w = 2.0 * PI * freq[i] / sampleRate
        cr[i] = kotlin.math.cos(w).toFloat(); sr[i] = kotlin.math.sin(w).toFloat()
    }

    fun next(): Float {
        val retune = n++ % NatureSources.CONTROL_EVERY == 0
        var out = 0f
        for (i in amp.indices) {
            val a = amp[i]
            if (a < 1e-5f) continue
            val nx = x[i] * cr[i] - y[i] * sr[i]
            val ny = x[i] * sr[i] + y[i] * cr[i]
            x[i] = nx; y[i] = ny
            out += ny * a
            amp[i] = a * decay[i]
            if (retune) {
                freq[i] += rise[i] * NatureSources.CONTROL_EVERY
                tune(i)
            }
        }
        return out
    }
}

/** A short burst of noise that dies away in a few milliseconds: a tick, a drop, a crackle. */
class Ticks(private val random: Random, max: Int) {
    private val amp = FloatArray(max)
    private val decay = FloatArray(max)

    fun spawn(level: Float, decayPerSample: Float) {
        var i = 0
        for (k in 1 until amp.size) if (amp[k] < amp[i]) i = k
        amp[i] = level; decay[i] = decayPerSample
    }

    fun next(): Float {
        var out = 0f
        for (i in amp.indices) {
            val a = amp[i]
            if (a < 1e-5f) continue
            out += random.white() * a
            amp[i] = a * decay[i]
        }
        return out
    }
}

/** Per-sample decay factor for a time constant of [seconds]. */
internal fun decayFor(seconds: Float, sampleRate: Int): Float = exp(-1f / (sampleRate * seconds))

/** A random pitch between [lo] and [hi], spread evenly on a musical (log) scale. */
internal fun Random.logBetween(lo: Float, hi: Float): Float =
    lo * kotlin.math.exp(nextFloat() * kotlin.math.ln(hi / lo))

/** Smooth the last quarter of an event to zero, with no abrupt reset at its end. */
internal fun eventTail(progress: Float): Float {
    val x = ((1f - progress) * 4f).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/** Gentle bass shelf: subtract a fraction of a one-pole low-pass, retaining some low end. */
internal class BassRelief(rate: Int, cutoffHz: Float, private val cut: Float) {
    private val low = OnePole(rate, cutoffHz)
    fun process(x: Float): Float = x - cut * low.process(x)
}
