package com.example.dndinitiative.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.MAX_NOTES_LENGTH
import com.example.dndinitiative.model.MAX_STAT_VALUE

/** Допустимый ввод HP/AC: пусто или до четырёх цифр. */
val ProfileStatInput = Regex("^\\d{0,4}$")

/** Допустимый ввод бонуса: пусто, знак и до трёх цифр. */
val ProfileBonusInput = Regex("^[+-]?\\d{0,3}$")

fun parseProfileStat(text: String): Int? =
    if (text.isBlank()) null else text.toIntOrNull()

fun isProfileStatValid(text: String): Boolean =
    text.isBlank() || parseProfileStat(text)?.let { it in 0..MAX_STAT_VALUE } == true

fun formatProfileStat(value: Int?): String = value?.toString().orEmpty()

fun formatBonusInput(value: Int): String =
    if (value > 0) "+$value" else value.toString()

fun parseProfileBonus(text: String): Int? =
    if (text.isBlank()) 0 else text.toIntOrNull()

fun toggleProfileBonusSign(text: String): String = when {
    text.startsWith("-") -> text.drop(1)
    text.startsWith("+") -> "-" + text.drop(1)
    text.isEmpty() -> "-"
    else -> "-$text"
}

/** Пара необязательных полей HP и AC. */
@Composable
fun ProfileStatsFields(
    hpText: String,
    onHpChange: (String) -> Unit,
    acText: String,
    onAcChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = hpText,
            onValueChange = { input ->
                if (input.length <= 4 && input.matches(ProfileStatInput)) {
                    onHpChange(input)
                }
            },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.hp_label)) },
            placeholder = { Text(stringResource(R.string.hp_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            )
        )
        OutlinedTextField(
            value = acText,
            onValueChange = { input ->
                if (input.length <= 4 && input.matches(ProfileStatInput)) {
                    onAcChange(input)
                }
            },
            modifier = Modifier.weight(1f),
            label = { Text(stringResource(R.string.ac_label)) },
            placeholder = { Text(stringResource(R.string.ac_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next
            )
        )
    }
}

/** Многострочное поле заметок с ограничением длины. */
@Composable
fun ProfileNotesField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input ->
            if (input.length <= MAX_NOTES_LENGTH) {
                onValueChange(input)
            }
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.notes_label)) },
        placeholder = { Text(stringResource(R.string.notes_hint)) },
        minLines = 2,
        maxLines = 4,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
    )
}
