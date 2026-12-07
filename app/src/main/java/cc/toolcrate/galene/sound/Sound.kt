package cc.toolcrate.galene.sound

import kotlin.random.Random

/** The two kinds of sound, shown as the two tabs on the home screen. */
enum class Category(val label: String) { Noise("Noise"), Nature("Nature") }

/**
 * Every sound Galene can play, in the order they're offered. Previous and next (in the
 * notification, on the lock screen, on headphones) move through the sounds of the same
 * category, so a sea stays nature and brown noise stays noise.
 *
 * Nothing here is a recording: noise colours are filtered random numbers, and the nature
 * sounds are random numbers shaped into waves, drops, gusts, ripples and crackles
 * ([NatureSources]). So none of them ever loops.
 *
 * [slopeDbPerOctave] is set for noise colours only: how their power changes with each
 * doubling of pitch, drawn as a small slope beside the name.
 */
enum class Sound(
    val key: String,
    val label: String,
    val description: String,
    val category: Category,
    val slopeDbPerOctave: Int? = null,
) {
    White("white", "White noise", "Even at every pitch. A steady hiss, like static.", Category.Noise, 0),
    Pink("pink", "Pink noise", "Softer at the top. Like steady rain or wind.", Category.Noise, -3),
    Brown("brown", "Brown noise", "Deep and low. Like a far-off waterfall.", Category.Noise, -6),
    Blue("blue", "Blue noise", "Brighter as it rises. An airy hiss.", Category.Noise, 3),
    Violet("violet", "Violet noise", "The brightest. A fine, sharp hiss.", Category.Noise, 6),

    Sea("sea", "Sea", "Slow waves on a shore, never twice the same.", Category.Nature),
    Rain("rain", "Rain", "Steady rain, close by.", Category.Nature),
    Wind("wind", "Wind", "Wind that rises and falls.", Category.Nature),
    Stream("stream", "Stream", "Water running over stones.", Category.Nature),
    Fire("fire", "Fire", "A low fire, crackling now and then.", Category.Nature);

    private val siblings: List<Sound> get() = entries.filter { it.category == category }

    fun next(): Sound = siblings.let { it[(it.indexOf(this) + 1) % it.size] }
    fun previous(): Sound = siblings.let { it[(it.indexOf(this) + it.size - 1) % it.size] }

    /** A fresh, endless source of this sound. */
    fun source(sampleRate: Int, random: Random = Random.Default): Source = when (category) {
        Category.Noise -> NoiseSource(this, random)
        Category.Nature -> NatureSources.create(this, sampleRate, random)
    }

    companion object {
        val Default = Brown
        fun fromKey(key: String?): Sound = entries.firstOrNull { it.key == key } ?: Default
        fun of(category: Category): List<Sound> = entries.filter { it.category == category }
    }
}

/**
 * An endless stereo stream, roughly in -1..1, at about [NoiseSource.TARGET_RMS] per channel.
 * Call [step] for each frame, then read [left] and [right].
 */
interface Source {
    fun step()
    val left: Float
    val right: Float
}

/** One frame, both channels averaged: for tests and measurements. */
fun Source.nextMono(): Float {
    step()
    return (left + right) * 0.5f
}
