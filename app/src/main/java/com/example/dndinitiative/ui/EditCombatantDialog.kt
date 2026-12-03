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
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.MAX_NAME_LENGTH

private val EditInitiativeInput = Regex("^-?\\d{0,4}$")

/** Редактирование имени, инициативы, бонусов, HP, AC и заметок участника. */
@Composable
fun EditCombatantDialog(
    combatant: Combatant,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        initiative: Int,
        dexterityModifier: Int,
        otherBonus: Int,
        hp: Int?,
        armorClass: Int?,
        notes: String
    ) -> Unit
) {
    var name by rememberSaveable(combatant.id) {
        mutableStateOf(combatant.name)
    }
    var initiativeText by rememberSaveable(combatant.id) {
        mutableStateOf(combatant.initiative.toString())
    }
    var dexterityText by rememberSaveable(combatant.id) {
        mutableStateOf(formatBonusInput(combatant.dexterityModifier))
    }
    var otherBonusText by rememberSaveable(combatant.id) {
        mutableStateOf(formatBonusInput(combatant.otherBonus))
    }
    var hpText by rememberSaveable(combatant.id) {
        mutableStateOf(formatProfileStat(combatant.hp))
    }
    var acText by rememberSaveable(combatant.id) {
        mutableStateOf(formatProfileStat(combatant.armorClass))
    }
    var notes by rememberSaveable(combatant.id) {
        mutableStateOf(combatant.notes)
    }

    val cleanName = name.trim()
    val initiative = initiativeText.toIntOrNull()
    val dexterityModifier = parseProfileBonus(dexterityText)
    val otherBonus = parseProfileBonus(otherBonusText)
    val statsValid = isProfileStatValid(hpText) && isProfileStatValid(acText)
    val canSave = cleanName.isNotEmpty() &&
        initiative != null &&
        dexterityModifier != null &&
        otherBonus != null &&
        statsValid

    val signToggleLabel = stringResource(R.string.sign_toggle)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.edit_combatant_title),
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
                    onValueChange = { if (it.length <= MAX_NAME_LENGTH) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.name_label)) },
                    placeholder = { Text(stringResource(R.string.name_hint)) },
                    singleLine = true,
                    isError = cleanName.isEmpty(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    value = initiativeText,
                    onValueChange = { input ->
                        if (input.length <= 5 && input.matches(EditInitiativeInput)) {
                            initiativeText = input
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.initiative_label)) },
                    placeholder = { Text(stringResource(R.string.initiative_hint)) },
                    singleLine = true,
                    isError = initiative == null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditBonusField(
                        value = dexterityText,
                        onValueChange = {
                            if (it.length <= 4 && it.matches(ProfileBonusInput)) {
                                dexterityText = it
                            }
                        },
                        label = stringResource(R.string.dexterity_modifier_label),
                        placeholder = stringResource(R.string.dexterity_modifier_hint),
                        isError = dexterityModifier == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = {
                            dexterityText = toggleProfileBonusSign(dexterityText)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EditBonusField(
                        value = otherBonusText,
                        onValueChange = {
                            if (it.length <= 4 && it.matches(ProfileBonusInput)) {
                                otherBonusText = it
                            }
                        },
                        label = stringResource(R.string.other_bonus_label),
                        placeholder = stringResource(R.string.other_bonus_hint),
                        isError = otherBonus == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = {
                            otherBonusText = toggleProfileBonusSign(otherBonusText)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                ProfileStatsFields(
                    hpText = hpText,
                    onHpChange = { hpText = it },
                    acText = acText,
                    onAcChange = { acText = it }
                )

                ProfileNotesField(
                    value = notes,
                    onValueChange = { notes = it }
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
                if (initiative == null) {
                    Text(
                        text = stringResource(R.string.initiative_error),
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
                if (canSave) {
                    Text(
                        text = stringResource(R.string.edit_combatant_hint),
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
                    val targetInitiative = initiative
                    val dex = dexterityModifier
                    val other = otherBonus
                    if (
                        targetName.isNotEmpty() &&
                        targetInitiative != null &&
                        dex != null &&
                        other != null &&
                        statsValid
                    ) {
                        onSave(
                            targetName,
                            targetInitiative,
                            dex,
                            other,
                            parseProfileStat(hpText),
                            parseProfileStat(acText),
                            notes
                        )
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
private fun EditBonusField(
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
            imeAction = ImeAction.Done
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
