package cc.toolcrate.galene.sound

/**
 * A gain that moves in a straight line to a target over a number of samples. Every start,
 * pause, stop and sound change goes through one, so the sound never clicks.
 */
class Ramp(initial: Float = 0f) {
    var value: Float = initial
        private set
    var target: Float = initial
        private set
    // Compute from the endpoint. Adding a Float step 960,000 times drifts enough
    // to leave a jump at the end of a 20-second fade.
    private var step = 0.0
    private var left = 0

    val isMoving: Boolean get() = left > 0

    fun moveTo(target: Float, samples: Int) {
        this.target = target
        if (samples <= 0) {
            value = target; left = 0; step = 0.0
        } else {
            left = samples
            step = (target.toDouble() - value) / samples
        }
    }

    /** The gain for the next sample. */
    fun next(): Float {
        if (left > 0) {
            left--
            value = (target - left * step).toFloat()
        }
        return value
    }
}
