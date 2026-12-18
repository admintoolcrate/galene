package cc.toolcrate.galene.sound

import kotlin.math.pow

/**
 * Fixed per-source trim, after synthesis/decoding and before the layer gain.
 * Derived from EBU R 128 measurements of 30-second synths and the full bundled recordings
 * (tools/audio-audition.md). Target -17.5 LUFS for the louder sounds, attenuation only.
 * Do not boost quiet sounds or dynamically compress away their natural dynamics.
 * Sea, rain, wind and waterfall were retuned after that measurement; leave them untouched
 * until their new output has been measured. Recheck whenever a source or asset changes.
 */
internal object Loudness {
    fun trimDb(sound: Sound): Float = when (sound) {
        Sound.White -> -6.6f
        Sound.Blue, Sound.Violet -> -6.8f
        Sound.Pink -> -3.1f
        Sound.Brown -> -1.9f
        Sound.Birds -> -6.4f
        Sound.Crickets -> -5.2f
        Sound.Fire -> -4.9f
        Sound.Brook, Sound.Chimes -> -4.1f
        Sound.Leaves -> -3.6f
        Sound.Train -> -1.4f
        Sound.Bubbles -> -0.4f
        Sound.Fan, Sound.Thunder, Sound.Sea, Sound.Rain, Sound.Wind, Sound.Waterfall -> 0f
    }

    fun gain(sound: Sound): Float = 10f.pow(trimDb(sound) / 20f)
}
