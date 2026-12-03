package com.example.dndinitiative.model

/**
 * Категория существа для подбора аватарки по имени участника.
 *
 * Поиск идёт по русским и английским корням без учёта регистра. Этого достаточно
 * для имён вида «Гоблин», «Гоблин-лучник», «Goblin Archer» или «Дракон».
 */
enum class CreatureType(vararg val keywords: String) {
    GOBLIN("гоблин", "goblin", "хобгоблин", "hobgoblin"),
    ORC("орк", "orc"),
    ELF("эльф", "elf", "дроу", "drow"),
    DWARF("дварф", "дворф", "dwarf", "гном", "gnome"),
    DRAGON("дракон", "dragon", "вирм", "wyrm", "драконорожден", "dragonborn"),
    SKELETON("скелет", "skeleton", "костяной", "bone"),
    ZOMBIE("зомби", "zombie", "гуль", "ghoul", "нежить", "undead", "мертвец"),
    WOLF("волк", "wolf", "варг", "warg", "волколак", "werewolf"),
    BEAR("медвед", "bear"),
    SPIDER("паук", "spider", "арахн", "arachnid"),
    TROLL("тролл", "troll"),
    HUMAN("человек", "люд", "human"),
    ADVENTURER;

    companion object {
        /** Возвращает категорию по имени или ADVENTURER, если совпадений нет. */
        fun resolve(name: String): CreatureType {
            val normalized = name.lowercase().replace('ё', 'е')
            return entries.firstOrNull { type ->
                type.keywords.any { keyword -> normalized.contains(keyword) }
            } ?: ADVENTURER
        }
    }
}
