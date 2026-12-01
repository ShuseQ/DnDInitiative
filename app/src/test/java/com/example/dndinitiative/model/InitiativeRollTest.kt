package com.example.dndinitiative.model

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InitiativeRollTest {

    @Test
    fun `d20 always stays between 1 and 20`() {
        val random = Random(2024)

        repeat(10_000) {
            val roll = rollD20(random)
            assertTrue("d20 was $roll", roll in D20_MIN..D20_MAX)
        }
    }

    @Test
    fun `initiative total adds dexterity modifier and other bonus`() {
        val roll = InitiativeRoll(d20 = 14, dexterityModifier = 2, otherBonus = 5)

        assertEquals(21, roll.total)
    }

    @Test
    fun `negative dexterity modifier reduces initiative`() {
        val roll = InitiativeRoll(d20 = 8, dexterityModifier = -2, otherBonus = 0)

        assertEquals(6, roll.total)
    }

    @Test
    fun `minimum and maximum result are calculated correctly`() {
        assertEquals(-4, InitiativeRoll(d20 = 1, dexterityModifier = -5, otherBonus = 0).total)
        assertEquals(26, InitiativeRoll(d20 = 20, dexterityModifier = 5, otherBonus = 1).total)
    }

    @Test
    fun `roll initiative uses bonuses with the rolled d20`() {
        val roll = rollInitiative(
            dexterityModifier = 3,
            otherBonus = -1,
            random = Random(77)
        )

        assertEquals(roll.d20 + 2, roll.total)
        assertTrue(roll.d20 in D20_MIN..D20_MAX)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `d20 below minimum is rejected`() {
        InitiativeRoll(d20 = 0, dexterityModifier = 0, otherBonus = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `d20 above maximum is rejected`() {
        InitiativeRoll(d20 = 21, dexterityModifier = 0, otherBonus = 0)
    }
}
