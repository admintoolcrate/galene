package cc.toolcrate.galene.sound

import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Nature sounds, made live from random numbers: never recordings, so never a loop.
 *
 * They are made in stereo, each ear with its own texture (drops, ripples and crackles land at
 * different places), around shared slow movements (a wave, a gust, the fire's flicker). Most
 * start from pink rather than white noise, and each ends in a gentle low-pass, so none is
 * hissy: real water, wind and fire heard from a few metres away have little top end.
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

/** The shared tail of every nature source: a gentle low-pass per ear, a gain, a safe range. */
private abstract class StereoSource(rate: Int, topHz: Float, private val gain: Float) : Source {
    private val topL = Svf(rate, topHz, 0.6f)
    private val topR = Svf(rate, topHz, 0.6f)
    final override var left = 0f; private set
    final override var right = 0f; private set

    protected fun emit(l: Float, r: Float) {
        // A little of each ear in the other, as with any natural recording: fully separate
        // ears sound odd on headphones.
        val ll = l + CROSSFEED * r
        val rr = r + CROSSFEED * l
        left = (topL.process(ll) * gain).coerceIn(-1f, 1f)
        right = (topR.process(rr) * gain).coerceIn(-1f, 1f)
    }

    private companion object { const val CROSSFEED = 0.2f }
}

/** Equal-power pan: -1 left, 0 centre, 1 right. */
private fun panL(p: Float) = sqrt((1f - p) * 0.5f)
private fun panR(p: Float) = sqrt((1f + p) * 0.5f)

/**
 * The sea. Waves of irregular length and strength build, break (louder and brighter, with a
 * fizz of foam) and wash back out; two overlap, each somewhere a little left or right. Under
 * them, the steady low roar of the sea further out.
 */
private class SeaSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 4500f, GAIN) {

    private inner class Wave(startAt: Float) {
        private var length = 0; private var peak = 0; private var t = 0
        private var strength = 0f
        var pan = 0f; private set
        var env = 0f; private set
        /** How much foam: rises as the wave breaks, then fades as it washes out. */
        var foam = 0f; private set

        init { begin(); t = (length * startAt).toInt() }

        private fun begin() {
            // Mostly middling waves, sometimes a small one, now and then a big one.
            length = (rate * (6f + 10f * random.nextFloat())).toInt()
            peak = (length * (0.3f + 0.25f * random.nextFloat())).toInt()
            val r = random.nextFloat()
            strength = 0.3f + 0.7f * r * sqrt(r)
            pan = random.nextFloat() * 1.2f - 0.6f
            t = 0
        }

        fun next() {
            if (t >= length) begin()
            if (t < peak) {
                val x = t.toFloat() / peak
                env = x * x * (3 - 2 * x) * strength
                foam = env * x * x * x
            } else {
                val x = (t - peak).toFloat() / (length - peak)
                env = kotlin.math.exp(-3.5f * x) * strength
                foam = kotlin.math.exp(-2.2f * x) * strength
            }
            t++
        }
    }

    private val waves = arrayOf(Wave(0f), Wave(0.45f))
    private val pinkL = Pink(); private val pinkR = Pink()
    private val bodyL = Array(2) { Svf(rate, 300f, 0.5f) }
    private val bodyR = Array(2) { Svf(rate, 300f, 0.5f) }
    private val farL = Brownian(); private val farR = Brownian()
    private val farLowL = OnePole(rate, 350f); private val farLowR = OnePole(rate, 350f)
    private val foamL = Bubbles(rate, 40); private val foamR = Bubbles(rate, 40)
    private var n = 0

    override fun step() {
        val control = n++ % NatureSources.CONTROL_EVERY == 0
        val wl = random.white(); val wr = random.white()
        val pl = pinkL.process(wl); val pr = pinkR.process(wr)
        var l = farLowL.process(farL.process(wl)) * 2.2f
        var r = farLowR.process(farR.process(wr)) * 2.2f
        var foam = 0f
        var foamPan = 0f
        for (k in waves.indices) {
            val w = waves[k]
            w.next()
            if (control) {
                val hz = 160f + 1500f * w.env.pow(1.4f)
                bodyL[k].set(hz, 0.5f); bodyR[k].set(hz * 1.07f, 0.5f)
            }
            l += bodyL[k].process(pl) * w.env * panL(w.pan)
            r += bodyR[k].process(pr) * w.env * panR(w.pan)
            if (w.foam > foam) { foam = w.foam; foamPan = w.pan }
        }
        // Foam: many tiny bubbles bursting as the wave breaks and runs up the shore.
        val perSecond = 900f * foam
        if (random.happens(perSecond * panL(foamPan), rate)) foamL.spawn(random.logBetween(1800f, 6000f), 0.02f + 0.05f * random.nextFloat())
        if (random.happens(perSecond * panR(foamPan), rate)) foamR.spawn(random.logBetween(1800f, 6000f), 0.02f + 0.05f * random.nextFloat())
        emit(l + foamL.next(), r + foamR.next())
    }

    companion object { const val GAIN = 0.205f }
}

/**
 * Rain: a soft, steady patter. Thousands of tiny ticks, darker and quieter the further off
 * they are, the odd closer drop, and little bubbles where drops land in puddles; under it, the
 * even hush of rain across a wide area.
 */
private class RainSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 6000f, GAIN) {

    private val heaviness = Drift(rate, random, 0.8f, 1f, 0.12f, 0.15f)
    private val pinkL = Pink(); private val pinkR = Pink()
    private val hushL = Svf(rate, 1800f, 0.6f); private val hushR = Svf(rate, 1800f, 0.6f)
    private val farTicksL = Ticks(random, 48); private val farTicksR = Ticks(random, 48)
    private val farToneL = Svf(rate, 2200f, 0.8f); private val farToneR = Svf(rate, 2200f, 0.8f)
    private val nearL = Ticks(random, 8); private val nearR = Ticks(random, 8)
    private val nearToneL = Svf(rate, 1100f, 1.2f); private val nearToneR = Svf(rate, 1100f, 1.2f)
    private val puddleL = Bubbles(rate, 24); private val puddleR = Bubbles(rate, 24)

    override fun step() {
        val h = heaviness.next()
        if (random.happens(1100f * h, rate)) farTicksL.spawn(0.05f + 0.25f * random.nextFloat().pow(3), decayFor(0.0004f + 0.0012f * random.nextFloat(), rate))
        if (random.happens(1100f * h, rate)) farTicksR.spawn(0.05f + 0.25f * random.nextFloat().pow(3), decayFor(0.0004f + 0.0012f * random.nextFloat(), rate))
        if (random.happens(5f, rate)) nearL.spawn(0.3f + 0.5f * random.nextFloat(), decayFor(0.002f + 0.003f * random.nextFloat(), rate))
        if (random.happens(5f, rate)) nearR.spawn(0.3f + 0.5f * random.nextFloat(), decayFor(0.002f + 0.003f * random.nextFloat(), rate))
        if (random.happens(35f * h, rate)) puddleL.spawn(random.logBetween(1200f, 4000f), 0.03f + 0.06f * random.nextFloat())
        if (random.happens(35f * h, rate)) puddleR.spawn(random.logBetween(1200f, 4000f), 0.03f + 0.06f * random.nextFloat())

        hushL.process(pinkL.process(random.white())); hushR.process(pinkR.process(random.white()))
        farToneL.process(farTicksL.next()); farToneR.process(farTicksR.next())
        nearToneL.process(nearL.next()); nearToneR.process(nearR.next())
        val l = hushL.low * 0.22f * h + farToneL.band * 0.9f + nearToneL.band * 0.6f + puddleL.next()
        val r = hushR.low * 0.22f * h + farToneR.band * 0.9f + nearToneR.band * 0.6f + puddleR.next()
        emit(l, r)
    }

    companion object { const val GAIN = 0.46f }
}

/**
 * Wind: broad bands of pink noise rising and falling with gusts that come and go over
 * several seconds, moving a little from side to side, with a soft low rumble in the strongest.
 */
private class WindSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 2800f, GAIN) {

    private val pinkL = Pink(); private val pinkR = Pink()
    private val bodyL = Svf(rate, 400f, 0.9f); private val bodyR = Svf(rate, 400f, 0.9f)
    private val airL = Svf(rate, 1200f, 1.6f); private val airR = Svf(rate, 1200f, 1.6f)
    private val lowL = OnePole(rate, 110f); private val lowR = OnePole(rate, 110f)
    private val gust = Drift(rate, random, 0.15f, 1f, 0.2f, 0.16f)
    private val pitch = Drift(rate, random, 220f, 620f, 0.3f, 0.2f)
    private val sway = Drift(rate, random, -0.5f, 0.5f, 0.15f, 0.12f)
    private var n = 0

    override fun step() {
        val g = gust.next(); val p = pitch.next(); val s = sway.next()
        if (n++ % NatureSources.CONTROL_EVERY == 0) {
            val hz = p * (0.75f + 0.5f * g)
            bodyL.set(hz, 0.8f + 0.6f * g); bodyR.set(hz * 1.09f, 0.8f + 0.6f * g)
            airL.set(hz * 2.6f, 1.6f); airR.set(hz * 2.8f, 1.6f)
        }
        val xl = pinkL.process(random.white()); val xr = pinkR.process(random.white())
        bodyL.process(xl); bodyR.process(xr); airL.process(xl); airR.process(xr)
        val l = (bodyL.band + airL.band * 0.25f * g + lowL.process(xl) * 0.5f) * g * panL(s)
        val r = (bodyR.band + airR.band * 0.25f * g + lowR.process(xr) * 0.5f) * g * panR(s)
        emit(l, r)
    }

    companion object { const val GAIN = 0.48f }
}

/**
 * A stream: water running over stones, made of bubbles: hundreds a second, mostly small and
 * high in the shallows, some deeper, each ringing briefly and rising in pitch as it bursts.
 * Under them, a low rush of moving water. The flow swells and eases a little.
 */
private class StreamSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 5000f, GAIN) {

    private val bubblesL = Bubbles(rate, 64); private val bubblesR = Bubbles(rate, 64)
    private val flow = Drift(rate, random, 0.7f, 1.15f, 0.6f, 0.5f)
    private val pinkL = Pink(); private val pinkR = Pink()
    private val rushL = Svf(rate, 700f, 0.6f); private val rushR = Svf(rate, 700f, 0.6f)

    private fun bubble(b: Bubbles) {
        val hz = random.logBetween(320f, 2600f)
        // Bigger (lower) bubbles are louder; most are quiet.
        val r = random.nextFloat()
        b.spawn(hz, (0.04f + 0.16f * r * r) * (900f / hz).pow(0.6f))
    }

    override fun step() {
        val f = flow.next()
        if (random.happens(260f * f, rate)) bubble(bubblesL)
        if (random.happens(260f * f, rate)) bubble(bubblesR)
        rushL.process(pinkL.process(random.white())); rushR.process(pinkR.process(random.white()))
        emit(bubblesL.next() + rushL.low * 0.18f * f, bubblesR.next() + rushR.low * 0.18f * f)
    }

    companion object { const val GAIN = 0.547f }
}

/**
 * Fire: a low, uneven roar and the soft breath of the flames, both flickering; crackles in
 * little clusters, each landing somewhere left or right; and now and then a deeper pop as
 * a pocket of sap bursts.
 */
private class FireSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 6500f, GAIN) {

    private val flicker = Drift(rate, random, 0.5f, 1f, 1.5f, 3f)
    private val brownL = Brownian(); private val brownR = Brownian()
    private val roarL = OnePole(rate, 200f); private val roarR = OnePole(rate, 200f)
    private val pinkL = Pink(); private val pinkR = Pink()
    private val breathL = Svf(rate, 500f, 0.8f); private val breathR = Svf(rate, 500f, 0.8f)

    private val crackL = Ticks(random, 12); private val crackR = Ticks(random, 12)
    private val crackToneL = Svf(rate, 1900f, 0.9f); private val crackToneR = Svf(rate, 1900f, 0.9f)
    private var pending = 0; private var nextIn = 0; private var clusterPan = 0f

    private val popL = Ticks(random, 2); private val popR = Ticks(random, 2)
    private val popToneL = Svf(rate, 260f, 1.5f); private val popToneR = Svf(rate, 260f, 1.5f)

    override fun step() {
        if (random.happens(6f, rate)) {
            pending = 1 + random.nextInt(6)
            nextIn = 0
            clusterPan = random.nextFloat() * 1.6f - 0.8f
        }
        if (pending > 0 && --nextIn <= 0) {
            val r = random.nextFloat()
            val level = 0.15f + 0.85f * r * r
            val d = decayFor(0.0003f + 0.0012f * random.nextFloat(), rate)
            crackL.spawn(level * panL(clusterPan), d); crackR.spawn(level * panR(clusterPan), d)
            pending--
            nextIn = (rate * (0.006f + 0.03f * random.nextFloat())).toInt()
        }
        if (random.happens(0.3f, rate)) {
            val p = random.nextFloat() * 1.2f - 0.6f
            val level = 0.6f + 0.4f * random.nextFloat()
            popL.spawn(level * panL(p), decayFor(0.012f, rate)); popR.spawn(level * panR(p), decayFor(0.012f, rate))
        }
        val f = flicker.next()
        val wl = random.white(); val wr = random.white()
        breathL.process(pinkL.process(wl)); breathR.process(pinkR.process(wr))
        crackToneL.process(crackL.next()); crackToneR.process(crackR.next())
        popToneL.process(popL.next()); popToneR.process(popR.next())
        val l = roarL.process(brownL.process(wl)) * 3f * f + breathL.band * 0.06f * f + crackToneL.band * 1.2f + popToneL.band * 1.5f
        val r = roarR.process(brownR.process(wr)) * 3f * f + breathR.band * 0.06f * f + crackToneR.band * 1.2f + popToneR.band * 1.5f
        emit(l, r)
    }

    companion object { const val GAIN = 1.36f }
}
