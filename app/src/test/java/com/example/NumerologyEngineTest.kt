package com.example

import com.example.domain.NumerologyEngine
import com.example.ui.RitualViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NumerologyEngineTest {

    @Test
    fun teslaKeys_369_reduceProperly() {
        val r369 = NumerologyEngine.analyzeText("369")
        assertEquals(9, r369.digitalRoot)
        assertTrue(r369.isTeslaKey)

        val rAbc = NumerologyEngine.analyzeText("ABC") // 1 + 2 + 3 = 6
        assertEquals(6, rAbc.digitalRoot)
        assertTrue(rAbc.isTeslaKey)
    }

    @Test
    fun doublingCircuit_repeats124875() {
        val steps = NumerologyEngine.vortexDoublingSequence(12)
        val expected = listOf(1, 2, 4, 8, 7, 5, 1, 2, 4, 8, 7, 5)
        assertEquals(expected, steps.map { it.digitalRoot })
    }

    @Test
    fun streakCalculation_handlesConsecutiveDays() {
        val completed = setOf("2026-11-28", "2026-11-29", "2026-11-30", "2026-11-20", "2026-11-21")
        val (current, best) = RitualViewModel.computeStreaks(completed, "2026-11-30")
        assertEquals(3, current)
        assertEquals(3, best)
    }
}
