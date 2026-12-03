package com.example.dndinitiative.data

import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.MAX_BONUS_VALUE
import com.example.dndinitiative.model.MAX_NAME_LENGTH
import com.example.dndinitiative.model.MAX_NOTES_LENGTH
import com.example.dndinitiative.model.MAX_STAT_VALUE
import com.example.dndinitiative.model.PresetLibrary
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * JSON-формат библиотеки пресетов.
 *
 * Формат версионируется, чтобы будущие версии приложения могли читать старые
 * файлы. Неизвестные поля игнорируются, а некорректные записи пропускаются.
 */
object PresetJson {

    const val FORMAT = "dnd-initiative-presets"
    const val VERSION = 1

    fun toJson(library: PresetLibrary): String = JSONObject().apply {
        put("format", FORMAT)
        put("version", VERSION)
        put("characters", JSONArray().apply {
            library.characters.forEach { preset ->
                put(JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("dexterityModifier", preset.dexterityModifier)
                    put("otherBonus", preset.otherBonus)
                    preset.hp?.let { put("hp", it) }
                    preset.armorClass?.let { put("armorClass", it) }
                    put("notes", preset.notes)
                })
            }
        })
        put("groups", JSONArray().apply {
            library.groups.forEach { group ->
                put(JSONObject().apply {
                    put("id", group.id)
                    put("name", group.name)
                    put("memberIds", JSONArray().apply {
                        group.memberIds.forEach { put(it) }
                    })
                })
            }
        })
    }.toString(2)

    /**
     * Читает библиотеку из JSON.
     *
     * Возвращает null, если файл не является JSON-объектом или не похож на
     * библиотеку пресетов. Пустые имена, дубликаты и некорректные значения
     * отбрасываются или нормализуются.
     */
    fun fromJson(raw: String?): PresetLibrary? {
        if (raw.isNullOrBlank()) return null

        return runCatching {
            val root = JSONObject(raw)
            val format = root.optString("format")
            if (format.isNotBlank() && format != FORMAT) return null
            if (!root.has("characters") && !root.has("groups")) return null

            PresetLibrary(
                characters = parseCharacters(root.optJSONArray("characters")),
                groups = parseGroups(root.optJSONArray("groups"))
            )
        }.getOrNull()
    }

    private fun parseCharacters(array: JSONArray?): List<CharacterPreset> {
        if (array == null) return emptyList()

        val byName = LinkedHashMap<String, CharacterPreset>()
        val usedIds = mutableSetOf<String>()

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val name = item.optString("name").trim().take(MAX_NAME_LENGTH)
            if (name.isEmpty()) continue

            var id = item.optString("id").trim()
            if (id.isEmpty() || !usedIds.add(id)) {
                id = UUID.randomUUID().toString()
                usedIds.add(id)
            }

            val preset = CharacterPreset(
                id = id,
                name = name,
                dexterityModifier = item.optInt("dexterityModifier", 0)
                    .coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
                otherBonus = item.optInt("otherBonus", 0)
                    .coerceIn(-MAX_BONUS_VALUE, MAX_BONUS_VALUE),
                hp = item.optNullableStat("hp"),
                armorClass = item.optNullableStat("armorClass"),
                notes = item.optString("notes").trim().take(MAX_NOTES_LENGTH)
            )

            // При дубликате имени оставляем последнюю запись — она считается
            // более новой, например при ручном редактировании файла.
            byName[name.lowercase()] = preset
        }

        return byName.values.toList()
    }

    private fun parseGroups(array: JSONArray?): List<GroupPreset> {
        if (array == null) return emptyList()

        val byName = LinkedHashMap<String, GroupPreset>()
        val usedIds = mutableSetOf<String>()

        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val name = item.optString("name").trim().take(MAX_NAME_LENGTH)
            if (name.isEmpty()) continue

            var id = item.optString("id").trim()
            if (id.isEmpty() || !usedIds.add(id)) {
                id = UUID.randomUUID().toString()
                usedIds.add(id)
            }

            val memberIds = buildList {
                val members = item.optJSONArray("memberIds") ?: return@buildList
                for (memberIndex in 0 until members.length()) {
                    val memberId = members.optString(memberIndex).trim()
                    if (memberId.isNotEmpty() && memberId !in this) {
                        add(memberId)
                    }
                }
            }

            byName[name.lowercase()] = GroupPreset(
                id = id,
                name = name,
                memberIds = memberIds
            )
        }

        return byName.values.toList()
    }

    private fun JSONObject.optNullableStat(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val number = when (val value = opt(key)) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        } ?: return null
        return number.coerceIn(0, MAX_STAT_VALUE)
    }
}
