package com.example.dndinitiative.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CharacterPreset
import com.example.dndinitiative.model.GroupPreset
import com.example.dndinitiative.model.PresetLibrary

/** Строка с бонусами, HP и AC сохранённого персонажа. */
@Composable
fun PresetMetaLine(
    preset: CharacterPreset,
    modifier: Modifier = Modifier
) {
    val modifiers = stringResource(
        R.string.presets_character_meta,
        formatBonusInput(preset.dexterityModifier),
        formatBonusInput(preset.otherBonus)
    )
    val hp = preset.hp
    val armorClass = preset.armorClass
    val hpLabel = if (hp != null) stringResource(R.string.hp_short, hp) else ""
    val acLabel = if (armorClass != null) {
        stringResource(R.string.ac_short, armorClass)
    } else {
        ""
    }
    val stats = listOf(hpLabel, acLabel)
        .filter { it.isNotEmpty() }
        .joinToString(" · ")

    Text(
        text = if (stats.isEmpty()) modifiers else "$modifiers · $stats",
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/** Строка с количеством и именами участников группы. */
@Composable
fun GroupMetaLine(
    group: GroupPreset,
    library: PresetLibrary,
    modifier: Modifier = Modifier
) {
    val members = library.membersOf(group)
    val text = if (members.isEmpty()) {
        stringResource(R.string.presets_no_members)
    } else {
        val count = pluralStringResource(
            R.plurals.presets_group_members_count,
            members.size,
            members.size
        )
        "$count · ${members.joinToString(", ") { it.name }}"
    }

    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}
