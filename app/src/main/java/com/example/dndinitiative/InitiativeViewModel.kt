package com.example.dndinitiative

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.dndinitiative.data.CombatStateJson
import com.example.dndinitiative.data.PresetJson
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.CombatantRoll
import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.PresetLibrary
import com.example.dndinitiative.model.PresetMergeResult
import com.example.dndinitiative.model.PresetSaveResult
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class InitiativeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences =
        application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<CombatState> = _state.asStateFlow()

    private val _presets = MutableStateFlow(loadPresets())
    val presets: StateFlow<PresetLibrary> = _presets.asStateFlow()

    private val _rollEvents = MutableSharedFlow<List<CombatantRoll>>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val rollEvents: SharedFlow<List<CombatantRoll>> = _rollEvents.asSharedFlow()

    fun addCombatant(name: String, initiative: Int) {
        if (name.isBlank()) return
        update { it.addCombatant(name, initiative) }
    }

    fun addCombatants(combatants: List<Combatant>) {
        if (combatants.isEmpty() || combatants.all { it.name.isBlank() }) return
        update { it.addCombatants(combatants) }
    }

    fun rerollCombatant(id: String) {
        val outcome = _state.value.rerollCombatantWithOutcome(id)
        if (outcome.rolls.isEmpty()) return
        applyState(outcome.state)
        _rollEvents.tryEmit(outcome.rolls)
    }

    fun rerollAll() {
        if (_state.value.combatants.isEmpty()) return
        val outcome = _state.value.rerollAllWithOutcome()
        if (outcome.rolls.isEmpty()) return
        applyState(outcome.state)
        _rollEvents.tryEmit(outcome.rolls)
    }

    fun updateCombatantModifiers(id: String, dexterityModifier: Int, otherBonus: Int) {
        update { it.updateCombatantModifiers(id, dexterityModifier, otherBonus) }
    }

    fun updateCombatant(
        id: String,
        name: String,
        initiative: Int,
        dexterityModifier: Int,
        otherBonus: Int,
        hp: Int?,
        armorClass: Int?,
        notes: String
    ) {
        update {
            it.updateCombatant(
                id = id,
                name = name,
                initiative = initiative,
                dexterityModifier = dexterityModifier,
                otherBonus = otherBonus,
                hp = hp,
                armorClass = armorClass,
                notes = notes
            )
        }
    }

    fun addEffect(
        combatantId: String,
        name: String,
        polarity: EffectPolarity,
        kind: EffectKind,
        durationTurns: Int
    ) {
        update { it.addEffect(combatantId, name, polarity, kind, durationTurns) }
    }

    fun removeEffect(combatantId: String, effectId: String) {
        update { it.removeEffect(combatantId, effectId) }
    }

    fun adjustExhaustion(combatantId: String, effectId: String, delta: Int) {
        if (delta == 0) return
        update { it.adjustExhaustion(combatantId, effectId, delta) }
    }

    fun nextTurn() {
        update { it.nextTurn() }
    }

    fun removeCombatant(id: String) {
        update { it.removeCombatant(id) }
    }

    fun clearAll() {
        if (_state.value.combatants.isEmpty()) return
        update { it.clearAll() }
    }

    /** Сохраняет персонажа; совпадение по имени обновляет существующий пресет. */
    fun saveCharacterPreset(preset: CharacterPreset): PresetSaveResult {
        val change = _presets.value.upsertCharacter(preset)
        if (change.result != PresetSaveResult.INVALID) {
            applyPresets(change.library)
        }
        return change.result
    }

    fun deleteCharacterPreset(id: String) {
        applyPresets(_presets.value.deleteCharacter(id))
    }

    /** Сохраняет группу; совпадение по имени обновляет существующую группу. */
    fun saveGroupPreset(group: GroupPreset): PresetSaveResult {
        val change = _presets.value.upsertGroup(group)
        if (change.result != PresetSaveResult.INVALID) {
            applyPresets(change.library)
        }
        return change.result
    }

    fun deleteGroupPreset(id: String) {
        applyPresets(_presets.value.deleteGroup(id))
    }

    /** Сериализует текущие пресеты для экспорта в файл. */
    fun exportPresets(): String = PresetJson.toJson(_presets.value)

    /** Разбирает импортируемый JSON; null означает, что файл не подходит. */
    fun parsePresetImport(raw: String): PresetLibrary? = PresetJson.fromJson(raw)

    /** Сливает импортированную библиотеку с текущей и сохраняет результат. */
    fun importPresets(imported: PresetLibrary): PresetMergeResult {
        val result = _presets.value.merge(imported)
        applyPresets(result.library)
        return result
    }

    private fun update(transform: (CombatState) -> CombatState) {
        applyState(transform(_state.value))
    }

    private fun applyState(updated: CombatState) {
        _state.value = updated
        preferences.edit()
            .putString(KEY_COMBAT_STATE, CombatStateJson.toJson(updated))
            .apply()
    }

    private fun applyPresets(updated: PresetLibrary) {
        _presets.value = updated
        preferences.edit()
            .putString(KEY_PRESETS, PresetJson.toJson(updated))
            .apply()
    }

    private fun loadState(): CombatState =
        CombatStateJson.fromJson(preferences.getString(KEY_COMBAT_STATE, null)) ?: CombatState()

    private fun loadPresets(): PresetLibrary =
        PresetJson.fromJson(preferences.getString(KEY_PRESETS, null)) ?: PresetLibrary()

    private companion object {
        const val PREFERENCES_NAME = "initiative_tracker"
        const val KEY_COMBAT_STATE = "combat_state"
        const val KEY_PRESETS = "character_presets"
    }
}
