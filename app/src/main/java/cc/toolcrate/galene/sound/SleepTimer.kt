package cc.toolcrate.galene.sound

/**
 * The sleep timer. It only counts down while the noise is playing: pausing holds it, and
 * resuming carries on from where it was. It can be set or changed at any time; a change
 * while playing starts the new length from now. Times are in milliseconds on a monotonic
 * clock the caller supplies, so this is pure and testable.
 */
class SleepTimer {
    /** The length chosen, in minutes; 0 means off. */
    var minutes: Int = 0
        private set

    private var leftMs: Long = 0
    private var endsAt: Long = 0
    private var running = false

    val isSet: Boolean get() = minutes > 0

    /** Choose a length (0 turns it off). Takes effect from [now]. */
    fun set(minutes: Int, now: Long) {
        this.minutes = minutes.takeIf { it in 0..MAX_MINUTES } ?: 0
        leftMs = this.minutes * 60_000L
        endsAt = now + leftMs
    }

    /** Playback started or resumed. */
    fun resume(now: Long) {
        if (running) return
        running = true
        endsAt = now + leftMs
    }

    /** Playback paused: hold what's left. */
    fun pause(now: Long) {
        if (!running) return
        leftMs = remaining(now)
        running = false
    }

    /** Playback stopped: next time it starts from the full length again. */
    fun reset() {
        running = false
        leftMs = minutes * 60_000L
    }

    fun remaining(now: Long): Long = when {
        !isSet -> 0
        running -> (endsAt - now).coerceAtLeast(0)
        else -> leftMs
    }

    companion object {
        const val MAX_MINUTES = 480
        const val DEFAULT_FADE_SECONDS = 20
        val FadeChoices = listOf(5, DEFAULT_FADE_SECONDS, 60, 180, 300)
        fun fadeSeconds(value: Int?): Int = value?.takeIf { it in FadeChoices } ?: DEFAULT_FADE_SECONDS
        val Choices = listOf(0, 15, 30, 45, 60, 90)
    }
}
