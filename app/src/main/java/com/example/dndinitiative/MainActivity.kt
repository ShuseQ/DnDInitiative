package com.example.dndinitiative

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dndinitiative.ui.InitiativeScreen
import com.example.dndinitiative.ui.theme.DndInitiativeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DndInitiativeTheme {
                val viewModel: InitiativeViewModel = viewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val presets by viewModel.presets.collectAsStateWithLifecycle()

                InitiativeScreen(
                    state = state,
                    onAddCombatants = viewModel::addCombatants,
                    onRollAll = viewModel::rerollAll,
                    onRollCombatant = viewModel::rerollCombatant,
                    onUpdateCombatant = viewModel::updateCombatant,
                    onAddEffect = viewModel::addEffect,
                    onRemoveEffect = viewModel::removeEffect,
                    onAdjustExhaustion = viewModel::adjustExhaustion,
                    onNextTurn = viewModel::nextTurn,
                    onRemoveCombatant = viewModel::removeCombatant,
                    onClearAll = viewModel::clearAll,
                    presets = presets,
                    onSaveCharacterPreset = viewModel::saveCharacterPreset,
                    onDeleteCharacterPreset = viewModel::deleteCharacterPreset,
                    onSaveGroupPreset = viewModel::saveGroupPreset,
                    onDeleteGroupPreset = viewModel::deleteGroupPreset,
                    onExportPresets = viewModel::exportPresets,
                    onParsePresetImport = viewModel::parsePresetImport,
                    onImportPresets = viewModel::importPresets,
                    rollEvents = viewModel.rollEvents
                )
            }
        }
    }
}
