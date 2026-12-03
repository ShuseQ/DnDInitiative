package com.example.dndinitiative.model

import java.util.UUID

/**
 * Сохранённый профиль персонажа.
 *
 * Пресет не хранит инициативу: при добавлении в бой её бросают заново или
 * вводят вручную. HP, AC и заметки переносятся в карточку участника.
 */
data class CharacterPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dexterityModifier: Int = 0,
    val otherBonus: Int = 0,
    val hp: Int? = null,
    val armorClass: Int? = null,
    val notes: String = ""
) {
    /** Приводит профиль к ограничениям интерфейса и импорта. */
    fun sanitized(): CharacterPreset = copy(
        name = name.trim().take(MAX_NAME_LENGTH),
        dexterityModifier = dexterityModifier.coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
        otherBonus = otherBonus.coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
        hp = hp?.coerceIn(0, MAX_STAT_VALUE),
        armorClass = armorClass?.coerceIn(0, MAX_STAT_VALUE),
        notes = notes.trim().take(MAX_NOTES_LENGTH)
    )
}

/**
 * Групповой пресет.
 *
 * Группа хранит только идентификаторы сохранённых персонажей, поэтому
 * изменения их профилей сразу видны при добавлении группы в бой.
 */
data class GroupPreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val memberIds: List<String> = emptyList()
) {
    fun sanitized(): GroupPreset = copy(
        name = name.trim().take(MAX_NAME_LENGTH),
        memberIds = memberIds.distinct()
    )
}

/** Результат сохранения персонажа или группы. */
enum class PresetSaveResult {
    CREATED,
    UPDATED,
    INVALID
}

/** Новое состояние библиотеки и результат операции сохранения. */
data class PresetLibraryChange(
    val library: PresetLibrary,
    val result: PresetSaveResult
)

/** Итог слияния импортированной библиотеки с текущей. */
data class PresetMergeResult(
    val library: PresetLibrary,
    val charactersAdded: Int,
    val charactersUpdated: Int,
    val groupsAdded: Int,
    val groupsUpdated: Int
)

/**
 * Библиотека сохранённых персонажей и групп.
 *
 * Персонажи и группы сопоставляются по имени без учёта регистра: сохранение
 * или импорт записи с тем же именем обновляет её, сохраняя прежний id.
 */
data class PresetLibrary(
    val characters: List<CharacterPreset> = emptyList(),
    val groups: List<GroupPreset> = emptyList()
) {
    fun character(id: String): CharacterPreset? =
        characters.firstOrNull { it.id == id }

    fun group(id: String): GroupPreset? =
        groups.firstOrNull { it.id == id }

    /** Возвращает участников группы в порядке сохранения, пропуская удалённых. */
    fun membersOf(group: GroupPreset): List<CharacterPreset> =
        group.memberIds.mapNotNull { id -> character(id) }

    fun findCharacterByName(name: String): CharacterPreset? =
        characters.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun findGroupByName(name: String): GroupPreset? =
        groups.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    /** Создаёт персонажа или обновляет существующего с тем же именем. */
    fun upsertCharacter(preset: CharacterPreset): PresetLibraryChange {
        val clean = preset.sanitized()
        if (clean.name.isBlank()) {
            return PresetLibraryChange(this, PresetSaveResult.INVALID)
        }

        val existingById = characters.firstOrNull { it.id == clean.id }
        val existingByName = findCharacterByName(clean.name)
        if (
            existingById != null &&
            existingByName != null &&
            existingById.id != existingByName.id
        ) {
            return PresetLibraryChange(this, PresetSaveResult.INVALID)
        }

        val existing = existingById ?: existingByName
        return if (existing == null) {
            val id = uniqueCharacterId(clean.id)
            PresetLibraryChange(
                library = copy(characters = characters + clean.copy(id = id)),
                result = PresetSaveResult.CREATED
            )
        } else {
            // При сохранении по имени не меняем регистр существующего имени.
            val updated = if (existingById != null) {
                clean.copy(id = existing.id)
            } else {
                clean.copy(id = existing.id, name = existing.name)
            }
            PresetLibraryChange(
                library = copy(
                    characters = characters.map { character ->
                        if (character.id == existing.id) updated else character
                    }
                ),
                result = PresetSaveResult.UPDATED
            )
        }
    }

    /** Создаёт группу или обновляет существующую с тем же именем. */
    fun upsertGroup(group: GroupPreset): PresetLibraryChange {
        val clean = group.sanitized()
        if (clean.name.isBlank()) {
            return PresetLibraryChange(this, PresetSaveResult.INVALID)
        }

        val memberIds = clean.memberIds.filter { id -> character(id) != null }
        val existingById = groups.firstOrNull { it.id == clean.id }
        val existingByName = findGroupByName(clean.name)
        if (
            existingById != null &&
            existingByName != null &&
            existingById.id != existingByName.id
        ) {
            return PresetLibraryChange(this, PresetSaveResult.INVALID)
        }

        val existing = existingById ?: existingByName
        return if (existing == null) {
            val id = uniqueGroupId(clean.id)
            PresetLibraryChange(
                library = copy(groups = groups + clean.copy(id = id, memberIds = memberIds)),
                result = PresetSaveResult.CREATED
            )
        } else {
            // При сохранении по имени не меняем регистр существующего названия.
            val updated = if (existingById != null) {
                clean.copy(id = existing.id, memberIds = memberIds)
            } else {
                clean.copy(id = existing.id, name = existing.name, memberIds = memberIds)
            }
            PresetLibraryChange(
                library = copy(
                    groups = groups.map { current ->
                        if (current.id == existing.id) updated else current
                    }
                ),
                result = PresetSaveResult.UPDATED
            )
        }
    }

    /** Удаляет персонажа и убирает его из всех групп. */
    fun deleteCharacter(id: String): PresetLibrary = copy(
        characters = characters.filterNot { it.id == id },
        groups = groups.map { group ->
            group.copy(memberIds = group.memberIds.filterNot { it == id })
        }
    )

    fun deleteGroup(id: String): PresetLibrary =
        copy(groups = groups.filterNot { it.id == id })

    /**
     * Сливает импортированную библиотеку с текущей.
     *
     * Совпадающие по имени персонажи и группы обновляются, новые добавляются.
     * Ссылки групп на импортированных персонажей переназначаются на итоговые id,
     * а неизвестные участники отбрасываются.
     */
    fun merge(imported: PresetLibrary): PresetMergeResult {
        val characterIdMap = characters.associate { it.id to it.id }.toMutableMap()
        val mergedCharacters = characters.toMutableList()
        var charactersAdded = 0
        var charactersUpdated = 0

        imported.characters.forEach { importedCharacter ->
            val clean = importedCharacter.sanitized()
            if (clean.name.isBlank()) return@forEach

            val byName = mergedCharacters.firstOrNull {
                it.name.equals(clean.name, ignoreCase = true)
            }
            val byId = if (byName == null) {
                mergedCharacters.firstOrNull { it.id == clean.id }
            } else {
                null
            }
            val existing = byName ?: byId
            if (existing != null) {
                val index = mergedCharacters.indexOfFirst { it.id == existing.id }
                mergedCharacters[index] = if (byName != null) {
                    // Имя совпало без учёта регистра — сохраняем прежнее написание.
                    clean.copy(id = existing.id, name = existing.name)
                } else {
                    // Запись узнали по id — разрешаем переименование.
                    clean.copy(id = existing.id)
                }
                characterIdMap[importedCharacter.id] = existing.id
                charactersUpdated++
            } else {
                val newId = uniqueId(clean.id, mergedCharacters.map { it.id })
                mergedCharacters += clean.copy(id = newId)
                characterIdMap[importedCharacter.id] = newId
                charactersAdded++
            }
        }

        val mergedGroups = groups.toMutableList()
        var groupsAdded = 0
        var groupsUpdated = 0

        imported.groups.forEach { importedGroup ->
            val clean = importedGroup.sanitized()
            if (clean.name.isBlank()) return@forEach

            val memberIds = clean.memberIds
                .mapNotNull { characterIdMap[it] }
                .distinct()
                .filter { id -> mergedCharacters.any { it.id == id } }

            val byName = mergedGroups.firstOrNull {
                it.name.equals(clean.name, ignoreCase = true)
            }
            val byId = if (byName == null) {
                mergedGroups.firstOrNull { it.id == clean.id }
            } else {
                null
            }
            val existing = byName ?: byId
            if (existing != null) {
                val index = mergedGroups.indexOfFirst { it.id == existing.id }
                mergedGroups[index] = if (byName != null) {
                    clean.copy(id = existing.id, name = existing.name, memberIds = memberIds)
                } else {
                    clean.copy(id = existing.id, memberIds = memberIds)
                }
                groupsUpdated++
            } else {
                val newId = uniqueId(clean.id, mergedGroups.map { it.id })
                mergedGroups += clean.copy(id = newId, memberIds = memberIds)
                groupsAdded++
            }
        }

        return PresetMergeResult(
            library = PresetLibrary(
                characters = mergedCharacters,
                groups = mergedGroups
            ),
            charactersAdded = charactersAdded,
            charactersUpdated = charactersUpdated,
            groupsAdded = groupsAdded,
            groupsUpdated = groupsUpdated
        )
    }

    private fun uniqueCharacterId(candidate: String): String =
        uniqueId(candidate, characters.map { it.id })

    private fun uniqueGroupId(candidate: String): String =
        uniqueId(candidate, groups.map { it.id })
}

private fun uniqueId(candidate: String, usedIds: Collection<String>): String {
    val clean = candidate.ifBlank { UUID.randomUUID().toString() }
    if (clean !in usedIds) return clean
    var generated = UUID.randomUUID().toString()
    while (generated in usedIds) {
        generated = UUID.randomUUID().toString()
    }
    return generated
}
