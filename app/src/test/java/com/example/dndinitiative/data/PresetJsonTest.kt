package com.example.dndinitiative.data

import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.PresetLibrary
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PresetJsonTest {

    @Test
    fun `round trip keeps characters groups and profile fields`() {
        val library = PresetLibrary(
            characters = listOf(
                CharacterPreset(
                    id = "a",
                    name = "Арториус",
                    dexterityModifier = 4,
                    otherBonus = -2,
                    hp = 32,
                    armorClass = 18,
                    notes = "Паладин\nЩит +2"
                ),
                CharacterPreset(
                    id = "b",
                    name = "Лираэль",
                    dexterityModifier = 3
                )
            ),
            groups = listOf(
                GroupPreset(id = "g", name = "Отряд", memberIds = listOf("a", "b"))
            )
        )

        val restored = PresetJson.fromJson(PresetJson.toJson(library))

        assertEquals(library, restored)
    }

    @Test
    fun `missing optional stats restore as null`() {
        val raw = """
            {
              "format": "dnd-initiative-presets",
              "version": 1,
              "characters": [
                {"id": "a", "name": "Гоблин", "dexterityModifier": 2}
              ],
              "groups": []
            }
        """.trimIndent()

        val restored = PresetJson.fromJson(raw)
        assertNotNull(restored)
        val character = restored!!.characters.single()
        assertNull(character.hp)
        assertNull(character.armorClass)
        assertEquals("", character.notes)
    }

    @Test
    fun `invalid or foreign json is rejected`() {
        assertNull(PresetJson.fromJson(null))
        assertNull(PresetJson.fromJson(""))
        assertNull(PresetJson.fromJson("not json"))
        assertNull(PresetJson.fromJson("""{"foo": 1}"""))
        assertNull(
            PresetJson.fromJson(
                """{"format": "another-app", "characters": []}"""
            )
        )
    }

    @Test
    fun `json without format field is accepted for compatibility`() {
        val raw = """
            {
              "characters": [
                {"id": "a", "name": "Гоблин", "dexterityModifier": 2}
              ]
            }
        """.trimIndent()

        val restored = PresetJson.fromJson(raw)

        assertNotNull(restored)
        assertEquals("Гоблин", restored!!.characters.single().name)
    }

    @Test
    fun `invalid entries are skipped and values are normalized`() {
        val characters = JSONArray().apply {
            put(JSONObject().put("id", "blank").put("name", "   "))
            put(
                JSONObject()
                    .put("id", "goblin")
                    .put("name", "Гоблин")
                    .put("dexterityModifier", 2)
                    .put("hp", -5)
                    .put("armorClass", 99_999)
            )
            put(JSONObject().put("id", "orc").put("name", "Орк").put("dexterityModifier", 2))
            put(JSONObject().put("id", "orc-2").put("name", "орк").put("dexterityModifier", 4))
        }
        val groups = JSONArray().apply {
            put(JSONObject().put("id", "blank-group").put("name", " "))
            put(
                JSONObject()
                    .put("id", "group")
                    .put("name", "Отряд")
                    .put("memberIds", JSONArray().put("goblin").put("goblin"))
            )
        }
        val raw = JSONObject()
            .put("format", PresetJson.FORMAT)
            .put("version", PresetJson.VERSION)
            .put("characters", characters)
            .put("groups", groups)
            .toString()

        val restored = PresetJson.fromJson(raw)!!

        assertEquals(2, restored.characters.size)
        val goblin = restored.characters.first { it.name == "Гоблин" }
        assertEquals(0, goblin.hp)
        assertEquals(9_999, goblin.armorClass)
        // Дубликат имени без учёта регистра: побеждает последняя запись.
        val orc = restored.characters.single { it.name.equals("Орк", ignoreCase = true) }
        assertEquals("орк", orc.name)
        assertEquals(4, orc.dexterityModifier)
        assertEquals(1, restored.groups.size)
        assertEquals(listOf("goblin"), restored.groups.single().memberIds)
    }
}
