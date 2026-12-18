package cc.toolcrate.galene.sound

import java.io.File
import java.io.BufferedOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.random.Random
import org.junit.Test

/**
 * Opt-in offline audio export. FFmpeg provides the PCM input, then the actual Kotlin
 * LoopSource, seam repair, Mixer, trims, tone, master gain and peak control render the output.
 * This is not a test of Android's device codec or speakers.
 */
class PlaybackRenderTest {
    private val rate = 48_000
    @Test fun exportPlayback() {
        val inputs = File("build/audio-qa/input")
        if (System.getProperty("screenshots") != "true" || !inputs.isDirectory) return
        val out = File("build/audio-qa/render").apply { mkdirs() }
        val clips = Sound.recorded.associateWith { s ->
            val bytes = File(inputs, "${s.key}.pcm").readBytes()
            require(bytes.size % 4 == 0 && bytes.size >= rate * 4)
            val pcm = ShortArray(bytes.size / 2)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm)
            Clip().apply { frames = pcm.copyOf(joinDecodedLoop(pcm, pcm.size)) }
        }
        val library = ClipLibrary { checkNotNull(clips[it]) }
        fun render(name: String, mix: Mix, seconds: Int = 30, tone: Tone = Tone.Original, volume: Float = 1f, seed: Int = 317) {
            var voice = 0
            // Avoid artificial correlations between different voices in a preset.
            val m = Mixer(rate, mix, random = { Random(seed + 1009 * voice++) }, clips = library)
            m.setTone(tone, 0)
            m.setVolume(volume, 0)
            m.fadeTo(1f, 0)
            val buffer = FloatArray(9600)
            repeat(10) { m.render(buffer) } // settle for one second
            val bytes = ByteBuffer.allocate(buffer.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            BufferedOutputStream(File(out, "$name.f32").outputStream()).use { stream ->
                repeat(seconds * 10) {
                    m.render(buffer)
                    bytes.clear()
                    for (sample in buffer) {
                        check(sample.isFinite() && sample in -1f..1f) { "$name: invalid sample $sample" }
                        bytes.putFloat(sample)
                    }
                    stream.write(bytes.array())
                }
            }
        }
        Sound.entries.forEach { s ->
            val length = clips[s]?.frames?.size?.div(2 * rate) ?: 30
            render("solo-${s.key}", Mix.solo(s), maxOf(30, length + 1))
        }
        for (seed in listOf(5, 9, 17, 42, 913, 1729)) {
            render("wind-seed-$seed", Mix.solo(Sound.Wind), seed = seed)
        }
        Preset.ReadyMade.forEachIndexed { index, preset -> render("preset-$index", preset.mix) }
        Tone.entries.forEach { render("tone-${it.key}", Mix.solo(Sound.White), 15, it) }
        render("muted", Mix.solo(Sound.White).withMute(Sound.White, true), 5)
        render("balance-left", Mix.solo(Sound.White).withBalance(Sound.White, -100), 5)
        render("balance-right", Mix.solo(Sound.White).withBalance(Sound.White, 100), 5)
        render("half-volume", Mix.solo(Sound.White), 15, volume = 0.5f)
    }
}
