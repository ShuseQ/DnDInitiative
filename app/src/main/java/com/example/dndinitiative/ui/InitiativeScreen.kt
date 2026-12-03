package com.example.dndinitiative.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.CombatEffect
import com.example.dndinitiative.model.CombatState
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.CombatantRoll
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.PresetLibrary
import com.example.dndinitiative.model.PresetMergeResult
import com.example.dndinitiative.model.PresetSaveResult
import com.example.dndinitiative.ui.theme.DndInitiativeTheme
import com.example.dndinitiative.ui.theme.TurnOutline
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InitiativeScreen(
    state: CombatState,
    onAddCombatants: (List<Combatant>) -> Unit,
    onRollAll: () -> Unit,
    onRollCombatant: (String) -> Unit,
    onUpdateCombatant: (
        id: String,
        name: String,
        initiative: Int,
        dexterityModifier: Int,
        otherBonus: Int,
        hp: Int?,
        armorClass: Int?,
        notes: String
    ) -> Unit,
    onAddEffect: (
        combatantId: String,
        name: String,
        polarity: EffectPolarity,
        kind: EffectKind,
        durationTurns: Int
    ) -> Unit,
    onRemoveEffect: (combatantId: String, effectId: String) -> Unit,
    onAdjustExhaustion: (combatantId: String, effectId: String, delta: Int) -> Unit,
    onNextTurn: () -> Unit,
    onRemoveCombatant: (String) -> Unit,
    onClearAll: () -> Unit,
    presets: PresetLibrary = PresetLibrary(),
    onSaveCharacterPreset: (CharacterPreset) -> PresetSaveResult = {
        PresetSaveResult.INVALID
    },
    onDeleteCharacterPreset: (String) -> Unit = {},
    onSaveGroupPreset: (GroupPreset) -> PresetSaveResult = {
        PresetSaveResult.INVALID
    },
    onDeleteGroupPreset: (String) -> Unit = {},
    onExportPresets: () -> String = { "{}" },
    onParsePresetImport: (String) -> PresetLibrary? = { null },
    onImportPresets: (PresetLibrary) -> PresetMergeResult = {
        PresetMergeResult(PresetLibrary(), 0, 0, 0, 0)
    },
    rollEvents: Flow<List<CombatantRoll>> = emptyFlow(),
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var editingCombatantId by rememberSaveable { mutableStateOf<String?>(null) }
    var savingPresetForId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailedRolls by remember { mutableStateOf<List<CombatantRoll>?>(null) }
    val editingCombatant = editingCombatantId?.let { id ->
        state.combatants.firstOrNull { it.id == id }
    }
    val savingPresetFor = savingPresetForId?.let { id ->
        state.combatants.firstOrNull { it.id == id }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(rollEvents) {
        rollEvents.collect { rolls ->
            if (rolls.isEmpty()) return@collect

            snackbarHostState.currentSnackbarData?.dismiss()
            val visibleRolls = rolls.take(MAX_ROLLS_IN_SNACKBAR)
            val message = buildString {
                visibleRolls.forEachIndexed { index, combatantRoll ->
                    if (index > 0) append('\n')
                    append(
                        context.getString(
                            R.string.roll_breakdown_with_name,
                            combatantRoll.combatantName,
                            combatantRoll.roll.d20,
                            formatBonusValue(combatantRoll.roll.dexterityModifier),
                            formatBonusValue(combatantRoll.roll.otherBonus),
                            combatantRoll.roll.total
                        )
                    )
                }
                val hiddenCount = rolls.size - visibleRolls.size
                if (hiddenCount > 0) {
                    append('\n')
                    append(context.getString(R.string.roll_more, hiddenCount))
                }
            }

            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (rolls.size > visibleRolls.size) {
                    context.getString(R.string.roll_details)
                } else {
                    null
                },
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                detailedRolls = rolls
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.screen_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showPresets = true }) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = stringResource(R.string.presets_title)
                        )
                    }
                    if (state.combatants.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.clear_all)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.add_character)
                )
            }
        },
        bottomBar = {
            NextTurnBar(state = state, onNextTurn = onNextTurn)
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        if (state.combatants.isEmpty()) {
            EmptyState(
                onAddClick = { showAddDialog = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 28.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
            ) {
                RoundPanel(
                    state = state,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.turn_order),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = pluralStringResource(
                            R.plurals.participants_count,
                            state.combatants.size,
                            state.combatants.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onRollAll,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_d20),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.roll_all_d20))
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    itemsIndexed(
                        items = state.combatants,
                        key = { _, combatant -> combatant.id }
                    ) { index, combatant ->
                        CombatantCard(
                            combatant = combatant,
                            position = index + 1,
                            isCurrent = index == state.currentIndex,
                            onRoll = { onRollCombatant(combatant.id) },
                            onEditCombatant = { editingCombatantId = combatant.id },
                            onSavePreset = { savingPresetForId = combatant.id },
                            onAddEffect = { name, polarity, kind, durationTurns ->
                                onAddEffect(
                                    combatant.id,
                                    name,
                                    polarity,
                                    kind,
                                    durationTurns
                                )
                            },
                            onRemoveEffect = { effectId ->
                                onRemoveEffect(combatant.id, effectId)
                            },
                            onAdjustExhaustion = { effectId, delta ->
                                onAdjustExhaustion(combatant.id, effectId, delta)
                            },
                            onRemove = { onRemoveCombatant(combatant.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCombatantDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { combatants ->
                onAddCombatants(combatants)
                showAddDialog = false
            },
            presets = presets.characters,
            onSavePreset = onSaveCharacterPreset
        )
    }

    if (editingCombatant != null) {
        EditCombatantDialog(
            combatant = editingCombatant,
            onDismiss = { editingCombatantId = null },
            onSave = { name, initiative, dexterityModifier, otherBonus, hp, armorClass, notes ->
                onUpdateCombatant(
                    editingCombatant.id,
                    name,
                    initiative,
                    dexterityModifier,
                    otherBonus,
                    hp,
                    armorClass,
                    notes
                )
                editingCombatantId = null
            }
        )
    }

    if (savingPresetFor != null) {
        val initialPreset = remember(savingPresetFor.id) {
            CharacterPreset(
                name = savingPresetFor.name,
                dexterityModifier = savingPresetFor.dexterityModifier,
                otherBonus = savingPresetFor.otherBonus,
                hp = savingPresetFor.hp,
                armorClass = savingPresetFor.armorClass,
                notes = savingPresetFor.notes
            )
        }
        CharacterPresetDialog(
            initial = initialPreset,
            title = stringResource(R.string.presets_save_title),
            onDismiss = { savingPresetForId = null },
            onSave = { preset ->
                val result = onSaveCharacterPreset(preset)
                if (result != PresetSaveResult.INVALID) {
                    val message = context.getString(
                        if (result == PresetSaveResult.CREATED) {
                            R.string.presets_saved_created
                        } else {
                            R.string.presets_saved_updated
                        },
                        preset.name
                    )
                    scope.launch { snackbarHostState.showSnackbar(message) }
                }
                result
            }
        )
    }

    if (showPresets) {
        PresetsScreen(
            presets = presets,
            onDismiss = { showPresets = false },
            onSaveCharacterPreset = onSaveCharacterPreset,
            onDeleteCharacterPreset = onDeleteCharacterPreset,
            onSaveGroupPreset = onSaveGroupPreset,
            onDeleteGroupPreset = onDeleteGroupPreset,
            onAddCombatants = onAddCombatants,
            onExportPresets = onExportPresets,
            onParsePresetImport = onParsePresetImport,
            onImportPresets = onImportPresets
        )
    }

    if (showClearDialog) {
        ClearAllDialog(
            onDismiss = { showClearDialog = false },
            onConfirm = {
                showClearDialog = false
                onClearAll()
            }
        )
    }

    if (detailedRolls != null) {
        RollDetailsDialog(
            rolls = detailedRolls.orEmpty(),
            onDismiss = { detailedRolls = null }
        )
    }
}

@Composable
private fun RollDetailsDialog(
    rolls: List<CombatantRoll>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.roll_results_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = rolls, key = { it.combatantId }) { combatantRoll ->
                    Column {
                        Text(
                            text = combatantRoll.combatantName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.roll_breakdown,
                                combatantRoll.roll.d20,
                                formatBonusValue(combatantRoll.roll.dexterityModifier),
                                formatBonusValue(combatantRoll.roll.otherBonus),
                                combatantRoll.roll.total
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun ClearAllDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.clear_all_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(R.string.clear_all_text),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.clear_all_confirm),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun RoundPanel(state: CombatState, modifier: Modifier = Modifier) {
    val current = state.currentCombatant ?: state.combatants.firstOrNull() ?: return

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.round_upper),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                )
                Text(
                    text = state.round.toString(),
                    style = MaterialTheme.typography.displayMedium
                )
            }
            Spacer(Modifier.width(18.dp))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(56.dp)
                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f))
            )
            Spacer(Modifier.width(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.current_turn),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                )
                Text(
                    text = current.name,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.initiative_value, current.initiative),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun CombatantCard(
    combatant: Combatant,
    position: Int,
    isCurrent: Boolean,
    onRoll: () -> Unit,
    onEditCombatant: () -> Unit,
    onSavePreset: () -> Unit,
    onAddEffect: (
        name: String,
        polarity: EffectPolarity,
        kind: EffectKind,
        durationTurns: Int
    ) -> Unit,
    onRemoveEffect: (effectId: String) -> Unit,
    onAdjustExhaustion: (effectId: String, delta: Int) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isCurrent) 2.dp else 0.dp
        ),
        border = if (isCurrent) BorderStroke(2.dp, TurnOutline) else null
    ) {
        Column {
            Row(
                modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CombatantAvatar(
                    name = combatant.name,
                    initiative = combatant.initiative,
                    isCurrent = isCurrent
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = combatant.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isCurrent) {
                            stringResource(R.string.active_turn)
                        } else {
                            stringResource(R.string.position_in_queue, position)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                if (isCurrent) {
                    Surface(
                        shape = CircleShape,
                        color = TurnOutline.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = stringResource(R.string.turn_badge),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }

            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEditCombatant,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.modifiers_summary,
                            formatBonusValue(combatant.dexterityModifier),
                            formatBonusValue(combatant.otherBonus)
                        ),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.edit_bonuses),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(
                    onClick = onRoll,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_d20),
                        contentDescription = stringResource(
                            R.string.roll_character_d20,
                            combatant.name
                        ),
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onSavePreset,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = stringResource(
                            R.string.save_preset_action,
                            combatant.name
                        ),
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(
                            R.string.delete_character,
                            combatant.name
                        ),
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            val hp = combatant.hp
            val armorClass = combatant.armorClass
            if (hp != null || armorClass != null) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hp != null) {
                        StatChip(text = stringResource(R.string.hp_short, hp))
                    }
                    if (armorClass != null) {
                        StatChip(text = stringResource(R.string.ac_short, armorClass))
                    }
                }
            }

            CombatEffectsSection(
                combatant = combatant,
                onAddEffect = onAddEffect,
                onRemoveEffect = onRemoveEffect,
                onAdjustExhaustion = onAdjustExhaustion,
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun StatChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmptyState(onAddClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.dp, MaterialTheme.colorScheme.secondary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "20",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.d20_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_text),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onAddClick,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_first_character))
        }
    }
}

@Composable
private fun NextTurnBar(state: CombatState, onNextTurn: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (state.combatants.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            R.string.turn_progress,
                            state.turnNumber,
                            state.combatants.size
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.round_number, state.round),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Button(
                onClick = onNextTurn,
                enabled = state.combatants.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = if (state.isLastTurn) {
                        Icons.Default.Refresh
                    } else {
                        Icons.AutoMirrored.Filled.ArrowForward
                    },
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (state.isLastTurn) {
                        stringResource(R.string.next_round)
                    } else {
                        stringResource(R.string.next_turn)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

private val previewState = CombatState(
    combatants = listOf(
        Combatant(
            id = "1",
            name = "Арториус",
            initiative = 21,
            dexterityModifier = 4,
            effects = listOf(
                CombatEffect(
                    name = "Благословение",
                    polarity = EffectPolarity.POSITIVE,
                    remainingTurns = 3
                ),
                CombatEffect(
                    name = "Истощение",
                    polarity = EffectPolarity.NEGATIVE,
                    kind = EffectKind.EXHAUSTION,
                    remainingTurns = 0,
                    level = 2
                )
            )
        ),
        Combatant(id = "2", name = "Лираэль", initiative = 17, dexterityModifier = 3),
        Combatant(
            id = "3",
            name = "Гром",
            initiative = 14,
            dexterityModifier = 1,
            effects = listOf(
                CombatEffect(
                    name = "Отравленный",
                    polarity = EffectPolarity.NEGATIVE,
                    remainingTurns = 2
                )
            )
        ),
        Combatant(id = "4", name = "Гоблин-лучник", initiative = 9, dexterityModifier = 4)
    ),
    currentIndex = 1,
    round = 2
)

private const val MAX_ROLLS_IN_SNACKBAR = 5

private fun formatBonusValue(value: Int): String =
    if (value > 0) "+$value" else value.toString()

@Preview(showBackground = true, backgroundColor = 0xFFF6F0E4, heightDp = 800)
@Composable
private fun InitiativeScreenPreview() {
    DndInitiativeTheme(darkTheme = false) {
        InitiativeScreen(
            state = previewState,
            onAddCombatants = {},
            onRollAll = {},
            onRollCombatant = {},
            onUpdateCombatant = { _, _, _, _, _, _, _, _ -> },
            onAddEffect = { _, _, _, _, _ -> },
            onRemoveEffect = { _, _ -> },
            onAdjustExhaustion = { _, _, _ -> },
            onNextTurn = {},
            onRemoveCombatant = {},
            onClearAll = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F0E4, heightDp = 800)
@Composable
private fun EmptyStatePreview() {
    DndInitiativeTheme(darkTheme = false) {
        InitiativeScreen(
            state = CombatState(),
            onAddCombatants = {},
            onRollAll = {},
            onRollCombatant = {},
            onUpdateCombatant = { _, _, _, _, _, _, _, _ -> },
            onAddEffect = { _, _, _, _, _ -> },
            onRemoveEffect = { _, _ -> },
            onAdjustExhaustion = { _, _, _ -> },
            onNextTurn = {},
            onRemoveCombatant = {},
            onClearAll = {}
        )
    }
}
