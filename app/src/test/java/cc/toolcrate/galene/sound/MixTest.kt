package cc.toolcrate.galene.sound

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MixTest {
    private val brown = Mix.solo(Sound.Brown)

    @Test fun soloIsOneSoundAtFull() {
        assertEquals(listOf(Layer(Sound.Brown, 100)), brown.layers)
        assertEquals(Sound.Brown, brown.lead)
        assertEquals("Brown noise", brown.name)
        assertEquals("Brown", brown.shortName)
        assertEquals(1f, brown.gains()[Sound.Brown])
    }

    @Test fun addAndRemove() {
        val m = brown.with(Sound.Rain)
        assertEquals(listOf(Sound.Brown, Sound.Rain), m.sounds)
        assertEquals(Mix.ADDED, m.level(Sound.Rain))
        assertEquals("Brown + Rain", m.name)
        assertEquals(m, m.with(Sound.Rain)) // already in
        assertEquals(brown, m.without(Sound.Rain))
        assertEquals(brown, brown.without(Sound.Brown)) // never empty
        assertEquals(m, brown.toggled(Sound.Rain))
        assertEquals(brown, m.toggled(Sound.Rain))
    }

    @Test fun atMostFour() {
        val full = brown.with(Sound.Rain).with(Sound.Fire).with(Sound.Birds)
        assertTrue(full.isFull)
        assertEquals(full, full.with(Sound.Sea))
    }

    @Test fun theMixIsAsLoudAsOneSound() {
        for (m in listOf(brown.with(Sound.Rain), brown.with(Sound.Rain, 100).with(Sound.Fire, 100), brown.withLevel(Sound.Brown, 40))) {
            val power = m.gains().values.sumOf { (it * it).toDouble() }
            val expected = minOf(1.0, m.layers.sumOf { (it.level / 100.0) * (it.level / 100.0) })
            assertTrue("$m: $power", abs(power - expected) < 1e-4)
        }
        // A quiet second sound doesn't push the first down.
        assertEquals(1f, brown.with(Sound.Rain, 0).gains()[Sound.Brown])
    }

    @Test fun theColourIsTuned() {
        val m = brown.with(Sound.Rain)
        assertEquals(Sound.Brown, m.colour)
        assertEquals(listOf(Sound.Pink, Sound.Rain), m.withColour(Sound.Pink).sounds)
        assertEquals(100, m.withColour(Sound.Pink).level(Sound.Pink))
        // No colour: a solo nature sound becomes the colour; a nature mix gains one.
        assertEquals(Mix.solo(Sound.White), Mix.solo(Sound.Sea).withColour(Sound.White))
        assertEquals(listOf(Sound.Sea, Sound.Rain, Sound.White), Mix.solo(Sound.Sea).with(Sound.Rain).withColour(Sound.White).sounds)
        // Two colours: the first is tuned, and never into the second.
        val two = brown.with(Sound.Pink)
        assertEquals(listOf(Sound.Pink), two.withColour(Sound.Pink).sounds)
    }

    @Test fun muteAndBalanceRoundTripWithoutChangingLegacyEncoding() {
        val m = brown.with(Sound.Rain, 40).withMute(Sound.Rain, true).withBalance(Sound.Brown, -70)
        assertEquals("brown:100:0:-70,rain:40:1:0", m.encode())
        assertEquals(m, Mix.decode(m.encode()))
        assertEquals("brown:100,rain:60", brown.with(Sound.Rain).encode())
        assertEquals(40, m.level(Sound.Rain))
        assertEquals(0f, m.gains()[Sound.Rain]!!, 0f)
        assertEquals(1f, m.gains()[Sound.Brown]!!, 0f)
        assertEquals(100, Mix.decode("rain:20:1:999")!!.layers.first().balance)
        assertEquals(m, Preset.decode(Preset.encode(listOf(Preset("Evening", m)))).first().mix)
    }

    @Test fun soloOverridesMuteWithoutAlteringSavedMix() {
        val m = brown.with(Sound.Rain, 60).withMute(Sound.Rain, true)
        val solo = m.audition(Sound.Rain)
        assertEquals(0f, solo.gains()[Sound.Brown]!!, 0f)
        assertEquals(0.6f, solo.gains()[Sound.Rain]!!, 1e-6f)
        assertTrue(m.layers.last().muted)
        assertEquals(m, m.audition(null))
    }

    @Test fun savesAndReads() {
        val m = brown.with(Sound.Rain, 35).with(Sound.Fire)
        assertEquals(m, Mix.decode(m.encode()))
        assertEquals(Mix.solo(Sound.Bubbles), Mix.decode("stream:100"))
        assertEquals(Mix.solo(Sound.Sea), Mix.decode("gold:50,sea:100,sea:20"))
        assertNull(Mix.decode(""))
        assertNull(Mix.decode("gold"))
        assertEquals(100, Mix.decode("rain:400")!!.level(Sound.Rain))
    }

    @Test fun presetsSaveAndRead() {
        val presets = listOf(Preset("Night", brown.with(Sound.Rain)), Preset("Desk\tday\n", Mix.solo(Sound.Pink)))
        val back = Preset.decode(Preset.encode(presets))
        assertEquals(listOf("Night", "Desk day"), back.map { it.name })
        assertEquals(presets.map { it.mix }, back.map { it.mix })
        assertEquals(emptyList<Preset>(), Preset.decode(null))
        assertEquals(emptyList<Preset>(), Preset.decode("\tbrown:100\nonly a name"))
    }

    @Test fun readyMadeMixesAreSoundAndPlain() {
        val names = Preset.ReadyMade.map { it.name }
        assertEquals(names.size, names.toSet().size)
        assertTrue("Fussy baby" in names)
        for (p in Preset.ReadyMade) {
            assertTrue(p.readyMade && p.line.isNotBlank() && p.mix.layers.size <= Mix.MAX)
            // Say what's in it, not what it does for you (CLAUDE.md: no health claims).
            for (word in listOf("sleep better", "calm", "sooth", "cure", "treat", "!")) {
                assertTrue("${p.name}: \"$word\"", word !in p.line.lowercase())
            }
            // No two ready-made mixes are the same.
            assertEquals(1, Preset.ReadyMade.count { it.mix == p.mix })
        }
    }
}
