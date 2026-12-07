package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Nature sounds, made live from random numbers. Each is built from a few simple ideas:
 * slow swells for the sea, thousands of tiny drops for rain, moving resonances for wind and
 * water, sudden short bursts for a fire's crackle. None is a recording, so none ever loops.
 *
 * Every source is scaled to [NoiseSource.TARGET_RMS] by its gain (measured; see
 * NatureSourcesTest), so switching sound never jumps in loudness.
 */
object NatureSources {
    fun create(sound: Sound, sampleRate: Int, random: Random): Source = when (sound) {
        Sound.Sea -> SeaSource(sampleRate, random)
        Sound.Rain -> RainSource(sampleRate, random)
        Sound.Wind -> WindSource(sampleRate, random)
        Sound.Stream -> StreamSource(sampleRate, random)
        Sound.Fire -> FireSource(sampleRate, random)
        else -> error("$sound is not a nature sound")
    }

    /** Filters are retuned every so many samples rather than every one: cheaper, inaudible. */
    internal const val CONTROL_EVERY = 32
}

private fun Float.out(gain: Float) = (this * gain).coerceIn(-1f, 1f)

/** Index of the smallest value: the slot to reuse for a new drop or click. No allocation. */
private fun quietest(a: FloatArray): Int {
    var best = 0
    for (i in 1 until a.size) if (a[i] < a[best]) best = i
    return best
}

/**
 * Waves: each one builds slowly, breaks (louder and brighter, as the filter opens) and
 * washes out. Two waves overlap, each with its own random length and strength, over a low
 * steady rumble of the sea further out.
 */
private class SeaSource(private val rate: Int, private val random: Random) : Source {
    private inner class Wave(startAt: Float) {
        private var length = 0; private var peak = 0; private var t = 0
        private var strength = 0f
        private val filter = Svf(rate, 300f, 0.6f)
        var env = 0f; private set

        init { begin(); t = (length * startAt).toInt() }

        private fun begin() {
            length = (rate * (7f + 6f * random.nextFloat())).toInt()
            peak = (length * (0.35f + 0.15f * random.nextFloat())).toInt()
            strength = 0.55f + 0.45f * random.nextFloat()
            t = 0
        }

        fun next(): Float {
            if (t >= length) begin()
            env = if (t < peak) {
                val x = t.toFloat() / peak
                x * x * (3 - 2 * x) // smooth build
            } else {
                exp(-4f * (t - peak).toFloat() / (length - peak)) // wash out
            } * strength
            if (t % NatureSources.CONTROL_EVERY == 0) filter.set(220f + 2600f * env.pow(1.6f), 0.6f)
            t++
            return filter.process(random.white()) * env
        }
    }

    private val a = Wave(0f)
    private val b = Wave(0.5f)
    private val far = Brownian()
    private val farFilter = OnePole(rate, 400f)

    override fun next(): Float {
        val rumble = farFilter.process(far.process(random.white())) * 1.2f
        return ((a.next() + b.next()) * 3f + rumble).out(GAIN)
    }

    companion object { const val GAIN = 0.599f }
}

/**
 * Rain: a soft bed of pink noise for rain further off, and close drops on top: many small
 * ticks and the odd heavier drip, each a tiny burst that dies away in a few milliseconds.
 */
private class RainSource(private val rate: Int, private val random: Random) : Source {
    private val pink = Pink()
    private val bed = OnePole(rate, 5000f)
    private val heaviness = Drift(rate, random, 0.75f, 1f, 0.15f, 0.2f)

    // A pool of drops in flight: amplitude and per-sample decay.
    private val amp = FloatArray(MAX)
    private val decay = FloatArray(MAX)
    private val dropColour = Svf(rate, 3500f, 0.7f)

    // Heavier drips: a short, falling ping.
    private val dripAmp = FloatArray(4)
    private val dripPhase = FloatArray(4)
    private val dripStep = FloatArray(4)
    private val dripDecay = FloatArray(4)

    override fun next(): Float {
        val h = heaviness.next()
        if (random.happens(DROPS_PER_SECOND * h, rate)) spawnDrop()
        if (random.happens(DRIPS_PER_SECOND, rate)) spawnDrip()

        var drops = 0f
        for (i in 0 until MAX) {
            if (amp[i] > 1e-4f) {
                drops += random.white() * amp[i]
                amp[i] *= decay[i]
            }
        }
        dropColour.process(drops)
        var drips = 0f
        for (i in dripAmp.indices) {
            if (dripAmp[i] > 1e-4f) {
                drips += sin(dripPhase[i]) * dripAmp[i]
                dripPhase[i] += dripStep[i]
                dripStep[i] *= 0.99995f // the pitch falls a little, like a real drip
                dripAmp[i] *= dripDecay[i]
            }
        }
        val soft = bed.process(pink.process(random.white())) * 0.35f * h
        return (soft + dropColour.band * 1.6f + dropColour.high * 0.5f + drips * 0.25f).out(GAIN)
    }

    private fun spawnDrop() {
        val i = quietest(amp)
        val r = random.nextFloat()
        amp[i] = 0.15f + 0.85f * r * r * r // mostly small, a few loud
        decay[i] = exp(-1f / (rate * (0.0008f + 0.003f * random.nextFloat())))
    }

    private fun spawnDrip() {
        val i = quietest(dripAmp)
        dripAmp[i] = 0.3f + 0.5f * random.nextFloat()
        dripPhase[i] = 0f
        dripStep[i] = (2 * PI * (900f + 1400f * random.nextFloat()) / rate).toFloat()
        dripDecay[i] = exp(-1f / (rate * 0.012f))
    }

    companion object {
        const val MAX = 48
        const val DROPS_PER_SECOND = 420f
        const val DRIPS_PER_SECOND = 2.5f
        const val GAIN = 0.28f
    }
}

/**
 * Wind: pink noise through a resonance that wanders in pitch, with gusts that rise and fall
 * over a few seconds, and a faint higher whistle that comes in with the strongest gusts.
 */
private class WindSource(private val rate: Int, private val random: Random) : Source {
    private val pink = Pink()
    private val body = Svf(rate, 500f, 1.4f)
    private val whistle = Svf(rate, 1200f, 7f)
    private val pitch = Drift(rate, random, 280f, 850f, 0.35f, 0.25f)
    private val whistlePitch = Drift(rate, random, 900f, 1700f, 0.5f, 0.4f)
    private val gust = Drift(rate, random, 0.2f, 1f, 0.22f, 0.18f)
    private val rumble = OnePole(rate, 120f)
    private var n = 0
    private var g = 0.5f

    override fun next(): Float {
        val p = pitch.next(); val wp = whistlePitch.next()
        g = gust.next()
        if (n++ % NatureSources.CONTROL_EVERY == 0) {
            body.set(p * (0.8f + 0.4f * g), 1.2f + g)
            whistle.set(wp, 7f)
        }
        val x = pink.process(random.white())
        body.process(x); whistle.process(x)
        val low = rumble.process(x) * 0.6f
        return (body.band * g + whistle.band * g * g * g * 0.5f + low * g).out(GAIN)
    }

    companion object { const val GAIN = 0.204f }
}

/**
 * A stream: narrow resonances that jump about quickly, each swelling and fading like a
 * bubble or ripple, over a soft rush of water.
 */
private class StreamSource(private val rate: Int, private val random: Random) : Source {
    private val voices = 5
    private val filters = Array(voices) { Svf(rate, 800f, 9f) }
    private val pitches = Array(voices) { Drift(rate, random, 380f, 2300f, 14f, 35f) }
    private val levels = Array(voices) { Drift(rate, random, 0f, 1f, 11f, 22f) }
    private val pink = Pink()
    private val rush = OnePole(rate, 1400f)
    private val rushHigh = Svf(rate, 3000f, 0.7f)
    private var n = 0

    override fun next(): Float {
        val w = random.white()
        val control = n++ % NatureSources.CONTROL_EVERY == 0
        var ripples = 0f
        for (i in 0 until voices) {
            val p = pitches[i].next()
            val l = levels[i].next()
            if (control) filters[i].set(p, 9f)
            filters[i].process(w)
            ripples += filters[i].band * l * l
        }
        val r = rush.process(pink.process(w))
        rushHigh.process(w)
        return (ripples * 1.6f + r * 0.25f + rushHigh.band * 0.05f).out(GAIN)
    }

    companion object { const val GAIN = 0.133f }
}

/**
 * Fire: a low, flickering roar, a faint hiss, and crackles: little clusters of sharp clicks,
 * with now and then a softer, deeper pop.
 */
private class FireSource(private val rate: Int, private val random: Random) : Source {
    private val brown = Brownian()
    private val roar = OnePole(rate, 260f)
    private val flicker = Drift(rate, random, 0.55f, 1f, 1.2f, 2.5f)
    private val hiss = Svf(rate, 4500f, 0.7f)

    // Clicks in flight.
    private val amp = FloatArray(16)
    private val decay = FloatArray(16)
    private val clickTone = Svf(rate, 2500f, 0.8f)
    // A cluster: more clicks due shortly.
    private var pendingClicks = 0
    private var nextClickIn = 0

    // A pop: a short, low thump.
    private var popAmp = 0f
    private var popPhase = 0f
    private var popStep = 0f
    private val popDecay = exp(-1f / (rate * 0.009f))

    override fun next(): Float {
        if (random.happens(CRACKLES_PER_SECOND, rate)) {
            pendingClicks = 1 + random.nextInt(5)
            nextClickIn = 0
        }
        if (pendingClicks > 0 && --nextClickIn <= 0) {
            click()
            pendingClicks--
            nextClickIn = (rate * (0.004f + 0.025f * random.nextFloat())).toInt()
        }
        if (random.happens(POPS_PER_SECOND, rate)) {
            popAmp = 0.5f + 0.5f * random.nextFloat()
            popPhase = 0f
            popStep = (2 * PI * (110f + 120f * random.nextFloat()) / rate).toFloat()
        }

        var clicks = 0f
        for (i in amp.indices) {
            if (amp[i] > 1e-4f) {
                clicks += random.white() * amp[i]
                amp[i] *= decay[i]
            }
        }
        clickTone.process(clicks)
        var pop = 0f
        if (popAmp > 1e-4f) {
            pop = sin(popPhase) * popAmp
            popPhase += popStep
            popAmp *= popDecay
        }
        val w = random.white()
        val low = roar.process(brown.process(w)) * 4f * flicker.next()
        hiss.process(w)
        return (low + hiss.band * 0.04f + clickTone.high * 1.1f + clickTone.band * 0.7f + pop * 0.5f).out(GAIN)
    }

    private fun click() {
        val i = quietest(amp)
        val r = random.nextFloat()
        amp[i] = 0.2f + 0.8f * r * r
        decay[i] = exp(-1f / (rate * (0.0003f + 0.0015f * random.nextFloat())))
    }

    companion object {
        const val CRACKLES_PER_SECOND = 7f
        const val POPS_PER_SECOND = 0.35f
        const val GAIN = 0.92f
    }
}
