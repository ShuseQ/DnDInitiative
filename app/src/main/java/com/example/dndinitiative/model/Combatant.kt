package com.example.dndinitiative.model

import java.util.UUID

/**
 * Участник боя.
 *
 * @param id уникальный идентификатор нужен для стабильного списка и удаления.
 * @param name имя персонажа или монстра.
 * @param initiative итог броска инициативы (d20 + модификатор Ловкости + прочий бонус).
 * @param dexterityModifier сохранённый модификатор Ловкости для перебросов.
 * @param otherBonus необязательный прочий бонус к инициативе.
 * @param effects активные состояния и баффы на персонаже.
 */
data class Combatant(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val initiative: Int,
    val dexterityModifier: Int = 0,
    val otherBonus: Int = 0,
    val effects: List<CombatEffect> = emptyList()
)
