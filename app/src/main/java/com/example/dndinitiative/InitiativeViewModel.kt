package com.example.dndinitiative

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.example.dndinitiative.data.CombatStateJson
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.CombatantRoll
import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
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
        applyState(transform(_state.value))
    }

    private fun applyState(updated: CombatState) {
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
