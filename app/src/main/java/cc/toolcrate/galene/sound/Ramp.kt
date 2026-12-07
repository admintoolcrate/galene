package cc.toolcrate.galene.sound

/**
 * A gain that moves in a straight line to a target over a number of samples. Every start,
 * pause, stop and colour change goes through one, so the sound never clicks.
 */
class Ramp(initial: Float = 0f) {
    var value: Float = initial
        private set
    var target: Float = initial
        private set
    private var step = 0f
    private var left = 0

    val isMoving: Boolean get() = left > 0

    fun moveTo(target: Float, samples: Int) {
        this.target = target
        if (samples <= 0) {
            value = target; left = 0; step = 0f
        } else {
            left = samples
            step = (target - value) / samples
        }
    }

    /** The gain for the next sample. */
    fun next(): Float {
        if (left > 0) {
            left--
            value = if (left == 0) target else value + step
        }
        return value
    }
}
