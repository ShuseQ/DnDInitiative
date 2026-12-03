package com.example.dndinitiative.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.PresetLibrary
import com.example.dndinitiative.model.PresetMergeResult
import com.example.dndinitiative.model.PresetSaveResult
import com.example.dndinitiative.model.rollInitiative
import kotlinx.coroutines.launch

private const val MAX_IMPORT_CHARS = 2_000_000
private const val EXPORT_FILE_NAME = "dnd-initiative-presets.json"
private val ManualInitiativeInput = Regex("^-?\\d{0,4}$")

/**
 * Полноэкранный раздел пресетов.
 *
 * Позволяет искать, создавать и редактировать персонажей и группы, добавлять
 * несколько записей в бой одним действием, а также импортировать и
 * экспортировать библиотеку в JSON.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetsScreen(
    presets: PresetLibrary,
    onDismiss: () -> Unit,
    onSaveCharacterPreset: (CharacterPreset) -> PresetSaveResult,
    onDeleteCharacterPreset: (String) -> Unit,
    onSaveGroupPreset: (GroupPreset) -> PresetSaveResult,
    onDeleteGroupPreset: (String) -> Unit,
    onAddCombatants: (List<Combatant>) -> Unit,
    onExportPresets: () -> String,
    onParsePresetImport: (String) -> PresetLibrary?,
    onImportPresets: (PresetLibrary) -> PresetMergeResult
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCharacterIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedGroupIds by remember { mutableStateOf(emptySet<String>()) }
    var characterEditor by remember { mutableStateOf<CharacterPreset?>(null) }
    var groupEditor by remember { mutableStateOf<GroupPreset?>(null) }
    var characterToDelete by remember { mutableStateOf<CharacterPreset?>(null) }
    var groupToDelete by remember { mutableStateOf<GroupPreset?>(null) }
    var pendingAdd by remember { mutableStateOf<List<CharacterPreset>?>(null) }
    var manualAdd by remember { mutableStateOf<List<CharacterPreset>?>(null) }
    var pendingImport by remember { mutableStateOf<PresetLibrary?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun showMessage(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val success = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(onExportPresets().toByteArray(Charsets.UTF_8))
                } ?: error("Cannot open output stream")
            }.isSuccess
            showMessage(
                context.getString(
                    if (success) R.string.presets_export_success else R.string.presets_export_error
                )
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
            }.getOrNull()

            if (text == null || text.length > MAX_IMPORT_CHARS) {
                showMessage(context.getString(R.string.presets_import_error))
            } else {
                val parsed = onParsePresetImport(text)
                if (parsed == null) {
                    showMessage(context.getString(R.string.presets_import_error))
                } else {
                    pendingImport = parsed
                }
            }
        }
    }

    val filteredCharacters = remember(presets.characters, query) {
        val normalized = query.trim()
        if (normalized.isEmpty()) {
            presets.characters
        } else {
            presets.characters.filter { it.name.contains(normalized, ignoreCase = true) }
        }
    }

    val filteredGroups = remember(presets, query) {
        val normalized = query.trim()
        if (normalized.isEmpty()) {
            presets.groups
        } else {
            presets.groups.filter { group ->
                group.name.contains(normalized, ignoreCase = true) ||
                    presets.membersOf(group).any {
                        it.name.contains(normalized, ignoreCase = true)
                    }
            }
        }
    }

    val selectedCharacters = (
        presets.characters.filter { it.id in selectedCharacterIds } +
            presets.groups
                .filter { it.id in selectedGroupIds }
                .flatMap { presets.membersOf(it) }
        ).distinctBy { it.id }
    val selectedCount = selectedCharacters.size

    fun addCharacters(characters: List<CharacterPreset>, initiatives: List<Int>?) {
        if (characters.isEmpty()) return
        val combatants = characters.mapIndexed { index, preset ->
            val initiative = initiatives?.getOrNull(index)
                ?: rollInitiative(
                    dexterityModifier = preset.dexterityModifier,
                    otherBonus = preset.otherBonus
                ).total
            preset.toCombatant(initiative)
        }
        onAddCombatants(combatants)
        selectedCharacterIds = emptySet()
        selectedGroupIds = emptySet()
        pendingAdd = null
        manualAdd = null
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.presets_title),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = stringResource(R.string.presets_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.presets_close)
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { exportLauncher.launch(EXPORT_FILE_NAME) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = stringResource(R.string.presets_export)
                                )
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = stringResource(R.string.presets_more)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(stringResource(R.string.presets_import))
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            importLauncher.launch(
                                                arrayOf(
                                                    "application/json",
                                                    "text/plain",
                                                    "application/octet-stream"
                                                )
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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
                        onClick = {
                            if (selectedTab == 0) {
                                characterEditor = CharacterPreset(name = "")
                            } else {
                                groupEditor = GroupPreset(name = "", memberIds = emptyList())
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(
                                if (selectedTab == 0) {
                                    R.string.presets_new_character
                                } else {
                                    R.string.presets_new_group
                                }
                            )
                        )
                    }
                },
                bottomBar = {
                    if (selectedCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Button(
                                    onClick = { pendingAdd = selectedCharacters },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            R.string.presets_add_selected,
                                            selectedCount
                                        )
                                    )
                                }
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Text(
                                    text = stringResource(R.string.presets_characters_tab) +
                                        " (${presets.characters.size})"
                                )
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    text = stringResource(R.string.presets_groups_tab) +
                                        " (${presets.groups.size})"
                                )
                            }
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text(stringResource(R.string.presets_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(
                                            R.string.presets_clear_search
                                        )
                                    )
                                }
                            }
                        },
                        singleLine = true
                    )

                    Box(modifier = Modifier.weight(1f)) {
                        if (selectedTab == 0) {
                            CharactersTab(
                                presets = presets,
                                filtered = filteredCharacters,
                                selectedIds = selectedCharacterIds,
                                onToggle = { id ->
                                    selectedCharacterIds = if (id in selectedCharacterIds) {
                                        selectedCharacterIds - id
                                    } else {
                                        selectedCharacterIds + id
                                    }
                                },
                                onEdit = { characterEditor = it },
                                onDelete = { characterToDelete = it },
                                onCreate = { characterEditor = CharacterPreset(name = "") }
                            )
                        } else {
                            GroupsTab(
                                presets = presets,
                                filtered = filteredGroups,
                                selectedIds = selectedGroupIds,
                                onToggle = { id ->
                                    selectedGroupIds = if (id in selectedGroupIds) {
                                        selectedGroupIds - id
                                    } else {
                                        selectedGroupIds + id
                                    }
                                },
                                onEdit = { groupEditor = it },
                                onDelete = { groupToDelete = it },
                                onCreate = {
                                    groupEditor = GroupPreset(name = "", memberIds = emptyList())
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val editingCharacter = characterEditor
    if (editingCharacter != null) {
        val isNew = presets.character(editingCharacter.id) == null
        CharacterPresetDialog(
            initial = editingCharacter,
            title = stringResource(
                if (isNew) R.string.presets_new_character else R.string.presets_edit_character
            ),
            onDismiss = { characterEditor = null },
            onSave = { preset ->
                val result = onSaveCharacterPreset(preset)
                if (result != PresetSaveResult.INVALID) {
                    showMessage(
                        context.getString(
                            if (result == PresetSaveResult.CREATED) {
                                R.string.presets_saved_created
                            } else {
                                R.string.presets_saved_updated
                            },
                            preset.name
                        )
                    )
                }
                result
            }
        )
    }

    val editingGroup = groupEditor
    if (editingGroup != null) {
        val isNew = presets.group(editingGroup.id) == null
        GroupPresetDialog(
            initial = editingGroup,
            characters = presets.characters,
            title = stringResource(
                if (isNew) R.string.presets_new_group else R.string.presets_edit_group
            ),
            onDismiss = { groupEditor = null },
            onSave = { group ->
                val result = onSaveGroupPreset(group)
                if (result != PresetSaveResult.INVALID) {
                    showMessage(
                        context.getString(
                            if (result == PresetSaveResult.CREATED) {
                                R.string.presets_group_saved_created
                            } else {
                                R.string.presets_group_saved_updated
                            },
                            group.name
                        )
                    )
                }
                result
            }
        )
    }

    val deletingCharacter = characterToDelete
    if (deletingCharacter != null) {
        AlertDialog(
            onDismissRequest = { characterToDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.presets_delete_character_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.presets_delete_character_text,
                        deletingCharacter.name
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCharacterPreset(deletingCharacter.id)
                        selectedCharacterIds = selectedCharacterIds - deletingCharacter.id
                        characterToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.presets_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { characterToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val deletingGroup = groupToDelete
    if (deletingGroup != null) {
        AlertDialog(
            onDismissRequest = { groupToDelete = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.presets_delete_group_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.presets_delete_group_text,
                        deletingGroup.name
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGroupPreset(deletingGroup.id)
                        selectedGroupIds = selectedGroupIds - deletingGroup.id
                        groupToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.presets_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { groupToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val importing = pendingImport
    if (importing != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.presets_import_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.presets_import_text,
                        importing.characters.size,
                        importing.groups.size
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val result = onImportPresets(importing)
                        pendingImport = null
                        showMessage(
                            context.getString(
                                R.string.presets_import_success,
                                result.charactersAdded,
                                result.charactersUpdated,
                                result.groupsAdded,
                                result.groupsUpdated
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.presets_import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val adding = pendingAdd
    if (adding != null) {
        PresetAddModeDialog(
            characters = adding,
            onDismiss = { pendingAdd = null },
            onRoll = { addCharacters(adding, initiatives = null) },
            onManual = {
                pendingAdd = null
                manualAdd = adding
            }
        )
    }

    val manual = manualAdd
    if (manual != null) {
        ManualInitiativeDialog(
            characters = manual,
            onDismiss = { manualAdd = null },
            onConfirm = { initiatives -> addCharacters(manual, initiatives) }
        )
    }
}

@Composable
private fun CharactersTab(
    presets: PresetLibrary,
    filtered: List<CharacterPreset>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onEdit: (CharacterPreset) -> Unit,
    onDelete: (CharacterPreset) -> Unit,
    onCreate: () -> Unit
) {
    when {
        presets.characters.isEmpty() -> {
            PresetsEmptyState(
                title = stringResource(R.string.presets_empty_characters),
                text = stringResource(R.string.presets_empty_characters_hint),
                actionLabel = stringResource(R.string.presets_new_character),
                onAction = onCreate
            )
        }

        filtered.isEmpty() -> {
            PresetsEmptyState(
                title = stringResource(R.string.presets_no_results),
                text = stringResource(R.string.presets_no_results_hint)
            )
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = filtered, key = { it.id }) { preset ->
                    CharacterPresetRow(
                        preset = preset,
                        selected = preset.id in selectedIds,
                        onToggle = { onToggle(preset.id) },
                        onEdit = { onEdit(preset) },
                        onDelete = { onDelete(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupsTab(
    presets: PresetLibrary,
    filtered: List<GroupPreset>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onEdit: (GroupPreset) -> Unit,
    onDelete: (GroupPreset) -> Unit,
    onCreate: () -> Unit
) {
    when {
        presets.groups.isEmpty() -> {
            PresetsEmptyState(
                title = stringResource(R.string.presets_empty_groups),
                text = stringResource(R.string.presets_empty_groups_hint),
                actionLabel = stringResource(R.string.presets_new_group),
                onAction = onCreate
            )
        }

        filtered.isEmpty() -> {
            PresetsEmptyState(
                title = stringResource(R.string.presets_no_results),
                text = stringResource(R.string.presets_no_results_hint)
            )
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items = filtered, key = { it.id }) { group ->
                    GroupPresetRow(
                        group = group,
                        presets = presets,
                        selected = group.id in selectedIds,
                        onToggle = { onToggle(group.id) },
                        onEdit = { onEdit(group) },
                        onDelete = { onDelete(group) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterPresetRow(
    preset: CharacterPreset,
    selected: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, top = 8.dp, end = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
            CreatureAvatar(name = preset.name, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                PresetMetaLine(preset = preset)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.presets_more)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.presets_edit)) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.presets_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupPresetRow(
    group: GroupPreset,
    presets: PresetLibrary,
    selected: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, top = 8.dp, end = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
            CreatureAvatar(name = group.name, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                GroupMetaLine(group = group, library = presets)
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.presets_more)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.presets_edit)) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.presets_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetsEmptyState(
    title: String,
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun PresetAddModeDialog(
    characters: List<CharacterPreset>,
    onDismiss: () -> Unit,
    onRoll: () -> Unit,
    onManual: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.presets_add_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.presets_add_text, characters.size),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = characters.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onRoll) {
                Text(stringResource(R.string.presets_add_roll))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onManual) {
                    Text(stringResource(R.string.presets_add_manual))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}

@Composable
private fun ManualInitiativeDialog(
    characters: List<CharacterPreset>,
    onDismiss: () -> Unit,
    onConfirm: (List<Int>) -> Unit
) {
    var values by remember { mutableStateOf(List(characters.size) { "" }) }
    val initiatives = values.map { it.toIntOrNull() }
    val canConfirm = initiatives.all { it != null }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.presets_manual_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.presets_manual_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                characters.forEachIndexed { index, preset ->
                    OutlinedTextField(
                        value = values[index],
                        onValueChange = { input ->
                            if (input.length <= 5 && input.matches(ManualInitiativeInput)) {
                                values = values.toMutableList().also { it[index] = input }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text(
                                text = preset.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        isError = values[index].isNotEmpty() && initiatives[index] == null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )
                }
                if (!canConfirm && values.any { it.isNotEmpty() }) {
                    Text(
                        text = stringResource(R.string.presets_manual_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (canConfirm) {
                        onConfirm(initiatives.map { requireNotNull(it) })
                    }
                },
                enabled = canConfirm
            ) {
                Text(stringResource(R.string.add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun CharacterPreset.toCombatant(initiative: Int): Combatant = Combatant(
    name = name,
    initiative = initiative,
    dexterityModifier = dexterityModifier,
    otherBonus = otherBonus,
    hp = hp,
    armorClass = armorClass,
    notes = notes
)
