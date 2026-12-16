package cc.toolcrate.galene.ui.home

import cc.toolcrate.galene.sound.Sound
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The sea line's shape: brown rolls, white shivers, and each nature sound has its own. */
class HorizonShapeTest {
    /** How much the line turns: the mean size of its steps across the screen. */
    private fun roughness(s: Sound) = horizon(s, 3f, 400).let { p -> (1 until p.size).map { abs(p[it] - p[it - 1]) }.average() }

    @Test fun staysInRange() {
        for (s in Sound.entries) for (t in listOf(0f, 1.7f, 40f)) for (v in horizon(s, t)) {
            assertTrue("$s at $t: $v", v in -1f..1f)
        }
    }

    @Test fun brownRollsAndVioletShivers() {
        val r = Sound.Scale.map(::roughness) // violet .. brown
        for (i in 1 until r.size) assertTrue("${Sound.Scale[i]} should be smoother than ${Sound.Scale[i - 1]}: $r", r[i] < r[i - 1])
    }

    /** No line turns sharply: the owner found the fine ones jagged. A step is a 240th of the screen. */
    @Test fun everyLineIsSmooth() {
        for (s in Sound.entries) for (t in listOf(0f, 1.7f, 40f)) {
            val p = horizon(s, t)
            val bend = (2 until p.size).maxOf { abs(p[it] - 2 * p[it - 1] + p[it - 2]) }
            assertTrue("$s at $t bends by $bend in one step", bend < 0.03f)
        }
    }

    @Test fun itMovesWithTime() {
        for (s in Sound.entries) {
            val a = horizon(s, 0f)
            val b = horizon(s, 2f)
            assertTrue("$s doesn't move", a.indices.any { abs(a[it] - b[it]) > 0.01f })
        }
    }

    @Test fun theSameMomentDrawsTheSameLine() {
        val a = horizon(Sound.Sea, 5f)
        val b = horizon(Sound.Sea, 5f)
        for (i in a.indices) assertEquals(a[i], b[i], 0f)
    }

    /** Drops and calls stay apart: run together, rain was once a flat line. */
    @Test fun rainAndBirdsAreNotFlat() {
        for (s in listOf(Sound.Rain, Sound.Birds)) {
            val p = horizon(s, 1f)
            val level = p.count { abs(it) < 0.05f }
            assertTrue("$s: $level of ${p.size} level", level > p.size / 3 && level < p.size)
        }
    }

    @Test fun natureShapesDiffer() {
        val nature = Sound.entries.filter { it.slopeDbPerOctave == null }
        for (x in nature) for (y in nature) if (x != y) {
            val a = horizon(x, 1f); val b = horizon(y, 1f)
            assertTrue("$x and $y look the same", a.indices.any { abs(a[it] - b[it]) > 0.05f })
        }
    }
}
