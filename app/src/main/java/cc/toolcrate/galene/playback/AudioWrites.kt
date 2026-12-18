package cc.toolcrate.galene.playback

/**
 * AudioTrack's blocking write may still be short. Do not silently drop its unwritten
 * tail or spin forever on a track returning zero. The caller handles route recovery.
 */
internal fun writeAllSamples(size: Int, write: (offset: Int, count: Int) -> Int): Boolean {
    var offset = 0
    var idle = 0
    while (offset < size) {
        val count = write(offset, size - offset)
        if (count < 0 || count > size - offset) return false
        if (count == 0) {
            if (++idle >= 3) return false
        } else {
            offset += count
            idle = 0
        }
    }
    return true
}
