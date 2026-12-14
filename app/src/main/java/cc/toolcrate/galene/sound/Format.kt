package cc.toolcrate.galene.sound

/** 0:05, 12:30, 1:02:03: minutes and seconds, with hours only when needed. */
fun formatDuration(ms: Long): String {
    // Rounded up, so a timer reads 30:00 when set and 0:01 in its last second, never 0:00.
    val total = (ms.coerceAtLeast(0) + 999) / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/**
 * Whole minutes left, rounded up: 15 for a fresh 15 minute timer, 1 in its last minute. The
 * notification shows these, so it changes once a minute rather than every second.
 */
fun minutesLeft(ms: Long): Int = ((ms.coerceAtLeast(0) + 59_999) / 60_000).toInt()
