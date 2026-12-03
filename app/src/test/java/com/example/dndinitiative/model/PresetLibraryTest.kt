package com.example.dndinitiative.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetLibraryTest {

    @Test
    fun `upsert character creates then updates by name ignoring case`() {
        val created = PresetLibrary().upsertCharacter(
            CharacterPreset(
                id = "a",
                name = "  Арториус  ",
                dexterityModifier = 3,
                otherBonus = -1,
                hp = 30,
                armorClass = 16,
                notes = "Паладин"
            )
        )

        assertEquals(PresetSaveResult.CREATED, created.result)
        val character = created.library.characters.single()
        assertEquals("a", character.id)
        assertEquals("Арториус", character.name)
        assertEquals(30, character.hp)
        assertEquals(16, character.armorClass)
        assertEquals("Паладин", character.notes)

        val updated = created.library.upsertCharacter(
            CharacterPreset(
                id = "b",
                name = "арториус",
                dexterityModifier = 5,
                otherBonus = 2,
                hp = 40,
                armorClass = 18,
                notes = "Новые заметки"
            )
        )

        assertEquals(PresetSaveResult.UPDATED, updated.result)
        val single = updated.library.characters.single()
        assertEquals("a", single.id)
        assertEquals(5, single.dexterityModifier)
        assertEquals(2, single.otherBonus)
        assertEquals(40, single.hp)
        assertEquals(18, single.armorClass)
        assertEquals("Новые заметки", single.notes)
    }

    @Test
    fun `blank character and group names are rejected`() {
        val library = PresetLibrary()

        assertEquals(
            PresetSaveResult.INVALID,
            library.upsertCharacter(CharacterPreset(name = "   ")).result
        )
        assertEquals(
            PresetSaveResult.INVALID,
            library.upsertGroup(GroupPreset(name = "   ")).result
        )
    }

    @Test
    fun `deleting a character removes it from all groups`() {
        val library = PresetLibrary(
            characters = listOf(
                CharacterPreset(id = "a", name = "Арториус"),
                CharacterPreset(id = "b", name = "Лираэль")
            ),
            groups = listOf(
                GroupPreset(id = "g1", name = "Отряд", memberIds = listOf("a", "b")),
                GroupPreset(id = "g2", name = "Дозор", memberIds = listOf("a"))
            )
        )

        val updated = library.deleteCharacter("a")

        assertEquals(listOf("b"), updated.characters.map { it.id })
        assertEquals(listOf("b"), updated.groups.first { it.id == "g1" }.memberIds)
        assertTrue(updated.groups.first { it.id == "g2" }.memberIds.isEmpty())
    }

    @Test
    fun `group members resolve in saved order and skip missing characters`() {
        val library = PresetLibrary(
            characters = listOf(
                CharacterPreset(id = "a", name = "Арториус"),
                CharacterPreset(id = "b", name = "Лираэль")
            ),
            groups = listOf(
                GroupPreset(
                    id = "g",
                    name = "Отряд",
                    memberIds = listOf("b", "missing", "a")
                )
            )
        )

        assertEquals(
            listOf("b", "a"),
            library.membersOf(library.groups.single()).map { it.id }
        )
    }

    @Test
    fun `upsert group filters unknown members and updates by name`() {
        val base = PresetLibrary(
            characters = listOf(
                CharacterPreset(id = "a", name = "Арториус"),
                CharacterPreset(id = "b", name = "Лираэль")
            )
        )

        val created = base.upsertGroup(
            GroupPreset(id = "g", name = "Отряд", memberIds = listOf("a", "unknown"))
        )

        assertEquals(PresetSaveResult.CREATED, created.result)
        assertEquals(listOf("a"), created.library.groups.single().memberIds)

        val updated = created.library.upsertGroup(
            GroupPreset(id = "new-id", name = "отряд", memberIds = listOf("b", "a"))
        )

        assertEquals(PresetSaveResult.UPDATED, updated.result)
        val group = updated.library.groups.single()
        assertEquals("g", group.id)
        assertEquals(listOf("b", "a"), group.memberIds)
    }

    @Test
    fun `merge updates matching records and remaps group members`() {
        val existing = PresetLibrary(
            characters = listOf(
                CharacterPreset(id = "old-a", name = "Арториус", dexterityModifier = 2, hp = 20)
            ),
            groups = listOf(
                GroupPreset(id = "old-g", name = "Отряд", memberIds = listOf("old-a"))
            )
        )
        val imported = PresetLibrary(
            characters = listOf(
                CharacterPreset(
                    id = "new-a",
                    name = "арториус",
                    dexterityModifier = 5,
                    hp = 30
                ),
                CharacterPreset(id = "new-b", name = "Лираэль", dexterityModifier = 3)
            ),
            groups = listOf(
                GroupPreset(
                    id = "new-g",
                    name = "отряд",
                    memberIds = listOf("new-a", "new-b")
                ),
                GroupPreset(
                    id = "new-g2",
                    name = "Новая группа",
                    memberIds = listOf("new-b")
                )
            )
        )

        val result = existing.merge(imported)

        assertEquals(1, result.charactersAdded)
        assertEquals(1, result.charactersUpdated)
        assertEquals(1, result.groupsAdded)
        assertEquals(1, result.groupsUpdated)

        val arthur = result.library.characters.first { it.name == "Арториус" }
        assertEquals("old-a", arthur.id)
        assertEquals(5, arthur.dexterityModifier)
        assertEquals(30, arthur.hp)

        val lirael = result.library.characters.first { it.name == "Лираэль" }
        val updatedGroup = result.library.groups.first { it.name == "Отряд" }
        assertEquals("old-g", updatedGroup.id)
        assertEquals(listOf("old-a", lirael.id), updatedGroup.memberIds)

        val newGroup = result.library.groups.first { it.name == "Новая группа" }
        assertEquals(listOf(lirael.id), newGroup.memberIds)
    }

    @Test
    fun `merge keeps references to existing characters and drops unknown ones`() {
        val existing = PresetLibrary(
            characters = listOf(
                CharacterPreset(id = "a", name = "Арториус"),
                CharacterPreset(id = "b", name = "Лираэль")
            )
        )
        val imported = PresetLibrary(
            groups = listOf(
                GroupPreset(
                    id = "g",
                    name = "Отряд",
                    memberIds = listOf("a", "unknown", "b")
                )
            )
        )

        val result = existing.merge(imported)

        assertEquals(0, result.charactersAdded)
        assertEquals(0, result.charactersUpdated)
        assertEquals(1, result.groupsAdded)
        assertEquals(listOf("a", "b"), result.library.groups.single().memberIds)
    }
}
