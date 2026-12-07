package cc.toolcrate.galene.sound

/** Milliseconds on a monotonic clock (SystemClock.elapsedRealtime on a phone). */
fun interface Ticker {
    fun now(): Long
}
