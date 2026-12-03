package com.example.dndinitiative.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.InitiativeRoll
import com.example.dndinitiative.model.MAX_NAME_LENGTH
import com.example.dndinitiative.model.PresetSaveResult
import com.example.dndinitiative.model.rollInitiative

private const val MAX_QUANTITY = 20

private val InitiativeInput = Regex("^-?\\d{0,4}$")

/**
 * Сохраняем результаты броска при повороте экрана, чтобы пользователь
 * не потерял пачку бросков для NPC.
 */
private val RollListSaver = Saver<List<InitiativeRoll>, ArrayList<Int>>(
    save = { rolls ->
        ArrayList<Int>(rolls.size * 3).apply {
            rolls.forEach { roll ->
                add(roll.d20)
                add(roll.dexterityModifier)
                add(roll.otherBonus)
            }
        }
    },
    restore = { values ->
        values.chunked(3).mapNotNull { chunk ->
            if (chunk.size == 3 && chunk[0] in 1..20) {
                InitiativeRoll(
                    d20 = chunk[0],
                    dexterityModifier = chunk[1],
                    otherBonus = chunk[2]
                )
            } else {
                null
            }
        }
    }
)

/**
 * Добавление участника вручную или броском d20.
 *
 * При количестве больше одного создаётся группа одинаковых NPC:
 * каждому бросается свой d20, а к имени добавляется порядковый номер.
 * Профиль можно заполнить из сохранённого пресета или сохранить как пресет.
 */
@Composable
fun AddCombatantDialog(
    onDismiss: () -> Unit,
    onAdd: (List<Combatant>) -> Unit,
    presets: List<CharacterPreset> = emptyList(),
    onSavePreset: (CharacterPreset) -> PresetSaveResult = { PresetSaveResult.INVALID }
) {
    var name by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableIntStateOf(1) }
    var initiativeText by rememberSaveable { mutableStateOf("") }
    var dexterityText by rememberSaveable { mutableStateOf("") }
    var otherBonusText by rememberSaveable { mutableStateOf("") }
    var hpText by rememberSaveable { mutableStateOf("") }
    var acText by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var rolls by rememberSaveable(stateSaver = RollListSaver) {
        mutableStateOf(emptyList<InitiativeRoll>())
    }
    var showPresetPicker by rememberSaveable { mutableStateOf(false) }
    var presetFeedback by rememberSaveable { mutableStateOf<String?>(null) }

    val initiative = initiativeText.toIntOrNull()
    val dexterityModifier = parseProfileBonus(dexterityText)
    val otherBonus = parseProfileBonus(otherBonusText)
    val hp = parseProfileStat(hpText)
    val armorClass = parseProfileStat(acText)
    val bonusesValid = dexterityModifier != null && otherBonus != null
    val statsValid = isProfileStatValid(hpText) && isProfileStatValid(acText)
    val rollsReady = rolls.isNotEmpty() && rolls.size == quantity

    val nameFocusRequester = remember { FocusRequester() }
    val dexterityFocusRequester = remember { FocusRequester() }
    val otherBonusFocusRequester = remember { FocusRequester() }
    val initiativeFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val signToggleLabel = stringResource(R.string.sign_toggle)
    val decreaseQuantityLabel = stringResource(R.string.decrease_quantity)
    val increaseQuantityLabel = stringResource(R.string.increase_quantity)

    val canAdd = name.isNotBlank() &&
        bonusesValid &&
        statsValid &&
        (rollsReady || initiative != null)
    val canRoll = name.isNotBlank() && bonusesValid
    val canSavePreset = name.isNotBlank() && bonusesValid && statsValid

    fun clearRolls() {
        if (rolls.isNotEmpty()) {
            rolls = emptyList()
            if (quantity == 1) {
                initiativeText = ""
            }
        }
    }

    fun updateDexterity(input: String) {
        if (input.length <= 4 && input.matches(ProfileBonusInput)) {
            clearRolls()
            dexterityText = input
            presetFeedback = null
        }
    }

    fun updateOtherBonus(input: String) {
        if (input.length <= 4 && input.matches(ProfileBonusInput)) {
            clearRolls()
            otherBonusText = input
            presetFeedback = null
        }
    }

    fun updateQuantity(newQuantity: Int) {
        val clamped = newQuantity.coerceIn(1, MAX_QUANTITY)
        if (clamped == quantity) return
        clearRolls()
        quantity = clamped
    }

    fun rollAll() {
        val dex = dexterityModifier ?: return
        val other = otherBonus ?: return
        if (name.isBlank()) return

        val newRolls = List(quantity) {
            rollInitiative(dexterityModifier = dex, otherBonus = other)
        }
        rolls = newRolls
        initiativeText = if (quantity == 1) newRolls.single().total.toString() else ""
        keyboard?.hide()
        focusManager.clearFocus()
    }

    fun reroll(index: Int) {
        val dex = dexterityModifier ?: return
        val other = otherBonus ?: return
        if (index !in rolls.indices) return

        val updated = rolls.toMutableList()
        updated[index] = rollInitiative(dexterityModifier = dex, otherBonus = other)
        rolls = updated
        if (quantity == 1) {
            initiativeText = updated[index].total.toString()
        }
    }

    fun applyPreset(preset: CharacterPreset) {
        name = preset.name
        dexterityText = formatBonusInput(preset.dexterityModifier)
        otherBonusText = formatBonusInput(preset.otherBonus)
        hpText = formatProfileStat(preset.hp)
        acText = formatProfileStat(preset.armorClass)
        notes = preset.notes
        presetFeedback = null
        clearRolls()
    }

    fun savePreset() {
        val dex = dexterityModifier ?: return
        val other = otherBonus ?: return
        if (name.isBlank() || !statsValid) return

        val result = onSavePreset(
            CharacterPreset(
                name = name.trim(),
                dexterityModifier = dex,
                otherBonus = other,
                hp = hp,
                armorClass = armorClass,
                notes = notes
            )
        )
        presetFeedback = when (result) {
            PresetSaveResult.CREATED -> "created"
            PresetSaveResult.UPDATED -> "updated"
            PresetSaveResult.INVALID -> "invalid"
        }
    }

    fun submit() {
        val baseName = name.trim()
        if (baseName.isEmpty() || !bonusesValid || !statsValid) return
        val dex = dexterityModifier ?: return
        val other = otherBonus ?: return

        val combatants = if (rollsReady) {
            rolls.mapIndexed { index, roll ->
                Combatant(
                    name = participantName(baseName, index, quantity),
                    initiative = roll.total,
                    dexterityModifier = dex,
                    otherBonus = other,
                    hp = hp,
                    armorClass = armorClass,
                    notes = notes.trim()
                )
            }
        } else {
            val manualInitiative = initiative ?: return
            List(quantity) { index ->
                Combatant(
                    name = participantName(baseName, index, quantity),
                    initiative = manualInitiative,
                    dexterityModifier = dex,
                    otherBonus = other,
                    hp = hp,
                    armorClass = armorClass,
                    notes = notes.trim()
                )
            }
        }

        keyboard?.hide()
        focusManager.clearFocus()
        onAdd(combatants)
    }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    val feedbackText = when (presetFeedback) {
        "created" -> stringResource(R.string.presets_saved_inline)
        "updated" -> stringResource(R.string.presets_updated_inline)
        "invalid" -> stringResource(R.string.presets_save_error)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.new_character),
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
                    onValueChange = {
                        if (it.length <= MAX_NAME_LENGTH) {
                            name = it
                            presetFeedback = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocusRequester),
                    label = { Text(stringResource(R.string.name_label)) },
                    placeholder = { Text(stringResource(R.string.name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { dexterityFocusRequester.requestFocus() }
                    )
                )

                OutlinedButton(
                    onClick = { showPresetPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = presets.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.presets_pick))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.quantity_label),
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (quantity > 1) {
                            Text(
                                text = stringResource(R.string.quantity_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { updateQuantity(quantity - 1) },
                        enabled = quantity > 1,
                        modifier = Modifier.semantics {
                            contentDescription = decreaseQuantityLabel
                        }
                    ) {
                        Text(
                            text = "−",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    Text(
                        text = quantity.toString(),
                        modifier = Modifier.widthIn(min = 28.dp),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = { updateQuantity(quantity + 1) },
                        enabled = quantity < MAX_QUANTITY,
                        modifier = Modifier.semantics {
                            contentDescription = increaseQuantityLabel
                        }
                    ) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BonusField(
                        value = dexterityText,
                        onValueChange = { updateDexterity(it) },
                        label = stringResource(R.string.dexterity_modifier_label),
                        placeholder = stringResource(R.string.dexterity_modifier_hint),
                        isError = dexterityModifier == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = { updateDexterity(toggleProfileBonusSign(dexterityText)) },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(dexterityFocusRequester),
                        imeAction = ImeAction.Next,
                        onImeAction = { otherBonusFocusRequester.requestFocus() }
                    )
                    BonusField(
                        value = otherBonusText,
                        onValueChange = { updateOtherBonus(it) },
                        label = stringResource(R.string.other_bonus_label),
                        placeholder = stringResource(R.string.other_bonus_hint),
                        isError = otherBonus == null,
                        signToggleLabel = signToggleLabel,
                        onToggleSign = { updateOtherBonus(toggleProfileBonusSign(otherBonusText)) },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(otherBonusFocusRequester),
                        imeAction = ImeAction.Next,
                        onImeAction = { initiativeFocusRequester.requestFocus() }
                    )
                }

                if (dexterityModifier == null || otherBonus == null) {
                    Text(
                        text = stringResource(R.string.bonus_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = stringResource(R.string.bonus_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                ProfileStatsFields(
                    hpText = hpText,
                    onHpChange = {
                        hpText = it
                        presetFeedback = null
                    },
                    acText = acText,
                    onAcChange = {
                        acText = it
                        presetFeedback = null
                    }
                )

                ProfileNotesField(
                    value = notes,
                    onValueChange = {
                        notes = it
                        presetFeedback = null
                    }
                )

                Text(
                    text = stringResource(R.string.profile_optional_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { savePreset() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canSavePreset,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.presets_save))
                }

                if (feedbackText != null) {
                    Text(
                        text = feedbackText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (presetFeedback == "invalid") {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = initiativeText,
                        onValueChange = { input ->
                            if (input.length <= 5 && input.matches(InitiativeInput)) {
                                initiativeText = input
                                if (rolls.isNotEmpty()) rolls = emptyList()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(initiativeFocusRequester),
                        label = { Text(stringResource(R.string.initiative_label)) },
                        placeholder = { Text(stringResource(R.string.initiative_hint)) },
                        singleLine = true,
                        isError = initiativeText.isNotEmpty() && initiative == null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() })
                    )
                    Button(
                        onClick = { rollAll() },
                        enabled = canRoll,
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text(
                            text = stringResource(
                                if (rollsReady) R.string.reroll else R.string.roll_d20
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (initiativeText.isNotEmpty() && initiative == null) {
                    Text(
                        text = stringResource(R.string.initiative_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (rollsReady) {
                    if (quantity == 1) {
                        SingleRollResult(roll = rolls.single())
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.roll_results_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            rolls.forEachIndexed { index, roll ->
                                BatchRollRow(
                                    name = participantName(name.trim(), index, quantity),
                                    roll = roll,
                                    onReroll = { reroll(index) }
                                )
                            }
                        }
                    }
                } else if (quantity > 1 && initiative != null) {
                    Text(
                        text = stringResource(R.string.batch_manual_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { submit() }, enabled = canAdd) {
                Text(
                    text = if (quantity > 1) {
                        stringResource(R.string.add_n, quantity)
                    } else {
                        stringResource(R.string.add)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (showPresetPicker) {
        PresetPickerDialog(
            presets = presets,
            onDismiss = { showPresetPicker = false },
            onSelect = { preset ->
                applyPreset(preset)
                showPresetPicker = false
            }
        )
    }
}

@Composable
private fun BonusField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    isError: Boolean,
    signToggleLabel: String,
    onToggleSign: () -> Unit,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {}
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
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction() },
            onNext = { onImeAction() }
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

@Composable
private fun SingleRollResult(roll: InitiativeRoll) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = stringResource(R.string.roll_result_title),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.roll_total, roll.total),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(Modifier.height(4.dp))
            RollBreakdown(roll = roll)
        }
    }
}

@Composable
private fun BatchRollRow(
    name: String,
    roll: InitiativeRoll,
    onReroll: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, end = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                RollBreakdown(roll = roll)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = roll.total.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onReroll) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.reroll),
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun RollBreakdown(roll: InitiativeRoll) {
    Text(
        text = stringResource(
            R.string.roll_breakdown,
            roll.d20,
            formatBonusInput(roll.dexterityModifier),
            formatBonusInput(roll.otherBonus),
            roll.total
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

private fun participantName(baseName: String, index: Int, quantity: Int): String =
    if (quantity == 1) baseName else "$baseName ${index + 1}"
