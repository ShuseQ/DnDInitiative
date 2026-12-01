package com.example.dndinitiative.model

import java.util.UUID

const val MIN_EFFECT_TURNS = 1
const val MAX_EFFECT_TURNS = 999
const val MAX_EXHAUSTION_LEVEL = 6
const val MAX_EFFECT_NAME_LENGTH = 40

/** Негативный эффект или положительный бафф. */
enum class EffectPolarity {
    NEGATIVE,
    POSITIVE
}

/** Обычный эффект с таймером или истощение со степенями. */
enum class EffectKind {
    TIMED,
    EXHAUSTION
}

/**
 * Эффект, наложенный на участника.
 *
 * @param id нужен для удаления и изменения конкретного эффекта.
 * @param name название эффекта; у пользовательских эффектов может быть любым.
 * @param polarity разделяет негативные состояния и положительные баффы.
 * @param kind у истощения нет таймера, только степень.
 * @param remainingTurns сколько собственных ходов носителя осталось.
 * @param level степень истощения 1..6; для обычных эффектов равна 0.
 */
data class CombatEffect(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val polarity: EffectPolarity,
    val kind: EffectKind = EffectKind.TIMED,
    val remainingTurns: Int = MIN_EFFECT_TURNS,
    val level: Int = 0
) {
    init {
        require(name.isNotBlank()) { "effect name must not be blank" }
        require(remainingTurns in 0..MAX_EFFECT_TURNS) {
            "effect duration must be between 0 and $MAX_EFFECT_TURNS"
        }
        require(level in 0..MAX_EXHAUSTION_LEVEL) {
            "exhaustion level must be between 0 and $MAX_EXHAUSTION_LEVEL"
        }
        if (kind == EffectKind.TIMED) {
            require(remainingTurns >= MIN_EFFECT_TURNS) {
                "timed effects need at least one turn"
            }
            require(level == 0) { "timed effects cannot have an exhaustion level" }
        } else {
            require(remainingTurns == 0) { "exhaustion has no turn timer" }
            require(level in 1..MAX_EXHAUSTION_LEVEL) {
                "exhaustion level must be between 1 and $MAX_EXHAUSTION_LEVEL"
            }
        }
    }

    val isExhaustion: Boolean
        get() = kind == EffectKind.EXHAUSTION
}

/** Готовый вариант эффекта в выпадающем списке. */
data class EffectPreset(
    val name: String,
    val polarity: EffectPolarity,
    val kind: EffectKind = EffectKind.TIMED
)

/**
 * Справочник эффектов для интерфейса.
 *
 * Негативные варианты — стандартные состояния D&D 5e (dnd.su / D&D Beyond).
 * Истощение вынесено отдельно: у него степени, а не длительность в ходах.
 * Положительные варианты — частые баффы, которые удобно отмечать у карточки.
 */
object EffectCatalog {

    val negative: List<EffectPreset> = listOf(
        EffectPreset("Бессознательный", EffectPolarity.NEGATIVE),
        EffectPreset("Испуганный", EffectPolarity.NEGATIVE),
        EffectPreset("Недееспособный", EffectPolarity.NEGATIVE),
        EffectPreset("Оглохший", EffectPolarity.NEGATIVE),
        EffectPreset("Окаменевший", EffectPolarity.NEGATIVE),
        EffectPreset("Опутанный", EffectPolarity.NEGATIVE),
        EffectPreset("Ослеплённый", EffectPolarity.NEGATIVE),
        EffectPreset("Отравленный", EffectPolarity.NEGATIVE),
        EffectPreset("Очарованный", EffectPolarity.NEGATIVE),
        EffectPreset("Ошеломлённый", EffectPolarity.NEGATIVE),
        EffectPreset("Парализованный", EffectPolarity.NEGATIVE),
        EffectPreset("Сбитый с ног", EffectPolarity.NEGATIVE),
        EffectPreset("Схваченный", EffectPolarity.NEGATIVE),
        EffectPreset("Истощение", EffectPolarity.NEGATIVE, EffectKind.EXHAUSTION)
    )

    val positive: List<EffectPreset> = listOf(
        EffectPreset("Благословение", EffectPolarity.POSITIVE),
        EffectPreset("Вдохновение барда", EffectPolarity.POSITIVE),
        EffectPreset("Героизм", EffectPolarity.POSITIVE),
        EffectPreset("Концентрация", EffectPolarity.POSITIVE),
        EffectPreset("Невидимость", EffectPolarity.POSITIVE),
        EffectPreset("Уклонение", EffectPolarity.POSITIVE),
        EffectPreset("Ускорение", EffectPolarity.POSITIVE),
        EffectPreset("Щит веры", EffectPolarity.POSITIVE),
        EffectPreset("Ярость", EffectPolarity.POSITIVE)
    )
}
