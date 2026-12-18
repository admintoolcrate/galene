package cc.toolcrate.galene.sound

import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The synthesized nature sounds, made live from random numbers, so never a loop. (The others
 * are recordings: see [Recording].)
 *
 * They are made in stereo, each ear with its own texture (drops and bubbles land at different
 * places), around shared slow movements (a wave, a gust). Most
 * start from pink rather than white noise, and each ends in a gentle low-pass, so none is
 * hissy: real water and wind heard from a few metres away have little top end.
 *
 * Every source is scaled towards [NoiseSource.TARGET_RMS] by its gain (see
 * NatureSourcesTest). Sea, rain, wind and waterfall also use a bass shelf to reduce
 * excess low-frequency energy measured against real recordings; the gain is compensated
 * conservatively to leave peak headroom. See tools/audio-audition.md.
 */
object NatureSources {
    fun create(sound: Sound, sampleRate: Int, random: Random): Source = when (sound) {
        Sound.Sea -> SeaSource(sampleRate, random)
        Sound.Rain -> RainSource(sampleRate, random)
        Sound.Wind -> WindSource(sampleRate, random)
        Sound.Bubbles -> BubblesSource(sampleRate, random)
        Sound.Waterfall -> WaterfallSource(sampleRate, random)
        Sound.Thunder -> ThunderSource(sampleRate, random)
        Sound.Chimes -> ChimesSource(sampleRate, random)
        Sound.Leaves -> LeavesSource(sampleRate, random)
        Sound.Train -> TrainSource(sampleRate, random)
        Sound.Fan -> FanSource(sampleRate, random)
        else -> error("$sound is not a synthesized nature sound")
    }

    /** Filters are retuned every so many samples rather than every one: cheaper, inaudible. */
    internal const val CONTROL_EVERY = 32
}

/** The shared tail of every nature source: a gentle low-pass per ear, a gain, a safe range. */
private abstract class StereoSource(
    rate: Int, topHz: Float, private val gain: Float,
    bassHz: Float = 250f, bassCut: Float = 0f,
) : Source {
    private val topL = Svf(rate, topHz, 0.6f)
    private val topR = Svf(rate, topHz, 0.6f)
    private val bassL = if (bassCut > 0f) BassRelief(rate, bassHz, bassCut) else null
    private val bassR = if (bassCut > 0f) BassRelief(rate, bassHz, bassCut) else null
    final override var left = 0f; private set
    final override var right = 0f; private set

    protected fun emit(l: Float, r: Float) {
        // A little of each ear in the other, as with any natural recording: fully separate
        // ears sound odd on headphones.
        val ll = l + CROSSFEED * r
        val rr = r + CROSSFEED * l
        val filteredL = topL.process(ll)
        val filteredR = topR.process(rr)
        val rawL = (bassL?.process(filteredL) ?: filteredL) * gain
        val rawR = (bassR?.process(filteredR) ?: filteredR) * gain
        val trim = peakGain(rawL, rawR)
        left = rawL * trim
        right = rawR * trim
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
    StereoSource(rate, 4500f, GAIN, bassHz = 350f, bassCut = 0.65f) {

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
                val tail = eventTail(x)
                env = kotlin.math.exp(-3.5f * x) * strength * tail
                foam = kotlin.math.exp(-2.2f * x) * strength * tail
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

    companion object { const val GAIN = 0.38f }
}

/**
 * Rain: a soft, steady patter. Thousands of tiny ticks, darker and quieter the further off
 * they are, the odd closer drop, and little bubbles where drops land in puddles; under it, the
 * even hush of rain across a wide area.
 */
private class RainSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 5200f, GAIN, bassHz = 250f, bassCut = 0.55f) {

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
        val l = hushL.low * 0.22f * h + farToneL.band * 0.9f + nearToneL.band * 0.48f + puddleL.next() * 0.65f
        val r = hushR.low * 0.22f * h + farToneR.band * 0.9f + nearToneR.band * 0.48f + puddleR.next() * 0.65f
        emit(l, r)
    }

    companion object { const val GAIN = 0.64f }
}

/**
 * Wind: broad bands of pink noise rising and falling with gusts that come and go over
 * several seconds, moving a little from side to side, with a soft low rumble in the strongest.
 */
private class WindSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 2800f, GAIN, bassHz = 250f, bassCut = 0.45f) {

    private val pinkL = Pink(); private val pinkR = Pink()
    private val bodyL = Svf(rate, 400f, 0.9f); private val bodyR = Svf(rate, 400f, 0.9f)
    private val airL = Svf(rate, 1200f, 1.6f); private val airR = Svf(rate, 1200f, 1.6f)
    private val lowL = OnePole(rate, 110f); private val lowR = OnePole(rate, 110f)
    // Keep a steady wind bed underneath gusts. A wider range let different
    // random seeds vary by over 8 LUFS in 30 seconds; retain movement without
    // the extreme lulls and surges (see tools/audio-audition.md).
    private val gust = Drift(rate, random, 0.40f, 0.76f, 0.2f, 0.16f)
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

    companion object { const val GAIN = 0.60f }
}

/**
 * Bubbles: hundreds a second, mostly small and high, some deeper, each ringing briefly and
 * rising in pitch as it bursts. Under them, a low rush of moving water. The flow swells and
 * eases a little.
 */
private class BubblesSource(private val rate: Int, private val random: Random) :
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
 * Thunder: a storm far off. Slow rolls of thunder come every half a minute or so, each swelling
 * in over a second or two and grumbling away for several more; nothing cracks or starts
 * suddenly. Under them, the hush of rain across the fields and a low, steady rumble.
 */
private class ThunderSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 2400f, GAIN) {

    private inner class Roll {
        private var t = 0; private var attack = 1; private var length = 1
        private var strength = 0f
        var pan = 0f; private set
        var env = 0f; private set
        /** Samples until this roll begins; it waits silent till then. */
        private var wait = 0

        init { schedule(random.nextFloat() * 12f) }

        private fun schedule(inSeconds: Float) {
            wait = (inSeconds * rate).toInt()
            attack = (rate * (1.2f + 1.6f * random.nextFloat())).toInt()
            length = attack + (rate * (5f + 6f * random.nextFloat())).toInt()
            val r = random.nextFloat()
            strength = 0.35f + 0.65f * r * r
            pan = random.nextFloat() * 1.4f - 0.7f
            t = 0
        }

        fun next() {
            if (wait > 0) { wait--; env = 0f; return }
            env = if (t < attack) {
                val x = t.toFloat() / attack
                x * x * (3 - 2 * x) * strength
            } else {
                val x = (t - attack).toFloat() / (length - attack)
                kotlin.math.exp(-3.2f * x) * strength * eventTail(x)
            }
            if (++t >= length) schedule(14f + 30f * random.nextFloat())
        }
    }

    private val rolls = arrayOf(Roll(), Roll())
    private val grumble = Drift(rate, random, 0.45f, 1f, 3f, 2.5f)
    private val brownL = Brownian(); private val brownR = Brownian()
    private val lowL = Svf(rate, 220f, 0.7f); private val lowR = Svf(rate, 240f, 0.7f)
    private val pinkL = Pink(); private val pinkR = Pink()
    private val hushL = Svf(rate, 1300f, 0.6f); private val hushR = Svf(rate, 1300f, 0.6f)
    private val farL = OnePole(rate, 90f); private val farR = OnePole(rate, 90f)

    override fun step() {
        val wl = random.white(); val wr = random.white()
        val bl = brownL.process(wl); val br = brownR.process(wr)
        lowL.process(bl); lowR.process(br)
        hushL.process(pinkL.process(random.white())); hushR.process(pinkR.process(random.white()))
        val g = grumble.next()
        var l = hushL.low * 0.16f + farL.process(bl) * 2.4f
        var r = hushR.low * 0.16f + farR.process(br) * 2.4f
        for (roll in rolls) {
            roll.next()
            val e = roll.env * g * 14f
            l += lowL.low * e * panL(roll.pan)
            r += lowR.low * e * panR(roll.pan)
        }
        emit(l, r)
    }

    companion object { const val GAIN = 0.534f }
}

/**
 * Wind chimes: metal tubes in a soft breeze. Each strike rings a few inharmonic partials (as a
 * hanging tube does) that fade over seconds; the tubes are tuned to a pentatonic scale, so any
 * two sound well together, and they're struck more often as the breeze gusts. Each strike comes
 * in over a few milliseconds, never with a click.
 */
private class ChimesSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 6500f, GAIN) {

    /** A pool of ringing partials, each a slowly shrinking rotating phasor. */
    private val size = 48
    private val re = FloatArray(size); private val im = FloatArray(size)
    private val cw = FloatArray(size); private val sw = FloatArray(size)
    private val decay = FloatArray(size); private val amp = FloatArray(size)
    private val onset = FloatArray(size); private val pan = FloatArray(size)
    private var next = 0
    private val attack = decayFor(0.012f, rate)

    private val breeze = Drift(rate, random, 0.15f, 1f, 0.25f, 0.25f)
    private val pinkL = Pink(); private val pinkR = Pink()
    private val airL = Svf(rate, 500f, 0.8f); private val airR = Svf(rate, 540f, 0.8f)

    private fun strike() {
        val tube = random.nextInt(NOTES.size)
        val hz = NOTES[tube]
        val velocity = 0.25f + 0.75f * random.nextFloat()
        val p = TUBE_PAN[tube]
        for (k in RATIOS.indices) {
            val i = next; next = (next + 1) % size
            val w = (2.0 * Math.PI * hz * RATIOS[k] / rate)
            cw[i] = kotlin.math.cos(w).toFloat(); sw[i] = kotlin.math.sin(w).toFloat()
            re[i] = 1f; im[i] = 0f
            decay[i] = decayFor(DECAYS[k] * (0.8f + 0.4f * random.nextFloat()), rate)
            amp[i] = velocity * LEVELS[k]
            onset[i] = 1f
            pan[i] = p
        }
    }

    override fun step() {
        val b = breeze.next()
        if (random.happens(0.5f + 3.2f * b * b, rate)) strike()
        var l = 0f; var r = 0f
        for (i in 0 until size) {
            if (amp[i] < 1e-5f) continue
            val x = re[i] * cw[i] - im[i] * sw[i]
            val y = re[i] * sw[i] + im[i] * cw[i]
            re[i] = x; im[i] = y
            onset[i] *= attack
            amp[i] *= decay[i]
            val a = amp[i] * (1f - onset[i])
            // The right ear hears each partial a quarter-cycle later, as a tube to one side
            // reaches the ears at different times: a ringing tube, not a tone inside the head.
            l += y * a * panL(pan[i]); r += x * a * panR(pan[i])
        }
        airL.process(pinkL.process(random.white())); airR.process(pinkR.process(random.white()))
        emit(l + airL.band * 0.05f * b, r + airR.band * 0.05f * b)
    }

    companion object {
        const val GAIN = 0.284f
        /** A major pentatonic from C5: no two tubes clash. */
        private val NOTES = floatArrayOf(523.25f, 587.33f, 659.26f, 783.99f, 880f, 1046.5f)
        private val TUBE_PAN = floatArrayOf(-0.8f, -0.4f, 0.15f, 0.5f, -0.15f, 0.8f)
        /** A free tube's first partials, and how loud and how long each rings. */
        private val RATIOS = floatArrayOf(1f, 2.756f, 5.404f)
        private val LEVELS = floatArrayOf(1f, 0.22f, 0.045f)
        private val DECAYS = floatArrayOf(2.6f, 1.2f, 0.45f)
    }
}

/**
 * A fan: a steady rush of air, a soft low whir from the motor and the faint, even beat of the
 * blades. It doesn't change, which is the point.
 */
private class FanSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 3200f, GAIN) {

    private val pinkL = Pink(); private val pinkR = Pink()
    private val airL = Svf(rate, 650f, 0.6f); private val airR = Svf(rate, 700f, 0.6f)
    private val lowL = OnePole(rate, 160f); private val lowR = OnePole(rate, 160f)
    private val wobble = Drift(rate, random, 0.97f, 1.03f, 0.3f, 0.3f)
    private var phase = 0f
    private var blade = 0f

    override fun step() {
        val w = wobble.next()
        phase += (2f * Math.PI.toFloat() * HUM_HZ * w / rate); if (phase > 2f * Math.PI.toFloat()) phase -= 2f * Math.PI.toFloat()
        blade += (2f * Math.PI.toFloat() * BLADE_HZ * w / rate); if (blade > 2f * Math.PI.toFloat()) blade -= 2f * Math.PI.toFloat()
        val beat = 1f + 0.06f * kotlin.math.sin(blade)
        val hum = 0.012f * (kotlin.math.sin(phase) + 0.4f * kotlin.math.sin(2f * phase))
        val xl = pinkL.process(random.white()); val xr = pinkR.process(random.white())
        airL.process(xl); airR.process(xr)
        val l = (airL.low * 0.5f + lowL.process(xl) * 0.4f) * beat + hum
        val r = (airR.low * 0.5f + lowR.process(xr) * 0.4f) * beat + hum
        emit(l, r)
    }

    companion object {
        const val GAIN = 0.12f
        private const val HUM_HZ = 100f
        private const val BLADE_HZ = 16f
    }
}

/**
 * A waterfall: a great deal of water falling a long way. A deep, wide roar, and over it the
 * dense spray of thousands of bubbles a second, steady but never still.
 */
private class WaterfallSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 4200f, GAIN, bassHz = 350f, bassCut = 0.65f) {

    private val pinkL = Pink(); private val pinkR = Pink()
    private val roarL = Svf(rate, 900f, 0.5f); private val roarR = Svf(rate, 950f, 0.5f)
    private val brownL = Brownian(); private val brownR = Brownian()
    private val deepL = OnePole(rate, 200f); private val deepR = OnePole(rate, 200f)
    private val sprayL = Bubbles(rate, 96); private val sprayR = Bubbles(rate, 96)
    private val surge = Drift(rate, random, 0.85f, 1.1f, 0.8f, 0.6f)

    override fun step() {
        val s = surge.next()
        if (random.happens(900f * s, rate)) sprayL.spawn(random.logBetween(600f, 3600f), 0.02f + 0.05f * random.nextFloat())
        if (random.happens(900f * s, rate)) sprayR.spawn(random.logBetween(600f, 3600f), 0.02f + 0.05f * random.nextFloat())
        val wl = random.white(); val wr = random.white()
        roarL.process(pinkL.process(wl)); roarR.process(pinkR.process(wr))
        val l = roarL.low * 0.3f * s + deepL.process(brownL.process(wl)) * 3f + sprayL.next()
        val r = roarR.low * 0.3f * s + deepR.process(brownR.process(wr)) * 3f + sprayR.next()
        emit(l, r)
    }

    companion object { const val GAIN = 0.49f }
}

/**
 * A shared gust in the canopy and smaller patches of leaves on either side. Each flutter
 * has a soft attack and a longer tail. A gust brings more flutters and brighter rustling.
 */
private class LeavesSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 4500f, GAIN) {
    private val gust = Drift(rate, random, 0.3f, 1.15f, 0.32f, 0.26f)

    private inner class Branch {
        private val air = Pink()
        private val canopy = Svf(rate, 360f, 0.6f)
        private val rustle = Svf(rate, 1600f, 0.9f)
        private val attack = OnePole(rate, 45f)
        private val decay = kotlin.math.exp(-1f / (rate * 0.027f))
        private var flutter = 0f
        private var remaining = 0
        private var untilNext = 0

        fun next(wind: Float): Float {
            // A branch turns a few leaves in succession. Gaps between clusters
            // let the softer canopy come through without a continuous hiss.
            if (remaining == 0 && random.happens(1.5f + 4f * wind, rate)) {
                remaining = random.nextInt(2, 7)
                untilNext = 0
            }
            if (remaining > 0 && untilNext-- <= 0) {
                remaining--
                untilNext = (rate * (0.018f + 0.045f * random.nextFloat())).toInt()
                flutter = 0.35f + 0.65f * random.nextFloat()
                rustle.set(random.logBetween(1100f, 3200f), 0.9f)
            }
            flutter *= decay
            val x = air.process(random.white())
            canopy.process(x)
            rustle.process(x)
            return canopy.band * (0.35f + 0.62f * wind) +
                rustle.band * (0.12f + attack.process(flutter) * wind * 1.15f)
        }
    }

    private val west = Branch()
    private val east = Branch()

    override fun step() {
        val wind = gust.next()
        emit(west.next(wind), east.next(wind))
    }

    companion object { const val GAIN = 0.3173f }
}

/**
 * Inside a carriage. Pairs of axles cross the expansion joints at a gently changing speed.
 * The suspension rounds off each crossing. The two sides share its timing, while their
 * wheel noise and the air passing the windows are independent.
 */
private class TrainSource(private val rate: Int, private val random: Random) :
    StereoSource(rate, 2400f, GAIN) {
    private val speed = Drift(rate, random, 0.82f, 1.14f, 0.13f, 0.09f)
    private var position = 0f
    private var secondAxle = true
    private var pressure = 0f
    private val release = kotlin.math.exp(-1f / (rate * 0.09f))
    private val suspension = OnePole(rate, 14f)

    private inner class Wheels(hz: Float) {
        private val road = Pink()
        private val body = Svf(rate, hz, 1.45f)
        private val rail = Svf(rate, 205f, 1.05f)
        private val window = Svf(rate, 780f, 0.65f)

        fun next(load: Float): Float {
            val x = road.process(random.white())
            body.process(x)
            rail.process(x)
            window.process(x)
            return body.band * (0.46f + 0.38f * load) +
                rail.band * (0.20f + 0.65f * load) + window.band * 0.22f
        }
    }

    private val near = Wheels(82f)
    private val far = Wheels(89f)

    override fun step() {
        position += speed.next() / rate
        if (position >= 0.91f) {
            position -= 0.91f
            pressure = 0.8f + 0.2f * random.nextFloat()
            secondAxle = false
        } else if (!secondAxle && position >= 0.16f) {
            pressure = 0.6f + 0.2f * random.nextFloat()
            secondAxle = true
        }
        pressure *= release
        val load = suspension.process(pressure)
        emit(near.next(load), far.next(load))
    }

    companion object { const val GAIN = 0.266f }
}
