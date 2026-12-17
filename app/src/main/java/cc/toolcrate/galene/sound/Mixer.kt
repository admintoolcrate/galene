package cc.toolcrate.galene.sound

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Makes the stream: every sound in the [Mix], each at its own gain, crossfaded when the mix
 * changes, under an overall fade [envelope] for starting, pausing, stopping and the sleep
 * timer's end. Pure Kotlin, so tests can listen to exactly what the speaker would get.
 *
 * Each sound's gain moves by power (its square), in a straight line: a sound going out and one
 * coming in add up to a steady loudness, as unrelated sounds do, so nothing dips or jumps.
 *
 * Not thread-safe by itself; [cc.toolcrate.galene.playback.NoiseEngine] guards it.
 */
class Mixer(
    val sampleRate: Int,
    mix: Mix,
    private val random: () -> Random = { Random.Default },
    private val clips: ClipLibrary = ClipLibrary.None,
) {
    constructor(sampleRate: Int, sound: Sound, random: () -> Random = { Random.Default }, clips: ClipLibrary = ClipLibrary.None) :
        this(sampleRate, Mix.solo(sound), random, clips)

    /** A sound and its source, with its power (gain squared) ramping to where the mix wants it. */
    private inner class Voice(val sound: Sound, power: Float) {
        val source = sound.source(sampleRate, random(), clips)
        val power = Ramp(power)
    }

    private val voices = mutableListOf<Voice>()

    /** The mix as last set: what is playing, or fading towards. */
    var mix: Mix = mix
        private set

    init {
        mix.gains().forEach { (s, g) -> voices += Voice(s, g * g) }
    }

    /** Overall gain, 0..1. Starts silent; call [fadeTo] to bring it in. */
    val envelope = Ramp(0f)

    /** The lead sound of the mix. */
    val sound: Sound get() = mix.lead

    /** Sounds being made right now, including any still fading out. For tests. */
    internal val sounding: List<Sound> get() = voices.map { it.sound }

    /** Silent and staying silent: safe to stop the audio output. */
    val isSilent: Boolean get() = envelope.value == 0f && !envelope.isMoving

    fun samples(ms: Int): Int = (sampleRate.toLong() * ms / 1000).toInt()

    fun fadeTo(target: Float, ms: Int) = envelope.moveTo(target.coerceIn(0f, 1f), samples(ms))

    /** Play [next] alone, crossfading over [ms]. */
    fun setSound(next: Sound, ms: Int = CROSSFADE_MS) = setMix(Mix.solo(next), ms)

    /**
     * Move to [next] over [ms]: new sounds fade in, sounds no longer wanted fade out and are let
     * go, levels glide. While silent the change is immediate.
     */
    fun setMix(next: Mix, ms: Int = CROSSFADE_MS) {
        if (next == mix) return
        mix = next
        val gains = next.gains()
        if (isSilent) {
            voices.removeAll { it.sound !in gains }
            gains.forEach { (s, g) ->
                val v = voices.firstOrNull { it.sound == s } ?: Voice(s, 0f).also { voices += it }
                v.power.moveTo(g * g, 0)
            }
            return
        }
        val n = samples(ms).coerceAtLeast(1)
        for (v in voices) v.power.moveTo(gains[v.sound]?.let { it * it } ?: 0f, n)
        gains.forEach { (s, g) ->
            if (voices.none { it.sound == s }) voices += Voice(s, 0f).also { it.power.moveTo(g * g, n) }
        }
    }

    /** Fill [out] with [frames] stereo frames, interleaved left, right. */
    fun render(out: FloatArray, frames: Int = out.size / 2) {
        for (i in 0 until frames) {
            var l = 0f
            var r = 0f
            for (j in voices.indices) {
                val v = voices[j]
                v.source.step()
                val a = sqrt(v.power.next().coerceAtLeast(0f))
                l += v.source.left * a
                r += v.source.right * a
            }
            // Equal power controls average level, but peaks can coincide. Apply one
            // reduction to both channels so a transient cannot shift the stereo image.
            val g = envelope.next() * peakGain(l, r)
            out[2 * i] = l * g
            out[2 * i + 1] = r * g
        }
        // Sounds that have faded right out are let go.
        voices.removeAll { it.power.value == 0f && !it.power.isMoving && it.sound !in mix }
    }

    companion object {
        const val FADE_MS = 500
        const val CROSSFADE_MS = 1200
        /** The sleep timer lets the noise go gently. */
        const val SLEEP_FADE_MS = 20_000
    }
}

/** Unity through 0.8, then a smooth knee approaching 0.95 without clipping. */
internal fun peakGain(left: Float, right: Float): Float {
    val peak = maxOf(abs(left), abs(right))
    if (peak <= 0.8f) return 1f
    val excess = peak - 0.8f
    return (0.8f + 0.15f * excess / (0.15f + excess)) / peak
}
