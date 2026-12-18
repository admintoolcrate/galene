package cc.toolcrate.galene.playback

import android.content.res.AssetManager
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Process
import cc.toolcrate.galene.sound.Clip
import cc.toolcrate.galene.sound.ClipLibrary
import cc.toolcrate.galene.sound.Sound
import cc.toolcrate.galene.sound.joinDecodedLoop
import java.nio.ByteOrder
import java.util.concurrent.Executors

/**
 * Decodes the bundled recordings (`assets/sounds/`) on a background thread, the first time
 * each is wanted. Keep up to four decoded recordings, matching the maximum mix size.
 * This avoids evicting clips during preparation of a four-recording mix.
 */
class AssetClips(private val assets: AssetManager) : ClipLibrary {
    private val cache = LinkedHashMap<Sound, Clip>(4, 0.75f, true)
    private val worker = Executors.newSingleThreadExecutor { r ->
        Thread({ Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); r.run() }, "galene-decode")
    }

    @Synchronized
    override fun clip(sound: Sound): Clip {
        cache[sound]?.let { return it }
        val clip = Clip()
        cache[sound] = clip
        while (cache.size > KEEP) cache.remove(cache.keys.first())
        val file = sound.recording?.file
        worker.execute {
            val frames = runCatching { decode("sounds/$file") }.getOrNull()
            // A failed decode (a busy decoder, little memory) isn't kept: choosing the sound
            // again tries again. This time it stays silent rather than stopping the noise.
            if (frames == null) forget(sound, clip)
            clip.frames = frames ?: ShortArray(0)
        }
        return clip
    }

    @Synchronized
    private fun forget(sound: Sound, clip: Clip) {
        if (cache[sound] === clip) cache.remove(sound)
    }

    /** The whole file as interleaved stereo 16-bit frames, trailing padding trimmed. */
    private fun decode(path: String): ShortArray {
        val extractor = MediaExtractor()
        try {
            assets.openFd(path).use { fd -> extractor.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }
            extractor.selectTrack(0)
            val format = extractor.getTrackFormat(0)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else 0L
            check(format.getInteger(MediaFormat.KEY_SAMPLE_RATE) == 48_000) { "Unexpected recording rate" }
            check(channels in 1..2) { "Unexpected recording channels" }
            check(durationUs in 0..MAX_DURATION_US) { "Recording exceeds decode budget" }
            var out = ShortArray(((durationUs * 48_000 / 1_000_000) * 2 + 48_000).toInt().coerceIn(96_000, MAX_SAMPLES))
            var size = 0
            fun append(v: Short) {
                check(size < MAX_SAMPLES) { "Recording exceeds decode budget" }
                if (size == out.size) out = out.copyOf(minOf(MAX_SAMPLES, out.size * 3 / 2))
                out[size++] = v
            }
            val codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var idle = 0
                while (true) {
                    var progressed = false
                    if (!inputDone) {
                        val i = codec.dequeueInputBuffer(TIMEOUT_US)
                        if (i >= 0) {
                            progressed = true
                            val n = extractor.readSampleData(codec.getInputBuffer(i)!!, 0)
                            if (n < 0) {
                                codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(i, 0, n, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val o = codec.dequeueOutputBuffer(info, TIMEOUT_US)
                    if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        progressed = true
                        channels = codec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        check(channels in 1..2 && codec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) == 48_000)
                    } else if (o >= 0) {
                        progressed = true
                        val buf = codec.getOutputBuffer(o)!!
                        buf.position(info.offset); buf.limit(info.offset + info.size)
                        val s = buf.order(ByteOrder.nativeOrder()).asShortBuffer()
                        while (s.hasRemaining()) {
                            val l = s.get()
                            if (channels == 1) { append(l); append(l) } else {
                                append(l); append(s.get())
                                repeat(channels - 2) { if (s.hasRemaining()) s.get() }
                            }
                        }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                    }
                    idle = if (progressed) 0 else idle + 1
                    check(idle < 500) { "Audio decoder stopped making progress" }
                }
            } finally {
                runCatching { codec.stop() }
                codec.release()
            }
            // A decoder may pad the end with silence, which would be a gap at the loop point.
            while (size >= 2 && out[size - 1] == 0.toShort() && out[size - 2] == 0.toShort()) size -= 2
            return out.copyOf(joinDecodedLoop(out, size))
        } finally {
            extractor.release()
        }
    }

    private companion object {
        const val KEEP = 4
        const val MAX_DURATION_US = 120_000_000L
        const val MAX_SAMPLES = 120 * 48_000 * 2
        const val TIMEOUT_US = 10_000L
    }
}
