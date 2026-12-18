package cc.toolcrate.galene.sound

import kotlin.math.pow

/**
 * Fixed per-source trim, after synthesis/decoding and before the layer gain.
 * Derived from EBU R 128 measurements of 30-second synths and the full bundled recordings
 * (tools/audio-audition.md). Target -17.5 LUFS for the louder sounds, attenuation only.
 * Do not boost quiet sounds or dynamically compress away their natural dynamics.
 * Birds use a fixed treble-relief filter before trim (-14.3 LUFS measured after EQ).
 * Updated after the #39 audit of the retuned water/wind sources. Recheck whenever
 * a source or asset changes.
 */
internal object Loudness {
    fun trimDb(sound: Sound): Float {
        // The field-recording audition is mastered separately; do not apply the
        // procedural wind correction to the recorded sound.
        if (sound == Sound.Wind && sound.recording != null) return 0f
        return when (sound) {
            Sound.White -> -6.6f
            Sound.Blue, Sound.Violet -> -6.8f
            Sound.Pink -> -3.1f
            Sound.Brown -> -1.9f
            Sound.Birds -> -3.2f
            Sound.Crickets -> -5.2f
            Sound.Fire -> -4.9f
            Sound.Brook, Sound.Chimes -> -4.1f
            Sound.Leaves -> -3.6f
            Sound.Train -> -1.4f
            Sound.Bubbles -> -0.4f
            Sound.Rain -> -1.1f
            Sound.Sea -> -0.6f
            Sound.Waterfall -> -0.5f
            Sound.Wind -> -4.5f
            Sound.Fan, Sound.Thunder -> 0f
        }
    }

    fun gain(sound: Sound): Float = 10f.pow(trimDb(sound) / 20f)
}
