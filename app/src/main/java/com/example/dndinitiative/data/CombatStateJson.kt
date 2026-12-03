package com.example.dndinitiative.data

import com.example.dndinitiative.model.CombatEffect
import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
import com.example.dndinitiative.model.MAX_EFFECT_NAME_LENGTH
import com.example.dndinitiative.model.MAX_EFFECT_TURNS
import com.example.dndinitiative.model.MAX_EXHAUSTION_LEVEL
import com.example.dndinitiative.model.MAX_NOTES_LENGTH
import com.example.dndinitiative.model.MAX_STAT_VALUE
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Простое JSON-хранилище состояния боя.
 * Используется SharedPreferences, чтобы список пережил перезапуск приложения.
 */
object CombatStateJson {

    fun toJson(state: CombatState): String = JSONObject().apply {
        put("round", state.round)
        put("currentIndex", state.currentIndex)
        put("combatants", JSONArray().apply {
            state.combatants.forEach { combatant ->
                put(JSONObject().apply {
                    put("id", combatant.id)
                    put("name", combatant.name)
                    put("initiative", combatant.initiative)
                    put("dexterityModifier", combatant.dexterityModifier)
                    put("otherBonus", combatant.otherBonus)
                    combatant.hp?.let { put("hp", it) }
                    combatant.armorClass?.let { put("armorClass", it) }
                    put("notes", combatant.notes)
                    put("effects", JSONArray().apply {
                        combatant.effects.forEach { effect ->
                            put(JSONObject().apply {
                                put("id", effect.id)
                                put("name", effect.name)
                                put("polarity", effect.polarity.name)
                                put("kind", effect.kind.name)
                                put("remainingTurns", effect.remainingTurns)
                                put("level", effect.level)
                            })
                        }
                    })
                })
            }
        })
    }.toString()

    fun fromJson(raw: String?): CombatState? {
        if (raw.isNullOrBlank()) return null

        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("combatants") ?: JSONArray()

            val combatants = buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        Combatant(
                            id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                            name = item.getString("name"),
                            initiative = item.getInt("initiative"),
                            dexterityModifier = item.optInt("dexterityModifier", 0),
                            otherBonus = item.optInt("otherBonus", 0),
                            hp = item.optNullableStat("hp"),
                            armorClass = item.optNullableStat("armorClass"),
                            notes = item.optString("notes").trim().take(MAX_NOTES_LENGTH),
                            effects = parseEffects(item)
                        )
                    )
                }
            }.sortedByDescending { it.initiative }

            val currentIndex = if (combatants.isEmpty()) {
                0
            } else {
                root.optInt("currentIndex", 0).coerceIn(0, combatants.lastIndex)
            }

            CombatState(
                combatants = combatants,
                currentIndex = currentIndex,
                round = root.optInt("round", 1).coerceAtLeast(1)
            )
        }.getOrNull()
    }

    private fun parseEffects(item: JSONObject): List<CombatEffect> {
        val effects = item.optJSONArray("effects") ?: return emptyList()
        return buildList {
            for (index in 0 until effects.length()) {
                val effect = effects.optJSONObject(index) ?: continue
                val name = effect.optString("name").trim().take(MAX_EFFECT_NAME_LENGTH)
                if (name.isEmpty()) continue

                val polarity = runCatching {
                    EffectPolarity.valueOf(effect.optString("polarity"))
                }.getOrDefault(EffectPolarity.NEGATIVE)
                val kind = runCatching {
                    EffectKind.valueOf(effect.optString("kind"))
                }.getOrDefault(EffectKind.TIMED)

                val restored = runCatching {
                    CombatEffect(
                        id = effect.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = name,
                        polarity = polarity,
                        kind = kind,
                        remainingTurns = if (kind == EffectKind.TIMED) {
                            effect.optInt("remainingTurns", 1)
                                .coerceIn(1, MAX_EFFECT_TURNS)
                        } else {
                            0
                        },
                        level = if (kind == EffectKind.EXHAUSTION) {
                            effect.optInt("level", 1)
                                .coerceIn(1, MAX_EXHAUSTION_LEVEL)
                        } else {
                            0
                        }
                    )
                }.getOrNull()

                if (restored != null) add(restored)
            }
        }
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
