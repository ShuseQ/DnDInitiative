package com.example.dndinitiative.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CombatEffect
import com.example.dndinitiative.model.Combatant
import com.example.dndinitiative.model.EffectCatalog
import com.example.dndinitiative.model.EffectKind
import com.example.dndinitiative.model.EffectPolarity
import com.example.dndinitiative.model.EffectPreset
import com.example.dndinitiative.model.MAX_EFFECT_NAME_LENGTH
import com.example.dndinitiative.model.MAX_EFFECT_TURNS
import com.example.dndinitiative.model.MAX_EXHAUSTION_LEVEL
import com.example.dndinitiative.ui.theme.EffectNegativeContainerDark
import com.example.dndinitiative.ui.theme.EffectNegativeContainerLight
import com.example.dndinitiative.ui.theme.EffectNegativeContentDark
import com.example.dndinitiative.ui.theme.EffectNegativeContentLight
import com.example.dndinitiative.ui.theme.EffectPositiveContainerDark
import com.example.dndinitiative.ui.theme.EffectPositiveContainerLight
import com.example.dndinitiative.ui.theme.EffectPositiveContentDark
import com.example.dndinitiative.ui.theme.EffectPositiveContentLight

private const val CUSTOM_EFFECT_MARKER = "__custom_effect__"
private const val DEFAULT_DURATION = "3"

/**
 * Сворачиваемый блок эффектов на карточке участника.
 *
 * В свёрнутом виде видны только названия и остаток ходов. В развёрнутом —
 * активные эффекты и два отдельных списка: негативные состояния и положительные
 * баффы. Таймер уменьшается в конце хода носителя.
 */
@Composable
fun CombatEffectsSection(
    combatant: Combatant,
    onAddEffect: (
        name: String,
        polarity: EffectPolarity,
        kind: EffectKind,
        durationTurns: Int
    ) -> Unit,
    onRemoveEffect: (effectId: String) -> Unit,
    onAdjustExhaustion: (effectId: String, delta: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable(combatant.id) { mutableStateOf(false) }

    var negativeSelection by rememberSaveable(combatant.id) {
        mutableStateOf<String?>(null)
    }
    var negativeCustomName by rememberSaveable(combatant.id) { mutableStateOf("") }
    var negativeDuration by rememberSaveable(combatant.id) {
        mutableStateOf(DEFAULT_DURATION)
    }

    var positiveSelection by rememberSaveable(combatant.id) {
        mutableStateOf<String?>(null)
    }
    var positiveCustomName by rememberSaveable(combatant.id) { mutableStateOf("") }
    var positiveDuration by rememberSaveable(combatant.id) {
        mutableStateOf(DEFAULT_DURATION)
    }

    val darkPalette = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val negativeContainer = if (darkPalette) {
        EffectNegativeContainerDark
    } else {
        EffectNegativeContainerLight
    }
    val negativeContent = if (darkPalette) {
        EffectNegativeContentDark
    } else {
        EffectNegativeContentLight
    }
    val positiveContainer = if (darkPalette) {
        EffectPositiveContainerDark
    } else {
        EffectPositiveContainerLight
    }
    val positiveContent = if (darkPalette) {
        EffectPositiveContentDark
    } else {
        EffectPositiveContentLight
    }

    Column(modifier = modifier.fillMaxWidth()) {
        EffectsHeader(
            count = combatant.effects.size,
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )

        if (expanded) {
            if (combatant.effects.isEmpty()) {
                Text(
                    text = stringResource(R.string.effects_empty),
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    combatant.effects.forEach { effect ->
                        ActiveEffectRow(
                            effect = effect,
                            containerColor = if (effect.polarity == EffectPolarity.NEGATIVE) {
                                negativeContainer
                            } else {
                                positiveContainer
                            },
                            contentColor = if (effect.polarity == EffectPolarity.NEGATIVE) {
                                negativeContent
                            } else {
                                positiveContent
                            },
                            onRemove = { onRemoveEffect(effect.id) },
                            onAdjustExhaustion = { delta ->
                                onAdjustExhaustion(effect.id, delta)
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            EffectPicker(
                title = stringResource(R.string.effects_negative),
                subtitle = stringResource(R.string.effects_negative_hint),
                presets = EffectCatalog.negative,
                selection = negativeSelection,
                onSelectionChange = { negativeSelection = it },
                customName = negativeCustomName,
                onCustomNameChange = { negativeCustomName = it },
                durationText = negativeDuration,
                onDurationChange = { negativeDuration = it },
                containerColor = negativeContainer,
                contentColor = negativeContent,
                onAdd = { name, kind, durationTurns ->
                    onAddEffect(
                        name,
                        EffectPolarity.NEGATIVE,
                        kind,
                        durationTurns
                    )
                }
            )

            Spacer(Modifier.height(10.dp))

            EffectPicker(
                title = stringResource(R.string.effects_positive),
                subtitle = stringResource(R.string.effects_positive_hint),
                presets = EffectCatalog.positive,
                selection = positiveSelection,
                onSelectionChange = { positiveSelection = it },
                customName = positiveCustomName,
                onCustomNameChange = { positiveCustomName = it },
                durationText = positiveDuration,
                onDurationChange = { positiveDuration = it },
                containerColor = positiveContainer,
                contentColor = positiveContent,
                onAdd = { name, kind, durationTurns ->
                    onAddEffect(
                        name,
                        EffectPolarity.POSITIVE,
                        kind,
                        durationTurns
                    )
                }
            )

            Text(
                text = stringResource(R.string.effect_timer_hint),
                modifier = Modifier.padding(start = 4.dp, top = 10.dp, end = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (combatant.effects.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                combatant.effects.forEach { effect ->
                    EffectSummaryRow(
                        effect = effect,
                        containerColor = if (effect.polarity == EffectPolarity.NEGATIVE) {
                            negativeContainer
                        } else {
                            positiveContainer
                        },
                        contentColor = if (effect.polarity == EffectPolarity.NEGATIVE) {
                            negativeContent
                        } else {
                            positiveContent
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EffectsHeader(
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.effects_title_count, count),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = if (expanded) {
                Icons.Default.KeyboardArrowUp
            } else {
                Icons.Default.KeyboardArrowDown
            },
            contentDescription = stringResource(
                if (expanded) R.string.effects_collapse else R.string.effects_expand
            ),
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EffectSummaryRow(
    effect: CombatEffect,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = containerColor.copy(alpha = 0.62f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EffectDot(color = contentColor)
            Spacer(Modifier.width(7.dp))
            Text(
                text = effect.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = effectRemainingText(effect),
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.82f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ActiveEffectRow(
    effect: CombatEffect,
    containerColor: Color,
    contentColor: Color,
    onRemove: () -> Unit,
    onAdjustExhaustion: (Int) -> Unit
) {
    val removeLabel = stringResource(R.string.effect_remove, effect.name)
    val decreaseLabel = stringResource(R.string.effect_decrease_exhaustion)
    val increaseLabel = stringResource(R.string.effect_increase_exhaustion)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, top = 3.dp, end = 2.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EffectDot(color = contentColor)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = effect.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (effect.isExhaustion) {
                        stringResource(
                            R.string.effect_exhaustion_level_max,
                            effect.level,
                            MAX_EXHAUSTION_LEVEL
                        )
                    } else {
                        effectRemainingText(effect)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.78f)
                )
            }

            if (effect.isExhaustion) {
                IconButton(
                    onClick = { onAdjustExhaustion(-1) },
                    modifier = Modifier
                        .size(36.dp)
                        .semantics { contentDescription = decreaseLabel }
                ) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = effect.level.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor
                )
                IconButton(
                    onClick = { onAdjustExhaustion(1) },
                    enabled = effect.level < MAX_EXHAUSTION_LEVEL,
                    modifier = Modifier
                        .size(36.dp)
                        .semantics { contentDescription = increaseLabel }
                ) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = removeLabel,
                    modifier = Modifier.size(18.dp),
                    tint = contentColor.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun EffectDot(color: Color) {
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun effectRemainingText(effect: CombatEffect): String =
    if (effect.isExhaustion) {
        stringResource(R.string.effect_exhaustion_level, effect.level)
    } else {
        pluralStringResource(
            R.plurals.effect_turns_left,
            effect.remainingTurns,
            effect.remainingTurns
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EffectPicker(
    title: String,
    subtitle: String,
    presets: List<EffectPreset>,
    selection: String?,
    onSelectionChange: (String?) -> Unit,
    customName: String,
    onCustomNameChange: (String) -> Unit,
    durationText: String,
    onDurationChange: (String) -> Unit,
    containerColor: Color,
    contentColor: Color,
    onAdd: (name: String, kind: EffectKind, durationTurns: Int) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current

    val selectedPreset = presets.firstOrNull { it.name == selection }
    val isCustom = selection == CUSTOM_EFFECT_MARKER
    val isExhaustion = selectedPreset?.kind == EffectKind.EXHAUSTION
    val duration = durationText.toIntOrNull()
    val durationValid = duration != null && duration in 1..MAX_EFFECT_TURNS

    val canAdd = when {
        isExhaustion -> true
        selection == null -> false
        isCustom -> customName.isNotBlank() && durationValid
        else -> selectedPreset != null && durationValid
    }

    val customOption = stringResource(R.string.effect_custom_option)
    val displayValue = when {
        selection == null -> ""
        isCustom -> customOption
        else -> selectedPreset?.name.orEmpty()
    }

    fun submit() {
        if (!canAdd) return
        val kind = if (isExhaustion) EffectKind.EXHAUSTION else EffectKind.TIMED
        val name = if (isCustom) {
            customName.trim()
        } else {
            selectedPreset?.name ?: return
        }
        if (name.isBlank()) return
        val turns = if (kind == EffectKind.EXHAUSTION) 0 else duration ?: return

        onAdd(name, kind, turns)
        onSelectionChange(null)
        onCustomNameChange("")
        menuExpanded = false
        keyboard?.hide()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EffectDot(color = contentColor)
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.72f)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            ExposedDropdownMenuBox(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = displayValue,
                    onValueChange = {},
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    readOnly = true,
                    singleLine = true,
                    label = { Text(stringResource(R.string.effect_choose)) },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuExpanded)
                    }
                )

                ExposedDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    presets.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.name) },
                            onClick = {
                                onSelectionChange(preset.name)
                                menuExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(customOption) },
                        onClick = {
                            onSelectionChange(CUSTOM_EFFECT_MARKER)
                            menuExpanded = false
                        }
                    )
                }
            }

            if (isCustom) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customName,
                    onValueChange = { input ->
                        if (input.length <= MAX_EFFECT_NAME_LENGTH) {
                            onCustomNameChange(input)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.effect_custom_label)) },
                    placeholder = { Text(stringResource(R.string.effect_custom_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Next
                    )
                )
            }

            if (isExhaustion) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.effect_exhaustion_hint,
                        MAX_EXHAUSTION_LEVEL
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { submit() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.effect_add))
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { input ->
                            if (input.length <= 3 && input.all(Char::isDigit)) {
                                onDurationChange(input)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.effect_duration_label)) },
                        placeholder = { Text(stringResource(R.string.effect_duration_hint)) },
                        singleLine = true,
                        isError = selection != null && !durationValid,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() })
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { submit() },
                        enabled = canAdd,
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.effect_add),
                            maxLines = 1
                        )
                    }
                }
                if (selection != null && !durationValid) {
                    Text(
                        text = stringResource(
                            R.string.effect_duration_error,
                            MAX_EFFECT_TURNS
                        ),
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
