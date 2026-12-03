package com.example.dndinitiative.data

import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.Combatant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CombatStateJsonTest {

    @Test
    fun `round trip keeps hp ac and notes`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(
                    id = "a",
                    name = "Арториус",
                    initiative = 21,
                    dexterityModifier = 4,
                    otherBonus = 1,
                    hp = 32,
                    armorClass = 18,
                    notes = "Паладин"
                )
            ),
            currentIndex = 0,
            round = 2
        )

        val restored = CombatStateJson.fromJson(CombatStateJson.toJson(state))

        assertEquals(state, restored)
    }

    @Test
    fun `old state without profile fields restores empty profile`() {
        val raw = """
            {
              "round": 1,
              "currentIndex": 0,
              "combatants": [
                {
                  "id": "a",
                  "name": "Гоблин",
                  "initiative": 10,
                  "dexterityModifier": 2,
                  "otherBonus": 0,
                  "effects": []
                }
              ]
            }
        """.trimIndent()

        val restored = CombatStateJson.fromJson(raw)

        val combatant = restored!!.combatants.single()
        assertNull(combatant.hp)
        assertNull(combatant.armorClass)
        assertEquals("", combatant.notes)
    }

    @Test
    fun `invalid profile stats are normalized`() {
        val raw = """
            {
              "round": 1,
              "currentIndex": 0,
              "combatants": [
                {
                  "id": "a",
                  "name": "Гоблин",
                  "initiative": 10,
                  "hp": -3,
                  "armorClass": 99999,
                  "notes": "  метка  "
                }
              ]
            }
        """.trimIndent()

        val combatant = CombatStateJson.fromJson(raw)!!.combatants.single()

        assertEquals(0, combatant.hp)
        assertEquals(9_999, combatant.armorClass)
        assertEquals("метка", combatant.notes)
    }
}
