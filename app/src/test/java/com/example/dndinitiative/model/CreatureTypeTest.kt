package com.example.dndinitiative.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CreatureTypeTest {

    @Test
    fun `russian creature names resolve to avatars`() {
        assertEquals(CreatureType.GOBLIN, CreatureType.resolve("Гоблин"))
        assertEquals(CreatureType.ORC, CreatureType.resolve("Орк"))
        assertEquals(CreatureType.ELF, CreatureType.resolve("Эльфийка"))
        assertEquals(CreatureType.DWARF, CreatureType.resolve("Дварф"))
        assertEquals(CreatureType.DWARF, CreatureType.resolve("Гном"))
        assertEquals(CreatureType.HUMAN, CreatureType.resolve("Человек"))
        assertEquals(CreatureType.DRAGON, CreatureType.resolve("Дракон"))
        assertEquals(CreatureType.SKELETON, CreatureType.resolve("Скелет"))
        assertEquals(CreatureType.ZOMBIE, CreatureType.resolve("Зомби"))
        assertEquals(CreatureType.WOLF, CreatureType.resolve("Волк"))
        assertEquals(CreatureType.BEAR, CreatureType.resolve("Медведь"))
        assertEquals(CreatureType.SPIDER, CreatureType.resolve("Паук"))
        assertEquals(CreatureType.TROLL, CreatureType.resolve("Тролль"))
    }

    @Test
    fun `english names and compounds are recognized`() {
        assertEquals(CreatureType.GOBLIN, CreatureType.resolve("Goblin Archer"))
        assertEquals(CreatureType.ORC, CreatureType.resolve("ORC"))
        assertEquals(CreatureType.ELF, CreatureType.resolve("Elf"))
        assertEquals(CreatureType.DWARF, CreatureType.resolve("Dwarf"))
        assertEquals(CreatureType.DRAGON, CreatureType.resolve("Dragonborn paladin"))
        assertEquals(CreatureType.SKELETON, CreatureType.resolve("Skeleton"))
        assertEquals(CreatureType.ZOMBIE, CreatureType.resolve("Zombie"))
        assertEquals(CreatureType.WOLF, CreatureType.resolve("Wolf"))
        assertEquals(CreatureType.BEAR, CreatureType.resolve("Bear"))
        assertEquals(CreatureType.SPIDER, CreatureType.resolve("Spider"))
        assertEquals(CreatureType.TROLL, CreatureType.resolve("Troll"))
        assertEquals(CreatureType.HUMAN, CreatureType.resolve("Human"))
    }

    @Test
    fun `compound russian names use the matching root`() {
        assertEquals(CreatureType.GOBLIN, CreatureType.resolve("Гоблин-лучник"))
        assertEquals(CreatureType.GOBLIN, CreatureType.resolve("Хобгоблин"))
        assertEquals(CreatureType.ELF, CreatureType.resolve("Полуэльф"))
        assertEquals(CreatureType.BEAR, CreatureType.resolve("Медведёныш"))
        assertEquals(CreatureType.DRAGON, CreatureType.resolve("Драконорожденный паладин"))
    }

    @Test
    fun `unknown and empty names fall back to the adventurer`() {
        assertEquals(CreatureType.ADVENTURER, CreatureType.resolve("Арториус"))
        assertEquals(CreatureType.ADVENTURER, CreatureType.resolve("Гром"))
        assertEquals(CreatureType.ADVENTURER, CreatureType.resolve(""))
        assertEquals(CreatureType.ADVENTURER, CreatureType.resolve("   "))
    }

    @Test
    fun `leading and trailing spaces and case do not matter`() {
        assertEquals(CreatureType.GOBLIN, CreatureType.resolve("  ГОБЛИН  "))
    }
}
