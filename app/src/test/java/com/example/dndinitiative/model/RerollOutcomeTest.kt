package com.example.dndinitiative.model

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RerollOutcomeTest {

    @Test
    fun `reroll all outcome uses each combatants bonuses`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(
                    id = "g",
                    name = "Гоблин",
                    initiative = 10,
                    dexterityModifier = 3,
                    otherBonus = 2
                ),
                Combatant(
                    id = "o",
                    name = "Орк",
                    initiative = 8,
                    dexterityModifier = -1,
                    otherBonus = 0
                ),
                Combatant(
                    id = "d",
                    name = "Дракон",
                    initiative = 15,
                    dexterityModifier = 0,
                    otherBonus = 5
                )
            ),
            currentIndex = 1,
            round = 2
        )

        val outcome = state.rerollAllWithOutcome(Random(7))

        assertEquals(3, outcome.rolls.size)
        assertEquals(
            outcome.state.combatants.map { it.id },
            outcome.rolls.map { it.combatantId }
        )
        outcome.rolls.forEach { combatantRoll ->
            val combatant = outcome.state.combatants
                .first { it.id == combatantRoll.combatantId }
            assertEquals(combatant.name, combatantRoll.combatantName)
            assertEquals(combatantRoll.roll.total, combatant.initiative)
            assertEquals(combatant.dexterityModifier, combatantRoll.roll.dexterityModifier)
            assertEquals(combatant.otherBonus, combatantRoll.roll.otherBonus)
        }

        val goblinRoll = outcome.rolls.first { it.combatantName == "Гоблин" }.roll
        assertEquals(3, goblinRoll.dexterityModifier)
        assertEquals(2, goblinRoll.otherBonus)
        assertEquals(goblinRoll.d20 + 5, goblinRoll.total)
        assertEquals(2, outcome.state.round)
        assertEquals("Орк", outcome.state.currentCombatant?.name)
    }

    @Test
    fun `single reroll outcome returns one formula`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(
                    id = "g",
                    name = "Гоблин",
                    initiative = 10,
                    dexterityModifier = 3,
                    otherBonus = 2
                ),
                Combatant(id = "o", name = "Орк", initiative = 8)
            )
        )

        val outcome = state.rerollCombatantWithOutcome("g", Random(3))

        assertEquals(1, outcome.rolls.size)
        val roll = outcome.rolls.single()
        assertEquals("g", roll.combatantId)
        assertEquals("Гоблин", roll.combatantName)
        assertEquals(3, roll.roll.dexterityModifier)
        assertEquals(2, roll.roll.otherBonus)
        assertEquals(
            roll.roll.total,
            outcome.state.combatants.first { it.id == "g" }.initiative
        )
    }

    @Test
    fun `missing combatant outcome is empty and state unchanged`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "g", name = "Гоблин", initiative = 10)
            )
        )

        val outcome = state.rerollCombatantWithOutcome("missing", Random(1))

        assertEquals(state, outcome.state)
        assertTrue(outcome.rolls.isEmpty())
    }

    @Test
    fun `empty reroll all outcome has no rolls`() {
        val outcome = CombatState().rerollAllWithOutcome(Random(1))

        assertEquals(CombatState(), outcome.state)
        assertTrue(outcome.rolls.isEmpty())
    }
}
