package cc.toolcrate.galene.sound

import kotlin.math.sqrt

/** One sound in a [Mix], at [level] 0..100 of its full loudness. */
data class Layer(val sound: Sound, val level: Int = Mix.FULL)

/**
 * What plays: one sound alone, or up to [MAX] at once, noise colours and nature together, each
 * at its own level. Never empty and never the same sound twice. The first layer is the lead:
 * it names the mix where one name has to do (the widget, the lock screen).
 */
class Mix private constructor(val layers: List<Layer>) {
    val lead: Sound get() = layers.first().sound
    val sounds: List<Sound> get() = layers.map { it.sound }
    val isSolo: Boolean get() = layers.size == 1
    val isFull: Boolean get() = layers.size >= MAX

    operator fun contains(sound: Sound): Boolean = layers.any { it.sound == sound }
    fun level(sound: Sound): Int? = layers.firstOrNull { it.sound == sound }?.level

    /** The first noise colour in the mix: the one the sea line and the colour scale tune. */
    val colour: Sound? get() = sounds.firstOrNull { it.category == Category.Noise }

    /** [sound] added at [level], or left as it is when it's already in or the mix is full. */
    fun with(sound: Sound, level: Int = ADDED): Mix =
        if (sound in this || isFull) this else Mix(layers + Layer(sound, level.coerceIn(0, FULL)))

    /** [sound] taken out; the last sound stays (a mix is never empty). */
    fun without(sound: Sound): Mix =
        if (sound !in this || isSolo) this else Mix(layers.filterNot { it.sound == sound })

    /** In if it was out, out if it was in. */
    fun toggled(sound: Sound): Mix = if (sound in this) without(sound) else with(sound)

    fun withLevel(sound: Sound, level: Int): Mix =
        Mix(layers.map { if (it.sound == sound) it.copy(level = level.coerceIn(0, FULL)) else it })

    /**
     * The colour set to [colour]: the mix's colour replaced at the same level, or, with no colour
     * in the mix, [colour] added. A solo nature sound becomes [colour] alone, as before mixing.
     */
    fun withColour(colour: Sound): Mix {
        require(colour.category == Category.Noise)
        val old = this.colour
        return when {
            old == colour -> this
            old != null -> Mix(layers.filterNot { it.sound == colour }.map { if (it.sound == old) it.copy(sound = colour) else it })
            isSolo -> solo(colour)
            else -> with(colour)
        }
    }

    /**
     * Each sound's gain, so the whole mix is about as loud as one sound at full: levels add by
     * power (unrelated sounds), and when the sum passes one sound's power, all come down together.
     */
    fun gains(): Map<Sound, Float> {
        val power = layers.sumOf { (it.level / 100.0) * (it.level / 100.0) }
        val scale = 1.0 / sqrt(maxOf(1.0, power))
        return layers.associate { it.sound to (it.level / 100.0 * scale).toFloat() }
    }

    /** "Brown noise" alone; together "Brown + Rain", "Brown + Rain + Fire". */
    val name: String get() = if (isSolo) lead.label else shortName

    /** "Brown", "Brown + Rain": for the home page's big name. */
    val shortName: String get() = layers.joinToString(" + ") { it.sound.shortName }

    /** For saving: "brown:100,rain:60". */
    fun encode(): String = layers.joinToString(",") { "${it.sound.key}:${it.level}" }

    override fun equals(other: Any?): Boolean = other is Mix && other.layers == layers
    override fun hashCode(): Int = layers.hashCode()
    override fun toString(): String = "Mix(${encode()})"

    companion object {
        const val MAX = 4
        const val FULL = 100
        /** A sound added to a mix comes in under the others, not over them. */
        const val ADDED = 60

        fun solo(sound: Sound): Mix = Mix(listOf(Layer(sound, FULL)))

        fun of(vararg layers: Layer): Mix = requireNotNull(of(layers.toList()))

        /** Duplicates dropped, at most [MAX], levels kept in 0..100; null if nothing is left. */
        fun of(layers: List<Layer>): Mix? {
            val clean = layers.distinctBy { it.sound }.take(MAX).map { it.copy(level = it.level.coerceIn(0, FULL)) }
            return if (clean.isEmpty()) null else Mix(clean)
        }

        /** From [encode]'s text; null for nothing usable (unknown sounds are skipped). */
        fun decode(text: String?): Mix? {
            if (text.isNullOrBlank()) return null
            val layers = text.split(',').mapNotNull { part ->
                val (key, level) = part.split(':').let { it.getOrNull(0) to it.getOrNull(1)?.toIntOrNull() }
                val sound = Sound.entries.firstOrNull { it.key == key } ?: (if (key == "stream") Sound.Bubbles else null)
                sound?.let { Layer(it, level ?: FULL) }
            }
            return of(layers)
        }
    }
}

/** A mix kept under a name the person chose. */
data class Preset(val name: String, val mix: Mix) {
    companion object {
        const val MAX = 12
        const val NAME_LENGTH = 32

        /** Names are one short line: no tabs or line breaks (they separate presets when saved). */
        fun cleanName(name: String): String =
            name.replace(Regex("[\\t\\r\\n]+"), " ").trim().take(NAME_LENGTH)

        /** One preset a line: name, a tab, the mix. */
        fun encode(presets: List<Preset>): String =
            presets.joinToString("\n") { "${cleanName(it.name)}\t${it.mix.encode()}" }

        fun decode(text: String?): List<Preset> =
            text.orEmpty().lines().mapNotNull { line ->
                val tab = line.indexOf('\t')
                if (tab <= 0) return@mapNotNull null
                val name = cleanName(line.substring(0, tab))
                val mix = Mix.decode(line.substring(tab + 1)) ?: return@mapNotNull null
                if (name.isEmpty()) null else Preset(name, mix)
            }.distinctBy { it.name }.take(MAX)
    }
}
