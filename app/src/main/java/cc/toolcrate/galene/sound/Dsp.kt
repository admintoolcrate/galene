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
