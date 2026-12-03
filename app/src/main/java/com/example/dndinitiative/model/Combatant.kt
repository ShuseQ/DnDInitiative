package com.example.dndinitiative.model

import java.util.UUID

/** Максимальное значение HP/AC, которое принимает интерфейс. */
const val MAX_STAT_VALUE = 9999

/** Максимальная длина заметок в профиле участника и пресета. */
const val MAX_NOTES_LENGTH = 1000

/** Максимальная длина имени участника и пресета. */
const val MAX_NAME_LENGTH = 40

/** Максимальный модуль бонуса к инициативе. */
const val MAX_BONUS_VALUE = 999

/**
 * Участник боя.
 *
 * @param id уникальный идентификатор нужен для стабильного списка и удаления.
 * @param name имя персонажа или монстра.
 * @param initiative итог броска инициативы (d20 + модификатор Ловкости + прочий бонус).
 * @param dexterityModifier сохранённый модификатор Ловкости для перебросов.
 * @param otherBonus необязательный прочий бонус к инициативе.
 * @param hp запас здоровья для справки; не отслеживается автоматически.
 * @param armorClass класс доспеха для справки.
 * @param notes произвольная заметка о персонаже.
 * @param effects активные состояния и баффы на персонаже.
 */
data class Combatant(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val initiative: Int,
    val dexterityModifier: Int = 0,
    val otherBonus: Int = 0,
    val hp: Int? = null,
    val armorClass: Int? = null,
    val notes: String = "",
    val effects: List<CombatEffect> = emptyList()
)
