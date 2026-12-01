package com.example.dndinitiative

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.dndinitiative.data.CombatStateJson
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class InitiativeViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences =
        application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<CombatState> = _state.asStateFlow()

    fun addCombatant(name: String, initiative: Int) {
        if (name.isBlank()) return
        update { it.addCombatant(name, initiative) }
    }

    fun addCombatants(combatants: List<Combatant>) {
        if (combatants.isEmpty() || combatants.all { it.name.isBlank() }) return
        update { it.addCombatants(combatants) }
    }

    fun rerollCombatant(id: String) {
        update { it.rerollCombatant(id) }
    }

    fun rerollAll() {
        if (_state.value.combatants.isEmpty()) return
        update { it.rerollAll() }
    }

    fun updateCombatantModifiers(id: String, dexterityModifier: Int, otherBonus: Int) {
        update { it.updateCombatantModifiers(id, dexterityModifier, otherBonus) }
    }

    fun updateCombatant(
        id: String,
        name: String,
        initiative: Int,
        dexterityModifier: Int,
        otherBonus: Int
    ) {
        update {
            it.updateCombatant(id, name, initiative, dexterityModifier, otherBonus)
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

    private fun update(transform: (CombatState) -> CombatState) {
        val updated = transform(_state.value)
        _state.value = updated
        preferences.edit()
            .putString(KEY_COMBAT_STATE, CombatStateJson.toJson(updated))
            .apply()
    }

    private fun loadState(): CombatState =
        CombatStateJson.fromJson(preferences.getString(KEY_COMBAT_STATE, null)) ?: CombatState()

    private companion object {
        const val PREFERENCES_NAME = "initiative_tracker"
        const val KEY_COMBAT_STATE = "combat_state"
    }
}
