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
 * coming in add up by power, as unrelated sounds do. Fixed source trims reduce perceived
 * loudness differences without changing the user’s layer percentages or the raw noise colours.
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
        val trim = Loudness.gain(sound)
        val power = Ramp(power)
        val balance = Ramp(0f)
    }

    private val voices = mutableListOf<Voice>()

    /** The mix as last set: what is playing, or fading towards. */
    var mix: Mix = mix
        private set

    init {
        mix.gains().forEach { (s, g) ->
            voices += Voice(s, g * g).apply {
                balance.moveTo(mix.layers.first { it.sound == s }.balance / 100f, 0)
            }
        }
    }

    /** Overall gain, 0..1. Starts silent; call [fadeTo] to bring it in. */
    val envelope = Ramp(0f)

    /** Separate from the transport envelope: smooth volume changes without restarting playback. */
    private val master = Ramp(1f)
    private val toneFilter = ToneFilter(sampleRate)

    fun setTone(tone: Tone, ms: Int = 150) = toneFilter.set(tone, samples(ms))
    private var pendingCrossfadeMs: Int? = null

    fun setVolume(level: Float, ms: Int = VOLUME_RAMP_MS) =
        master.moveTo(level.coerceIn(0f, 1f), samples(ms))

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
        // Slider edits should follow the hand, not take a full sound crossfade.
        val duration = if (ms == CROSSFADE_MS && pendingCrossfadeMs == null &&
            mix.sounds == next.sounds && voices.all { it.sound in next }) LEVEL_RAMP_MS else ms
        mix = next
        val gains = next.gains()
        // Stage voices once. Keep the audible mix until new recordings have decoded,
        // rather than crossfading into a hole. A later selection supersedes this one.
        gains.keys.forEach { s ->
            if (voices.none { it.sound == s }) voices += Voice(s, 0f)
        }
        if (isSilent) {
            pendingCrossfadeMs = null
            voices.removeAll { it.sound !in gains }
            applyGains(gains, 0)
        } else if (waitingForClips(gains)) {
            pendingCrossfadeMs = duration
        } else {
            pendingCrossfadeMs = null
            applyGains(gains, samples(duration).coerceAtLeast(1))
        }
    }

    private fun waitingForClips(gains: Map<Sound, Float>): Boolean =
        voices.any { (gains[it.sound] ?: 0f) > 0f && (it.source as? LoopSource)?.isLoading == true }

    private fun applyGains(gains: Map<Sound, Float>, frames: Int) {
        for (v in voices) {
            v.power.moveTo(gains[v.sound]?.let { it * it } ?: 0f, frames)
            mix.layers.firstOrNull { it.sound == v.sound }?.let {
                v.balance.moveTo(it.balance / 100f, frames)
            }
        }
    }

    /** Fill [out] with [frames] stereo frames, interleaved left, right. */
    fun render(out: FloatArray, frames: Int = out.size / 2) {
        pendingCrossfadeMs?.let { ms ->
            val gains = mix.gains()
            if (!waitingForClips(gains)) {
                pendingCrossfadeMs = null
                applyGains(gains, samples(ms).coerceAtLeast(1))
            }
        }
        for (i in 0 until frames) {
            var l = 0f
            var r = 0f
            for (j in voices.indices) {
                val v = voices[j]
                val a = sqrt(v.power.next().coerceAtLeast(0f)) * v.trim
                val b = v.balance.next()
                // Skip fully inaudible DSP; keep the source so unmute restores it.
                if (a == 0f) continue
                v.source.step()
                // Attenuate only the opposite channel; centre is transparent.
                l += v.source.left * a * (1f - maxOf(0f, b))
                r += v.source.right * a * (1f + minOf(0f, b))
            }
            // Equal power controls average level, but peaks can coincide. Apply one
            // reduction to both channels so a transient cannot shift the stereo image.
            toneFilter.process(l, r)
            val g = envelope.next() * master.next() * peakGain(toneFilter.left, toneFilter.right)
            out[2 * i] = toneFilter.left * g
            out[2 * i + 1] = toneFilter.right * g
        }
        // Sounds that have faded right out are let go.
        voices.removeAll { it.power.value == 0f && !it.power.isMoving && it.sound !in mix }
    }

    companion object {
        const val FADE_MS = 500
        const val CROSSFADE_MS = 1200
        const val VOLUME_RAMP_MS = 80
        const val LEVEL_RAMP_MS = 100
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
