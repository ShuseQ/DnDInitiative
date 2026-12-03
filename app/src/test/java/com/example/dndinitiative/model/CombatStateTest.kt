package com.example.dndinitiative.model

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CombatStateTest {

    private fun stateWith(vararg pairs: Pair<String, Int>): CombatState =
        pairs.fold(CombatState()) { state, (name, initiative) ->
            state.addCombatant(name, initiative)
        }

    @Test
    fun `combatants are sorted from highest initiative to lowest`() {
        val state = stateWith("Гром" to 14, "Арториус" to 21, "Лираэль" to 17)

        assertEquals(
            listOf("Арториус", "Лираэль", "Гром"),
            state.combatants.map { it.name }
        )
    }

    @Test
    fun `combatant with the highest initiative is highlighted initially`() {
        val state = stateWith("Гром" to 14, "Арториус" to 21)

        assertEquals("Арториус", state.currentCombatant?.name)
        assertEquals(1, state.round)
        assertEquals(1, state.turnNumber)
    }

    @Test
    fun `adding a faster combatant during setup highlights the newcomer`() {
        val state = stateWith("Арториус" to 10).addCombatant("Лираэль", 20)

        assertEquals("Лираэль", state.currentCombatant?.name)
        assertEquals(0, state.currentIndex)
    }

    @Test
    fun `next turn moves down the initiative order`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17, "Гром" to 14)

        val afterFirst = state.nextTurn()
        assertEquals("Лираэль", afterFirst.currentCombatant?.name)
        assertEquals(2, afterFirst.turnNumber)
        assertFalse(afterFirst.isLastTurn)

        val afterSecond = afterFirst.nextTurn()
        assertEquals("Гром", afterSecond.currentCombatant?.name)
        assertTrue(afterSecond.isLastTurn)
    }

    @Test
    fun `next round starts after the last combatant`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17)
            .nextTurn()
            .nextTurn()

        assertEquals(2, state.round)
        assertEquals("Арториус", state.currentCombatant?.name)
        assertEquals(1, state.turnNumber)
        assertFalse(state.isLastTurn)
    }

    @Test
    fun `single combatant immediately switches to the next round`() {
        val state = stateWith("Арториус" to 21)

        assertTrue(state.isLastTurn)

        val nextRound = state.nextTurn()
        assertEquals(2, nextRound.round)
        assertEquals(1, nextRound.turnNumber)
    }

    @Test
    fun `adding a faster combatant mid-combat keeps the current turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17).nextTurn()

        assertEquals("Лираэль", state.currentCombatant?.name)

        val updated = state.addCombatant("Дракон", 30)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(listOf("Дракон", "Арториус", "Лираэль"), updated.combatants.map { it.name })
    }

    @Test
    fun `adding a faster combatant at the start of a later round keeps the current turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17)
            .nextTurn()
            .nextTurn()

        assertEquals(2, state.round)
        assertEquals("Арториус", state.currentCombatant?.name)

        val updated = state.addCombatant("Дракон", 30)
        assertEquals("Арториус", updated.currentCombatant?.name)
    }

    @Test
    fun `equal initiative keeps insertion order`() {
        val state = stateWith("Первый" to 12, "Второй" to 12, "Третий" to 12)

        assertEquals(
            listOf("Первый", "Второй", "Третий"),
            state.combatants.map { it.name }
        )
    }

    @Test
    fun `removing the current combatant passes the turn to the next one`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17, "Гром" to 14)
        val removedId = state.currentCombatant!!.id

        val updated = state.removeCombatant(removedId)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(2, updated.combatants.size)
    }

    @Test
    fun `removing a non-current combatant keeps the current turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17, "Гром" to 14).nextTurn()
        val arthurId = state.combatants.first { it.name == "Арториус" }.id

        val updated = state.removeCombatant(arthurId)
        assertEquals("Лираэль", updated.currentCombatant?.name)
    }

    @Test
    fun `removing the current last combatant keeps a valid current index`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17, "Гром" to 14)
            .nextTurn()
            .nextTurn()

        assertEquals("Гром", state.currentCombatant?.name)

        val updated = state.removeCombatant(state.currentCombatant!!.id)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(updated.combatants.lastIndex, updated.currentIndex)
    }

    @Test
    fun `removing the last combatant resets the encounter`() {
        val state = stateWith("Арториус" to 21).nextTurn()
        assertEquals(2, state.round)

        val updated = state.removeCombatant(state.combatants.single().id)
        assertEquals(CombatState(), updated)
    }

    @Test
    fun `next turn on an empty state does nothing`() {
        assertEquals(CombatState(), CombatState().nextTurn())
    }

    @Test
    fun `bulk add sorts all newcomers by initiative`() {
        val state = CombatState().addCombatants(
            listOf(
                Combatant(name = "Гоблин 1", initiative = 8),
                Combatant(name = "Гоблин 2", initiative = 17),
                Combatant(name = "Гоблин 3", initiative = 12)
            )
        )

        assertEquals(
            listOf("Гоблин 2", "Гоблин 3", "Гоблин 1"),
            state.combatants.map { it.name }
        )
        assertEquals("Гоблин 2", state.currentCombatant?.name)
        assertEquals(1, state.round)
    }

    @Test
    fun `bulk add during setup can highlight a newcomer with the highest initiative`() {
        val state = stateWith("Арториус" to 10).addCombatants(
            listOf(
                Combatant(name = "Гоблин 1", initiative = 15),
                Combatant(name = "Гоблин 2", initiative = 22)
            )
        )

        assertEquals(
            listOf("Гоблин 2", "Гоблин 1", "Арториус"),
            state.combatants.map { it.name }
        )
        assertEquals("Гоблин 2", state.currentCombatant?.name)
        assertEquals(0, state.currentIndex)
    }

    @Test
    fun `bulk add mid-combat keeps the current turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17).nextTurn()

        val updated = state.addCombatants(
            listOf(
                Combatant(name = "Гоблин 1", initiative = 12),
                Combatant(name = "Гоблин 2", initiative = 30)
            )
        )

        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(
            listOf("Гоблин 2", "Арториус", "Лираэль", "Гоблин 1"),
            updated.combatants.map { it.name }
        )
    }

    @Test
    fun `bulk add trims names and ignores blank names`() {
        val state = CombatState().addCombatants(
            listOf(
                Combatant(name = "  Гоблин  ", initiative = 12),
                Combatant(name = "   ", initiative = 20)
            )
        )

        assertEquals(listOf("Гоблин"), state.combatants.map { it.name })
    }

    @Test
    fun `empty bulk add does not change the state`() {
        val state = stateWith("Арториус" to 21).nextTurn()

        assertEquals(state, state.addCombatants(emptyList()))
    }

    @Test
    fun `individual reroll uses saved bonuses and keeps the current turn`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21, dexterityModifier = 5),
                Combatant(id = "l", name = "Лираэль", initiative = 17, dexterityModifier = 3),
                Combatant(id = "g", name = "Гром", initiative = 14, dexterityModifier = 1)
            ),
            currentIndex = 1,
            round = 2
        )
        val expected = rollInitiative(
            dexterityModifier = 5,
            otherBonus = 0,
            random = Random(42)
        ).total

        val updated = state.rerollCombatant("a", Random(42))

        assertEquals(expected, updated.combatants.first { it.id == "a" }.initiative)
        assertEquals(
            updated.combatants.sortedByDescending { it.initiative },
            updated.combatants
        )
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(2, updated.round)
        assertEquals(17, updated.combatants.first { it.id == "l" }.initiative)
        assertEquals(14, updated.combatants.first { it.id == "g" }.initiative)
    }

    @Test
    fun `individual reroll during setup highlights the new fastest combatant`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21, dexterityModifier = -10),
                Combatant(id = "l", name = "Лираэль", initiative = 17, dexterityModifier = 10)
            )
        )

        val updated = state.rerollCombatant("a", Random(3))

        assertEquals("Лираэль", updated.combatants.first().name)
        assertEquals(0, updated.currentIndex)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(1, updated.round)
    }

    @Test
    fun `reroll all during setup highlights the new fastest combatant`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21, dexterityModifier = -10),
                Combatant(id = "l", name = "Лираэль", initiative = 17, dexterityModifier = 10)
            )
        )

        val updated = state.rerollAll(Random(3))

        assertEquals("Лираэль", updated.combatants.first().name)
        assertEquals(0, updated.currentIndex)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(1, updated.round)
    }

    @Test
    fun `reroll all rolls a separate d20 with each combatant bonuses`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21, dexterityModifier = 3),
                Combatant(id = "l", name = "Лираэль", initiative = 17, dexterityModifier = -1),
                Combatant(id = "g", name = "Гром", initiative = 14, dexterityModifier = 2, otherBonus = 5)
            ),
            currentIndex = 1,
            round = 3
        )
        val expectedRandom = Random(7)
        val expectedByName = state.combatants.associate {
            it.name to rollInitiative(
                dexterityModifier = it.dexterityModifier,
                otherBonus = it.otherBonus,
                random = expectedRandom
            ).total
        }

        val updated = state.rerollAll(Random(7))

        assertEquals(
            expectedByName,
            updated.combatants.associate { it.name to it.initiative }
        )
        assertEquals(
            updated.combatants.sortedByDescending { it.initiative },
            updated.combatants
        )
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(3, updated.round)
        assertEquals(3, updated.combatants.size)
    }

    @Test
    fun `saving modifiers does not change initiative or order`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21),
                Combatant(id = "l", name = "Лираэль", initiative = 17)
            ),
            currentIndex = 1,
            round = 2
        )

        val updated = state.updateCombatantModifiers(
            id = "a",
            dexterityModifier = 4,
            otherBonus = 2
        )

        val arthur = updated.combatants.first { it.id == "a" }
        assertEquals(21, arthur.initiative)
        assertEquals(4, arthur.dexterityModifier)
        assertEquals(2, arthur.otherBonus)
        assertEquals(state.combatants.map { it.name }, updated.combatants.map { it.name })
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(2, updated.round)
    }

    @Test
    fun `reroll all on an empty state does nothing`() {
        assertEquals(CombatState(), CombatState().rerollAll(Random(1)))
    }

    @Test
    fun `reroll of an unknown combatant does nothing`() {
        val state = stateWith("Арториус" to 21)

        assertEquals(state, state.rerollCombatant("missing", Random(1)))
    }

    @Test
    fun `adding a timed effect stores it without changing the turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17).nextTurn()
        val target = state.currentCombatant!!

        val updated = state.addEffect(
            combatantId = target.id,
            name = "Отравленный",
            polarity = EffectPolarity.NEGATIVE,
            durationTurns = 3
        )

        val effect = updated.combatants.first { it.id == target.id }.effects.single()
        assertEquals("Отравленный", effect.name)
        assertEquals(EffectKind.TIMED, effect.kind)
        assertEquals(3, effect.remainingTurns)
        assertEquals(state.combatants.map { it.id }, updated.combatants.map { it.id })
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(1, updated.round)
    }

    @Test
    fun `re-adding the same timed effect refreshes its duration without duplicates`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id

        val once = state.addEffect(
            combatantId = id,
            name = "Отравленный",
            polarity = EffectPolarity.NEGATIVE,
            durationTurns = 2
        )
        val refreshed = once.addEffect(
            combatantId = id,
            name = "отравленный",
            polarity = EffectPolarity.NEGATIVE,
            durationTurns = 5
        )

        val effects = refreshed.combatants.single().effects
        assertEquals(1, effects.size)
        assertEquals("Отравленный", effects.single().name)
        assertEquals(5, effects.single().remainingTurns)
    }

    @Test
    fun `same effect name in different polarities is stored separately`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id

        val updated = state
            .addEffect(
                combatantId = id,
                name = "Невидимость",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 2
            )
            .addEffect(
                combatantId = id,
                name = "Невидимость",
                polarity = EffectPolarity.POSITIVE,
                durationTurns = 4
            )

        val effects = updated.combatants.single().effects
        assertEquals(2, effects.size)
        assertEquals(
            setOf(EffectPolarity.NEGATIVE, EffectPolarity.POSITIVE),
            effects.map { it.polarity }.toSet()
        )
    }

    @Test
    fun `timed effects tick only at the end of their holders turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17, "Гром" to 14)
        val arthur = state.combatants.first { it.name == "Арториус" }
        val lirael = state.combatants.first { it.name == "Лираэль" }

        val withEffects = state
            .addEffect(
                combatantId = arthur.id,
                name = "Отравленный",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 3
            )
            .addEffect(
                combatantId = lirael.id,
                name = "Благословение",
                polarity = EffectPolarity.POSITIVE,
                durationTurns = 2
            )

        val afterArthursTurn = withEffects.nextTurn()
        assertEquals(
            2,
            afterArthursTurn.combatants
                .first { it.id == arthur.id }
                .effects.single()
                .remainingTurns
        )
        assertEquals(
            2,
            afterArthursTurn.combatants
                .first { it.id == lirael.id }
                .effects.single()
                .remainingTurns
        )

        val afterLiraelsTurn = afterArthursTurn.nextTurn()
        assertEquals(
            2,
            afterLiraelsTurn.combatants
                .first { it.id == arthur.id }
                .effects.single()
                .remainingTurns
        )
        assertEquals(
            1,
            afterLiraelsTurn.combatants
                .first { it.id == lirael.id }
                .effects.single()
                .remainingTurns
        )
    }

    @Test
    fun `effect with one turn left is removed after its holders turn`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17)
        val arthur = state.combatants.first { it.name == "Арториус" }

        val updated = state
            .addEffect(
                combatantId = arthur.id,
                name = "Отравленный",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 1
            )
            .nextTurn()

        assertTrue(updated.combatants.first { it.id == arthur.id }.effects.isEmpty())
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(1, updated.round)
    }

    @Test
    fun `last turn ticks effects before starting the next round`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id

        val updated = state
            .addEffect(
                combatantId = id,
                name = "Ускорение",
                polarity = EffectPolarity.POSITIVE,
                durationTurns = 1
            )
            .nextTurn()

        assertEquals(2, updated.round)
        assertTrue(updated.combatants.single().effects.isEmpty())
    }

    @Test
    fun `re-adding exhaustion raises its level up to the maximum`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id

        var updated = state.addEffect(
            combatantId = id,
            name = "Истощение",
            polarity = EffectPolarity.NEGATIVE,
            kind = EffectKind.EXHAUSTION
        )
        repeat(2) {
            updated = updated.addEffect(
                combatantId = id,
                name = "Истощение",
                polarity = EffectPolarity.NEGATIVE,
                kind = EffectKind.EXHAUSTION
            )
        }

        val effect = updated.combatants.single().effects.single()
        assertEquals(3, effect.level)
        assertEquals(0, effect.remainingTurns)
        assertEquals(EffectKind.EXHAUSTION, effect.kind)

        repeat(10) {
            updated = updated.addEffect(
                combatantId = id,
                name = "Истощение",
                polarity = EffectPolarity.NEGATIVE,
                kind = EffectKind.EXHAUSTION
            )
        }
        assertEquals(
            MAX_EXHAUSTION_LEVEL,
            updated.combatants.single().effects.single().level
        )
    }

    @Test
    fun `exhaustion never ticks down on its own`() {
        val state = stateWith("Арториус" to 21, "Лираэль" to 17)
        val id = state.combatants.first { it.name == "Арториус" }.id

        var updated = state
            .addEffect(
                combatantId = id,
                name = "Истощение",
                polarity = EffectPolarity.NEGATIVE,
                kind = EffectKind.EXHAUSTION
            )
            .addEffect(
                combatantId = id,
                name = "Истощение",
                polarity = EffectPolarity.NEGATIVE,
                kind = EffectKind.EXHAUSTION
            )

        repeat(4) { updated = updated.nextTurn() }

        assertEquals(
            2,
            updated.combatants.first { it.id == id }.effects.single().level
        )
        assertEquals(3, updated.round)
    }

    @Test
    fun `exhaustion level can be adjusted and removed at zero`() {
        val state = stateWith("Арториус" to 21)
        val combatantId = state.combatants.single().id
        val withExhaustion = state.addEffect(
            combatantId = combatantId,
            name = "Истощение",
            polarity = EffectPolarity.NEGATIVE,
            kind = EffectKind.EXHAUSTION
        )
        val effectId = withExhaustion.combatants.single().effects.single().id

        val raised = withExhaustion.adjustExhaustion(combatantId, effectId, 1)
        assertEquals(2, raised.combatants.single().effects.single().level)

        val lowered = raised.adjustExhaustion(combatantId, effectId, -1)
        assertEquals(1, lowered.combatants.single().effects.single().level)

        val removed = lowered.adjustExhaustion(combatantId, effectId, -1)
        assertTrue(removed.combatants.single().effects.isEmpty())
    }

    @Test
    fun `removing an effect leaves the other effects intact`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id
        val withEffects = state
            .addEffect(
                combatantId = id,
                name = "Отравленный",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 4
            )
            .addEffect(
                combatantId = id,
                name = "Благословение",
                polarity = EffectPolarity.POSITIVE,
                durationTurns = 2
            )
        val effectId = withEffects.combatants.single().effects
            .first { it.name == "Отравленный" }
            .id

        val updated = withEffects.removeEffect(id, effectId)

        assertEquals(
            listOf("Благословение"),
            updated.combatants.single().effects.map { it.name }
        )
    }

    @Test
    fun `clear all resets combatants round and effects`() {
        val base = stateWith("Арториус" to 21, "Лираэль" to 17).nextTurn()
        val state = base.addEffect(
            combatantId = base.currentCombatant!!.id,
            name = "Отравленный",
            polarity = EffectPolarity.NEGATIVE,
            durationTurns = 3
        )

        assertEquals(CombatState(), state.clearAll())
    }

    @Test
    fun `invalid effect duration or blank name is ignored`() {
        val state = stateWith("Арториус" to 21)
        val id = state.combatants.single().id

        assertEquals(
            state,
            state.addEffect(
                combatantId = id,
                name = "Отравленный",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 0
            )
        )
        assertEquals(
            state,
            state.addEffect(
                combatantId = id,
                name = "   ",
                polarity = EffectPolarity.NEGATIVE,
                durationTurns = 3
            )
        )
    }

    @Test
    fun `editing a combatant stores profile fields`() {
        val state = CombatState(
            combatants = listOf(
                Combatant(id = "a", name = "Арториус", initiative = 21),
                Combatant(id = "l", name = "Лираэль", initiative = 17)
            ),
            currentIndex = 1,
            round = 2
        )

        val updated = state.updateCombatant(
            id = "a",
            name = "Арториус",
            initiative = 21,
            dexterityModifier = 4,
            otherBonus = 1,
            hp = 32,
            armorClass = 18,
            notes = "Паладин"
        )

        val arthur = updated.combatants.first { it.id == "a" }
        assertEquals(32, arthur.hp)
        assertEquals(18, arthur.armorClass)
        assertEquals("Паладин", arthur.notes)
        assertEquals("Лираэль", updated.currentCombatant?.name)
        assertEquals(2, updated.round)
    }
}
