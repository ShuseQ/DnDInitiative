package com.example.dndinitiative.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.MAX_NAME_LENGTH
import com.example.dndinitiative.model.PresetSaveResult

/** Создание и редактирование группы из сохранённых персонажей. */
@Composable
fun GroupPresetDialog(
    initial: GroupPreset,
    characters: List<CharacterPreset>,
    title: String,
    onDismiss: () -> Unit,
    onSave: (GroupPreset) -> PresetSaveResult
) {
    var name by rememberSaveable(initial.id) { mutableStateOf(initial.name) }
    var selectedIds by remember(initial.id) {
        mutableStateOf(
            initial.memberIds
                .filter { id -> characters.any { it.id == id } }
                .toSet()
        )
    }
    var query by rememberSaveable(initial.id) { mutableStateOf("") }
    var saveFailed by rememberSaveable(initial.id) { mutableStateOf(false) }

    val filtered = remember(characters, query) {
        val normalized = query.trim()
        if (normalized.isEmpty()) {
            characters
        } else {
            characters.filter { it.name.contains(normalized, ignoreCase = true) }
        }
    }
    val cleanName = name.trim()
    val canSave = cleanName.isNotEmpty() && selectedIds.isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        if (input.length <= MAX_NAME_LENGTH) {
                            name = input
                            saveFailed = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.presets_group_name_label)) },
                    placeholder = { Text(stringResource(R.string.presets_group_name_hint)) },
                    singleLine = true,
                    isError = cleanName.isEmpty(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.presets_group_members),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = stringResource(
                            R.string.presets_group_selected_count,
                            selectedIds.size
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.presets_group_members_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                if (characters.isEmpty()) {
                    Text(
                        text = stringResource(R.string.presets_group_members_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.presets_group_search_hint)) },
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
                                        contentDescription = stringResource(R.string.presets_clear_search)
                                    )
                                }
                            }
                        },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(items = filtered, key = { it.id }) { preset ->
                            GroupMemberRow(
                                preset = preset,
                                selected = preset.id in selectedIds,
                                onToggle = {
                                    selectedIds = if (preset.id in selectedIds) {
                                        selectedIds - preset.id
                                    } else {
                                        selectedIds + preset.id
                                    }
                                    saveFailed = false
                                }
                            )
                        }
                    }
                }

                if (cleanName.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.name_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (selectedIds.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.presets_group_members_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (saveFailed) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.presets_save_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!canSave) {
                        saveFailed = true
                        return@TextButton
                    }
                    val result = onSave(
                        GroupPreset(
                            id = initial.id,
                            name = cleanName,
                            memberIds = characters
                                .filter { it.id in selectedIds }
                                .map { it.id }
                        )
                    )
                    if (result == PresetSaveResult.INVALID) {
                        saveFailed = true
                    } else {
                        onDismiss()
                    }
                },
                enabled = canSave
            ) {
                Text(stringResource(R.string.save))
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
private fun GroupMemberRow(
    preset: CharacterPreset,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() }
            )
            CreatureAvatar(name = preset.name, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                PresetMetaLine(preset = preset, modifier = Modifier.padding(top = 1.dp))
            }
        }
    }
}
