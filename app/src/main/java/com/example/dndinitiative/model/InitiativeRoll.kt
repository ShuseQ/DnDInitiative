package com.example.dndinitiative.model

import kotlin.random.Random

const val D20_MIN = 1
const val D20_MAX = 20

/**
 * Результат броска инициативы.
 *
 * В D&D инициатива — это проверка Ловкости: к d20 прибавляется модификатор
 * Ловкости, а также любые прочие бонусы (например, от черты «Бдительный»).
 */
data class InitiativeRoll(
    val d20: Int,
    val dexterityModifier: Int,
    val otherBonus: Int
) {
    init {
        require(d20 in D20_MIN..D20_MAX) { "d20 must be between 1 and 20, was $d20" }
    }

    val total: Int
        get() = d20 + dexterityModifier + otherBonus
}

/** Бросает один d20. Random можно передать в тестах для воспроизводимости. */
fun rollD20(random: Random = Random.Default): Int =
    random.nextInt(D20_MIN, D20_MAX + 1)

/** Бросает инициативу с учётом модификаторов. */
fun rollInitiative(
    dexterityModifier: Int,
    otherBonus: Int,
    random: Random = Random.Default
): InitiativeRoll = InitiativeRoll(
    d20 = rollD20(random),
    dexterityModifier = dexterityModifier,
    otherBonus = otherBonus
)

/** Один переброс участника: данные нужны для показа формулы на экране. */
data class CombatantRoll(
    val combatantId: String,
    val combatantName: String,
    val roll: InitiativeRoll
)

/** Новое состояние боя вместе с результатами бросков, которые к нему привели. */
data class RerollOutcome(
    val state: CombatState,
    val rolls: List<CombatantRoll> = emptyList()
)
