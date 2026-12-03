package com.example.dndinitiative.model

import kotlin.random.Random

/**
 * Состояние боя: отсортированный список участников, чей сейчас ход и номер раунда.
 *
 * Правила D&D: порядок инициативы определяется один раз и сохраняется до конца боя.
 * Раунд заканчивается после хода последнего участника, затем все ходят заново
 * в том же порядке.
 */
data class CombatState(
    val combatants: List<Combatant> = emptyList(),
    val currentIndex: Int = 0,
    val round: Int = 1
) {
    /** Участник, чей сейчас ход. */
    val currentCombatant: Combatant?
        get() = combatants.getOrNull(currentIndex)

    /** true, когда ход дошёл до последнего участника: кнопка должна предложить новый раунд. */
    val isLastTurn: Boolean
        get() = combatants.isNotEmpty() && currentIndex >= combatants.lastIndex

    /** Номер текущего хода внутри раунда (1..N). */
    val turnNumber: Int
        get() = if (combatants.isEmpty()) 0 else currentIndex + 1

    /** Добавляет участника и сортирует список по убыванию инициативы. */
    fun addCombatant(name: String, initiative: Int): CombatState =
        addCombatants(listOf(Combatant(name = name.trim(), initiative = initiative)))

    /**
     * Добавляет сразу нескольких участников (например, группу одинаковых NPC)
     * и стабильно сортирует список по убыванию инициативы.
     */
    fun addCombatants(newCombatants: List<Combatant>): CombatState {
        val validCombatants = newCombatants
            .filter { it.name.isNotBlank() }
            .map { it.copy(name = it.name.trim()) }
        if (validCombatants.isEmpty()) return this

        val updated = (combatants + validCombatants)
            .sortedByDescending { it.initiative }

        // Пока бой не начался, подсвеченным остаётся самый быстрый участник.
        // В середине боя добавление новичков не должно отнимать ход у текущего персонажа.
        val setupInProgress = round == 1 && currentIndex == 0
        val newIndex = if (setupInProgress) {
            0
        } else {
            val currentId = currentCombatant?.id
            updated.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        }

        return copy(combatants = updated, currentIndex = newIndex)
    }

    /**
     * Перебрасывает инициативу одного участника с сохранёнными бонусами.
     *
     * Список сразу пересортировывается, но текущий ход остаётся за тем же
     * персонажем, а номер раунда не меняется.
     */
    fun rerollCombatant(id: String, random: Random = Random.Default): CombatState =
        rerollCombatantWithOutcome(id, random).state

    /**
     * Перебрасывает одного участника и возвращает данные броска для уведомления.
     * Если участник не найден, состояние не меняется, а список бросков пуст.
     */
    fun rerollCombatantWithOutcome(
        id: String,
        random: Random = Random.Default
    ): RerollOutcome {
        val index = combatants.indexOfFirst { it.id == id }
        if (index == -1) return RerollOutcome(this)

        val setupInProgress = round == 1 && currentIndex == 0
        val currentId = currentCombatant?.id
        val updated = combatants.toMutableList()
        val combatant = updated[index]
        val roll = rollInitiative(
            dexterityModifier = combatant.dexterityModifier,
            otherBonus = combatant.otherBonus,
            random = random
        )
        updated[index] = combatant.copy(initiative = roll.total)
        val sorted = updated.sortedByDescending { it.initiative }

        return RerollOutcome(
            state = copy(
                combatants = sorted,
                currentIndex = if (setupInProgress) {
                    0
                } else {
                    sorted.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
                }
            ),
            rolls = listOf(
                CombatantRoll(
                    combatantId = combatant.id,
                    combatantName = combatant.name,
                    roll = roll
                )
            )
        )
    }

    /** Перебрасывает отдельный d20 каждому участнику, сохраняя текущий ход и раунд. */
    fun rerollAll(random: Random = Random.Default): CombatState =
        rerollAllWithOutcome(random).state

    /**
     * Перебрасывает всем отдельный d20 с их бонусами и возвращает формулы
     * в новом порядке хода. Пустое состояние остаётся без изменений.
     */
    fun rerollAllWithOutcome(random: Random = Random.Default): RerollOutcome {
        if (combatants.isEmpty()) return RerollOutcome(this)

        val setupInProgress = round == 1 && currentIndex == 0
        val currentId = currentCombatant?.id
        val rolls = combatants.map { combatant ->
            CombatantRoll(
                combatantId = combatant.id,
                combatantName = combatant.name,
                roll = rollInitiative(
                    dexterityModifier = combatant.dexterityModifier,
                    otherBonus = combatant.otherBonus,
                    random = random
                )
            )
        }
        val updated = combatants.mapIndexed { index, combatant ->
            combatant.copy(initiative = rolls[index].roll.total)
        }
        val sorted = updated.sortedByDescending { it.initiative }
        val rollsById = rolls.associateBy { it.combatantId }

        return RerollOutcome(
            state = copy(
                combatants = sorted,
                currentIndex = if (setupInProgress) {
                    0
                } else {
                    sorted.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
                }
            ),
            rolls = sorted.mapNotNull { rollsById[it.id] }
        )
    }

    /** Сохраняет бонусы участника; итог инициативы меняется только после броска. */
    fun updateCombatantModifiers(
        id: String,
        dexterityModifier: Int,
        otherBonus: Int
    ): CombatState {
        val index = combatants.indexOfFirst { it.id == id }
        if (index == -1) return this

        val updated = combatants.toMutableList()
        updated[index] = updated[index].copy(
            dexterityModifier = dexterityModifier,
            otherBonus = otherBonus
        )
        return copy(combatants = updated)
    }

    /**
     * Сохраняет имя, инициативу и бонусы участника.
     *
     * Список пересортировывается по новой инициативе. В середине боя текущий ход
     * остаётся за тем же участником; до первого хода подсвечивается самый быстрый.
     */
    fun updateCombatant(
        id: String,
        name: String,
        initiative: Int,
        dexterityModifier: Int,
        otherBonus: Int,
        hp: Int? = null,
        armorClass: Int? = null,
        notes: String = ""
    ): CombatState {
        val index = combatants.indexOfFirst { it.id == id }
        if (index == -1) return this

        val cleanName = name.trim().take(MAX_NAME_LENGTH)
        if (cleanName.isEmpty()) return this

        val setupInProgress = round == 1 && currentIndex == 0
        val currentId = currentCombatant?.id
        val updated = combatants.toMutableList()
        updated[index] = updated[index].copy(
            name = cleanName,
            initiative = initiative,
            dexterityModifier = dexterityModifier.coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
            otherBonus = otherBonus.coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
            hp = hp?.coerceIn(0, MAX_STAT_VALUE),
            armorClass = armorClass?.coerceIn(0, MAX_STAT_VALUE),
            notes = notes.trim().take(MAX_NOTES_LENGTH)
        )
        val sorted = updated.sortedByDescending { it.initiative }

        return copy(
            combatants = sorted,
            currentIndex = if (setupInProgress) {
                0
            } else {
                sorted.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
            }
        )
    }

    /**
     * Добавляет эффект участнику.
     *
     * Повторное добавление того же эффекта обновляет длительность, а повторное
     * истощение повышает степень на 1 (до 6). Порядок боя и текущий ход не меняются.
     */
    fun addEffect(
        combatantId: String,
        name: String,
        polarity: EffectPolarity,
        kind: EffectKind = EffectKind.TIMED,
        durationTurns: Int = MIN_EFFECT_TURNS
    ): CombatState {
        val index = combatants.indexOfFirst { it.id == combatantId }
        if (index == -1) return this

        val cleanName = name.trim().take(MAX_EFFECT_NAME_LENGTH)
        if (cleanName.isEmpty()) return this
        if (kind == EffectKind.TIMED && durationTurns !in MIN_EFFECT_TURNS..MAX_EFFECT_TURNS) {
            return this
        }

        val combatant = combatants[index]
        val existingIndex = combatant.effects.indexOfFirst {
            it.polarity == polarity && it.name.equals(cleanName, ignoreCase = true)
        }
        val updatedEffects = combatant.effects.toMutableList()

        if (existingIndex >= 0) {
            val existing = updatedEffects[existingIndex]
            updatedEffects[existingIndex] = when (kind) {
                EffectKind.TIMED -> existing.copy(
                    kind = EffectKind.TIMED,
                    remainingTurns = durationTurns,
                    level = 0
                )

                EffectKind.EXHAUSTION -> existing.copy(
                    kind = EffectKind.EXHAUSTION,
                    remainingTurns = 0,
                    level = (if (existing.isExhaustion) existing.level + 1 else 1)
                        .coerceAtMost(MAX_EXHAUSTION_LEVEL)
                )
            }
        } else {
            updatedEffects += CombatEffect(
                name = cleanName,
                polarity = polarity,
                kind = kind,
                remainingTurns = if (kind == EffectKind.TIMED) durationTurns else 0,
                level = if (kind == EffectKind.EXHAUSTION) 1 else 0
            )
        }

        val updatedCombatants = combatants.toMutableList()
        updatedCombatants[index] = combatant.copy(effects = updatedEffects)
        return copy(combatants = updatedCombatants)
    }

    /** Убирает эффект с участника. */
    fun removeEffect(combatantId: String, effectId: String): CombatState {
        val index = combatants.indexOfFirst { it.id == combatantId }
        if (index == -1) return this

        val combatant = combatants[index]
        if (combatant.effects.none { it.id == effectId }) return this

        val updatedCombatants = combatants.toMutableList()
        updatedCombatants[index] = combatant.copy(
            effects = combatant.effects.filterNot { it.id == effectId }
        )
        return copy(combatants = updatedCombatants)
    }

    /** Повышает или понижает степень истощения; на нуле эффект снимается. */
    fun adjustExhaustion(
        combatantId: String,
        effectId: String,
        delta: Int
    ): CombatState {
        if (delta == 0) return this
        val index = combatants.indexOfFirst { it.id == combatantId }
        if (index == -1) return this

        val combatant = combatants[index]
        val effect = combatant.effects.firstOrNull { it.id == effectId } ?: return this
        if (!effect.isExhaustion) return this

        val newLevel = effect.level + delta
        val updatedEffects = if (newLevel <= 0) {
            combatant.effects.filterNot { it.id == effectId }
        } else {
            val clampedLevel = newLevel.coerceAtMost(MAX_EXHAUSTION_LEVEL)
            if (clampedLevel == effect.level) return this
            combatant.effects.map { current ->
                if (current.id == effectId) current.copy(level = clampedLevel) else current
            }
        }

        val updatedCombatants = combatants.toMutableList()
        updatedCombatants[index] = combatant.copy(effects = updatedEffects)
        return copy(combatants = updatedCombatants)
    }

    /**
     * Уменьшает таймеры эффектов текущего участника в конце его хода.
     * Эффекты с длительностью 1 снимаются автоматически; истощение не тикает.
     */
    private fun tickEffectsOfCurrent(): CombatState {
        val current = currentCombatant ?: return this
        if (current.effects.none { it.kind == EffectKind.TIMED }) return this

        val updatedEffects = current.effects.mapNotNull { effect ->
            when {
                effect.kind != EffectKind.TIMED -> effect
                effect.remainingTurns > 1 -> effect.copy(remainingTurns = effect.remainingTurns - 1)
                else -> null
            }
        }
        if (updatedEffects == current.effects) return this

        val updatedCombatants = combatants.toMutableList()
        updatedCombatants[currentIndex] = current.copy(effects = updatedEffects)
        return copy(combatants = updatedCombatants)
    }

    /** Передаёт ход следующему участнику или начинает новый раунд после последнего. */
    fun nextTurn(): CombatState {
        if (combatants.isEmpty()) return this

        val ticked = tickEffectsOfCurrent()
        return if (ticked.isLastTurn) {
            ticked.copy(currentIndex = 0, round = ticked.round + 1)
        } else {
            ticked.copy(currentIndex = ticked.currentIndex + 1)
        }
    }

    /** Полностью очищает бой: участников, эффекты, текущий ход и раунд. */
    fun clearAll(): CombatState = CombatState()

    /** Удаляет участника и аккуратно пересчитывает текущий ход. */
    fun removeCombatant(id: String): CombatState {
        val removedIndex = combatants.indexOfFirst { it.id == id }
        if (removedIndex == -1) return this

        val currentId = currentCombatant?.id
        val updated = combatants.filterNot { it.id == id }
        if (updated.isEmpty()) {
            return CombatState()
        }

        val newIndex = if (id == currentId) {
            // Выбывший ходил прямо сейчас: ход переходит к следующему (или предыдущему).
            removedIndex.coerceAtMost(updated.lastIndex)
        } else {
            updated.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        }

        return copy(combatants = updated, currentIndex = newIndex)
    }
}
