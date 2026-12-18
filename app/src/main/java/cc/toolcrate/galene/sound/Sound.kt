package cc.toolcrate.galene.sound

import kotlin.random.Random

/** The two kinds of sound: filtered noise, and everything else (nature and the like). */
enum class Category(val label: String) { Noise("Noise"), Nature("Nature") }

/** How the list of sounds is grouped on the home page, in this order. */
enum class Group(val label: String) {
    Noise("Noise"), Water("Water"), Weather("Weather"), Outdoors("Outdoors"), Indoors("Indoors"),
}

/**
 * Every sound Galene can play, in the order they're offered. Previous and next (in the
 * notification, on the lock screen, on headphones) move through the sounds of the same
 * category, so a sea stays nature and brown noise stays noise.
 *
 * Noise colours are filtered random numbers, and most nature sounds are random numbers shaped
 * into waves, drops, gusts and bubbles ([NatureSources]): those never loop. A few nature sounds
 * can't be made that way and are [recording]s, bundled in the app and looped without a seam.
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
    val recording: Recording? = null,
    /** Where it's listed: noise colours under Noise; nature sounds by what they are. */
    val group: Group = Group.Noise,
) {
    White("white", "White noise", "Even at every pitch. A steady hiss, like static.", Category.Noise, 0),
    Pink("pink", "Pink noise", "Softer at the top. Like steady rain or wind.", Category.Noise, -3),
    Brown("brown", "Brown noise", "Deep and low. Like a far-off waterfall.", Category.Noise, -6),
    Blue("blue", "Blue noise", "Brighter as it rises. An airy hiss.", Category.Noise, 3),
    Violet("violet", "Violet noise", "The brightest. A fine, sharp hiss.", Category.Noise, 6),

    Sea("sea", "Sea", "Slow waves on a shore, never twice the same.", Category.Nature, group = Group.Water),
    Rain("rain", "Rain", "Steady rain, close by.", Category.Nature, group = Group.Water),
    Wind("wind", "Wind", "Wind that rises and falls.", Category.Nature, group = Group.Weather),
    Brook(
        "brook", "Brook", "A small stream running over stones.", Category.Nature,
        recording = Recording("brook.ogg", "Murmuring Stream", "borralbi", "https://freesound.org/s/337614/"), group = Group.Water,
    ),
    Birds(
        "birds", "Birds", "Birdsong at dawn, near and far.", Category.Nature,
        recording = Recording("birds.ogg", "Dawn Chorus Birdsong", "squashy555", "https://freesound.org/s/573080/"), group = Group.Outdoors,
    ),
    Crickets(
        "crickets", "Crickets", "Crickets on a warm night.", Category.Nature,
        recording = Recording("crickets.ogg", "Crickets At Night", "Defelozedd94", "https://freesound.org/s/522299/"), group = Group.Outdoors,
    ),
    Fire(
        "fire", "Fire", "A wood fire crackling in the hearth.", Category.Nature,
        recording = Recording("fire.ogg", "fireplace", "martats", "https://freesound.org/s/138018/"), group = Group.Indoors,
    ),
    Bubbles("bubbles", "Bubbles", "Small bubbles rising through water.", Category.Nature, group = Group.Water),
    Waterfall("waterfall", "Waterfall", "A deep roar of falling water, and its spray.", Category.Nature, group = Group.Water),
    Thunder("thunder", "Thunder", "A storm far off: slow rolls over steady rain.", Category.Nature, group = Group.Weather),
    Chimes("chimes", "Wind chimes", "Soft metal chimes in a light breeze.", Category.Nature, group = Group.Outdoors),
    Leaves("leaves", "Leaves", "A breeze stirring the treetops.", Category.Nature, group = Group.Outdoors),
    Train("train", "Night train", "A low carriage rumble and the rhythm of the rails.", Category.Nature, group = Group.Indoors),
    Fan("fan", "Fan", "A steady fan: a rush of air and a soft whir.", Category.Nature, group = Group.Indoors);

    private val siblings: List<Sound> get() = entries.filter { it.category == category }

    fun next(): Sound = siblings.let { it[(it.indexOf(this) + 1) % it.size] }
    fun previous(): Sound = siblings.let { it[(it.indexOf(this) + it.size - 1) % it.size] }

    /** The colour's own name ("Brown" for brown noise); a nature sound's name as it is. */
    val shortName: String get() = label.removeSuffix(" noise")

    /**
     * Tuning along the colour scale (the sea line): [brighter] moves towards violet, [deeper]
     * towards brown, one colour at a time, and stops at the ends. A nature sound has no place on
     * the scale, so tuning from it starts at white, the middle.
     */
    fun brighter(): Sound = tuned(-1)
    fun deeper(): Sound = tuned(+1)

    private fun tuned(step: Int): Sound {
        val i = Scale.indexOf(this)
        if (i < 0) return White
        return Scale[(i + step).coerceIn(0, Scale.lastIndex)]
    }

    /** A fresh, endless source of this sound. Recordings come from [clips], at 48 kHz. */
    fun source(sampleRate: Int, random: Random = Random.Default, clips: ClipLibrary = ClipLibrary.None): Source = when {
        recording != null -> LoopSource(clips.clip(this), random, fadeFrames = sampleRate / 2, softenBirds = this == Birds)
        category == Category.Noise -> NoiseSource(this, random)
        else -> NatureSources.create(this, sampleRate, random)
    }

    companion object {
        val Default = Brown
        /** The noise colours from brightest to deepest, as the colour scale shows them. */
        val Scale = listOf(Violet, Blue, White, Pink, Brown)
        fun fromKey(key: String?): Sound = when (key) {
            "stream" -> Bubbles // its old name
            else -> entries.firstOrNull { it.key == key } ?: Default
        }
        /** Bundled recordings, for the credits. */
        val recorded: List<Sound> get() = entries.filter { it.recording != null }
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
