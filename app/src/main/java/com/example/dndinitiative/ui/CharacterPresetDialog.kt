package com.example.dndinitiative.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.MAX_NAME_LENGTH
import com.example.dndinitiative.model.PresetSaveResult

/**
 * Создание и редактирование профиля персонажа.
 *
 * Используется и в разделе пресетов, и для сохранения участника прямо из боя.
 */
@Composable
fun CharacterPresetDialog(
    initial: CharacterPreset,
    title: String,
    onDismiss: () -> Unit,
    onSave: (CharacterPreset) -> PresetSaveResult
) {
    var name by rememberSaveable(initial.id) { mutableStateOf(initial.name) }
    var dexterityText by rememberSaveable(initial.id) {
        mutableStateOf(formatBonusInput(initial.dexterityModifier))
    }
    var otherBonusText by rememberSaveable(initial.id) {
        mutableStateOf(formatBonusInput(initial.otherBonus))
    }
    var hpText by rememberSaveable(initial.id) {
        mutableStateOf(formatProfileStat(initial.hp))
    }
    var acText by rememberSaveable(initial.id) {
        mutableStateOf(formatProfileStat(initial.armorClass))
    }
    var notes by rememberSaveable(initial.id) { mutableStateOf(initial.notes) }
    var saveFailed by rememberSaveable(initial.id) { mutableStateOf(false) }

    val cleanName = name.trim()
    val dexterityModifier = parseProfileBonus(dexterityText)
    val otherBonus = parseProfileBonus(otherBonusText)
    val statsValid = isProfileStatValid(hpText) && isProfileStatValid(acText)
    val canSave = cleanName.isNotEmpty() &&
        dexterityModifier != null &&
        otherBonus != null &&
        statsValid

    val signToggleLabel = stringResource(R.string.sign_toggle)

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
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    label = { Text(stringResource(R.string.name_label)) },
                    placeholder = { Text(stringResource(R.string.name_hint)) },
                    singleLine = true,
                    isError = cleanName.isEmpty(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PresetBonusField(
                        value = dexterityText,
                        onValueChange = {
                            if (it.length <= 4 && it.matches(ProfileBonusInput)) {
                                dexterityText = it
                                saveFailed = false
                            }
                        },
                        label = stringResource(R.string.dexterity_modifier_label),
                        placeholder = stringResource(R.string.dexterity_modifier_hint),
                        isError = dexterityModifier == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = { dexterityText = toggleProfileBonusSign(dexterityText) },
                        modifier = Modifier.weight(1f)
                    )
                    PresetBonusField(
                        value = otherBonusText,
                        onValueChange = {
                            if (it.length <= 4 && it.matches(ProfileBonusInput)) {
                                otherBonusText = it
                                saveFailed = false
                            }
                        },
                        label = stringResource(R.string.other_bonus_label),
                        placeholder = stringResource(R.string.other_bonus_hint),
                        isError = otherBonus == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = { otherBonusText = toggleProfileBonusSign(otherBonusText) },
                        modifier = Modifier.weight(1f)
                    )
                }

                ProfileStatsFields(
                    hpText = hpText,
                    onHpChange = {
                        hpText = it
                        saveFailed = false
                    },
                    acText = acText,
                    onAcChange = {
                        acText = it
                        saveFailed = false
                    }
                )

                ProfileNotesField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        saveFailed = false
                    }
                )

                Text(
                    text = stringResource(R.string.profile_optional_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (cleanName.isEmpty()) {
                    Text(
                        text = stringResource(R.string.name_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (dexterityModifier == null || otherBonus == null) {
                    Text(
                        text = stringResource(R.string.bonus_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (saveFailed) {
                    Text(
                        text = stringResource(R.string.presets_save_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (canSave) {
                    Text(
                        text = stringResource(R.string.presets_save_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val targetName = cleanName
                    val dex = dexterityModifier
                    val other = otherBonus
                    if (targetName.isEmpty() || dex == null || other == null || !statsValid) {
                        saveFailed = true
                        return@TextButton
                    }
                    val result = onSave(
                        CharacterPreset(
                            id = initial.id,
                            name = targetName,
                            dexterityModifier = dex,
                            otherBonus = other,
                            hp = parseProfileStat(hpText),
                            armorClass = parseProfileStat(acText),
                            notes = notes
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
private fun PresetBonusField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isError: Boolean,
    signToggleLabel: String,
    onToggleSign: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Next
        ),
        trailingIcon = {
            TextButton(
                onClick = onToggleSign,
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.semantics {
                    contentDescription = signToggleLabel
                }
            ) {
                Text(
                    text = "±",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    )
}
