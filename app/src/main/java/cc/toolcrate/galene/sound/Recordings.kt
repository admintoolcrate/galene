package cc.toolcrate.galene.sound

import kotlin.random.Random

/**
 * A recording bundled in the app (never downloaded): its file under `assets/sounds/` and who
 * made it. Every one is CC0 (public domain) from Freesound; Galene credits them all the same.
 * `tools/prepare_recordings.py` cuts, cleans, levels and loops them.
 */
class Recording(val file: String, val title: String, val author: String, val url: String)

/**
 * A recording once decoded: 48 kHz stereo, interleaved 16-bit frames whose end runs straight
 * into their start. [frames] stays null while it's being decoded, and is empty if it couldn't be.
 */
class Clip {
    @Volatile var frames: ShortArray? = null
}

/** Hands out [Clip]s for recorded sounds, decoding them in the background as needed. */
fun interface ClipLibrary {
    fun clip(sound: Sound): Clip

    companion object {
        /** No recordings at all: recorded sounds stay silent (tests that don't need them). */
        val None = ClipLibrary { Clip().apply { frames = ShortArray(0) } }
    }
}

/**
 * Plays a [Clip] round and round, from a random point so it doesn't begin the same way each
 * time. Silent until the clip is decoded, then fades in over [fadeFrames].
 */
class LoopSource(
    private val clip: Clip,
    private val random: Random,
    private val fadeFrames: Int = 24_000,
) : Source {
    override var left = 0f
        private set
    override var right = 0f
        private set
    private var pos = -1
    private var faded = 0

    override fun step() {
        val f = clip.frames
        if (f == null || f.size < 2) { left = 0f; right = 0f; return }
        val n = f.size / 2
        if (pos < 0) pos = random.nextInt(n)
        val g = if (faded < fadeFrames) (++faded).toFloat() / fadeFrames else 1f
        left = f[2 * pos] * SCALE * g
        right = f[2 * pos + 1] * SCALE * g
        if (++pos >= n) pos = 0
    }

    private companion object { const val SCALE = 1f / 32768f }
}
