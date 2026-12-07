package cc.toolcrate.galene.sound

/**
 * The five colours of noise, in the order they're offered and cycled by next/previous.
 * [slopeDbPerOctave] is how the power changes with each doubling of pitch; the UI draws it
 * as a small slope beside the name so the choice never rests on colour or words alone.
 */
enum class NoiseColour(val key: String, val label: String, val description: String, val slopeDbPerOctave: Int) {
    White("white", "White noise", "Even at every pitch. A steady hiss, like static.", 0),
    Pink("pink", "Pink noise", "Softer at the top. Like steady rain or wind.", -3),
    Brown("brown", "Brown noise", "Deep and low. Like a far-off waterfall.", -6),
    Blue("blue", "Blue noise", "Brighter as it rises. An airy hiss.", 3),
    Violet("violet", "Violet noise", "The brightest. A fine, sharp hiss.", 6);

    fun next(): NoiseColour = entries[(ordinal + 1) % entries.size]
    fun previous(): NoiseColour = entries[(ordinal + entries.size - 1) % entries.size]

    companion object {
        val Default = Brown
        fun fromKey(key: String?): NoiseColour = entries.firstOrNull { it.key == key } ?: Default
    }
}
