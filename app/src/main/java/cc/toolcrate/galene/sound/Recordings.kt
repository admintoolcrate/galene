package cc.toolcrate.galene.sound

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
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
    private val softenBirds: Boolean = false,
) : Source {
    override var left = 0f
        private set
    override var right = 0f
        private set
    private var pos = -1
    private var faded = 0
    private val softL = if (softenBirds) OnePole(48_000, 2600f) else null
    private val softR = if (softenBirds) OnePole(48_000, 2600f) else null

    /** Pending decode, not a deliberately silent or failed clip. */
    internal val isLoading: Boolean get() = clip.frames == null

    override fun step() {
        val f = clip.frames
        if (f == null || f.size < 2) { left = 0f; right = 0f; return }
        val n = f.size / 2
        if (pos < 0) pos = random.nextInt(n)
        val g = if (faded < fadeFrames) (++faded).toFloat() / fadeFrames else 1f
        val l = f[2 * pos] * SCALE * g
        val r = f[2 * pos + 1] * SCALE * g
        // Gentle fixed treble relief on the dawn chorus only. No stereo crossfeed.
        left = softL?.let { 0.35f * l + 0.65f * it.process(l) } ?: l
        right = softR?.let { 0.35f * r + 0.65f * it.process(r) } ?: r
        if (++pos >= n) pos = 0
    }

    private companion object { const val SCALE = 1f / 32768f }
}

/**
 * Codec delay and padding can leave a step even in a file looped before encoding.
 * On the decoder worker, overlap the last 50 ms into the first at equal power.
 * The wrap then joins two adjacent samples from the original tail. Return the
 * usable interleaved sample count so the overlapped tail is never played twice.
 */
internal fun joinDecodedLoop(pcm: ShortArray, size: Int): Int {
    val frames = 2_400 // 48 kHz stereo
    val end = size - 2 * frames
    if (end < 2 * frames) return size
    for (i in 0 until frames) {
        val angle = i * (PI / 2) / (frames - 1)
        val head = sin(angle)
        val tail = cos(angle)
        val j = 2 * i
        val l = (pcm[j] * head + pcm[end + j] * tail).toFloat()
        val r = (pcm[j + 1] * head + pcm[end + j + 1] * tail).toFloat()
        val gain = 32767f / maxOf(32767f, abs(l), abs(r))
        pcm[j] = (l * gain).roundToInt().toShort()
        pcm[j + 1] = (r * gain).roundToInt().toShort()
    }
    return end
}
