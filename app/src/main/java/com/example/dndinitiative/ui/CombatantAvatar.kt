package com.example.dndinitiative.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dndinitiative.R
import com.example.dndinitiative.model.CreatureType

private val AvatarShape = RoundedCornerShape(16.dp)

/**
 * Аватарка существа, подобранная по имени.
 *
 * Используется и в карточке боя, и в списках пресетов, поэтому не содержит
 * бейджа инициативы.
 */
@Composable
fun CreatureAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    borderWidth: Dp = 1.dp
) {
    val creature = CreatureType.resolve(name)
    val container = creature.containerColor()

    Box(
        modifier = modifier
            .size(size)
            .clip(AvatarShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(container, container.copy(alpha = 0.72f))
                )
            )
            .border(
                width = borderWidth,
                color = borderColor,
                shape = AvatarShape
            )
    ) {
        Image(
            bitmap = ImageBitmap.imageResource(creature.avatarRes()),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.08f),
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None
        )
    }
}

/**
 * Квадратная аватарка существа с инициативой в левом нижнем углу.
 *
 * Картинка подбирается по имени: «Гоблин» получит гоблина, «Дракон» — дракона,
 * а незнакомое имя — нейтральный силуэт искателя приключений.
 */
@Composable
fun CombatantAvatar(
    name: String,
    initiative: Int,
    isCurrent: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(64.dp)) {
        CreatureAvatar(
            name = name,
            size = 64.dp,
            borderColor = if (isCurrent) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            },
            borderWidth = if (isCurrent) 2.dp else 1.dp
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = initiative.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@DrawableRes
private fun CreatureType.avatarRes(): Int = when (this) {
    CreatureType.GOBLIN -> R.drawable.avatar_goblin
    CreatureType.ORC -> R.drawable.avatar_orc
    CreatureType.ELF -> R.drawable.avatar_elf
    CreatureType.DWARF -> R.drawable.avatar_dwarf
    CreatureType.DRAGON -> R.drawable.avatar_dragon
    CreatureType.SKELETON -> R.drawable.avatar_skeleton
    CreatureType.ZOMBIE -> R.drawable.avatar_zombie
    CreatureType.WOLF -> R.drawable.avatar_wolf
    CreatureType.BEAR -> R.drawable.avatar_bear
    CreatureType.SPIDER -> R.drawable.avatar_spider
    CreatureType.TROLL -> R.drawable.avatar_troll
    CreatureType.HUMAN -> R.drawable.avatar_human
    CreatureType.ADVENTURER -> R.drawable.avatar_adventurer
}

private fun CreatureType.containerColor(): Color = when (this) {
    CreatureType.GOBLIN -> Color(0xFF2F4A2B)
    CreatureType.ORC -> Color(0xFF4A2E2A)
    CreatureType.ELF -> Color(0xFF2A3F4A)
    CreatureType.DWARF -> Color(0xFF4A3A2A)
    CreatureType.DRAGON -> Color(0xFF5A2A2A)
    CreatureType.SKELETON -> Color(0xFF3A3A3A)
    CreatureType.ZOMBIE -> Color(0xFF2E3A2A)
    CreatureType.WOLF -> Color(0xFF2A2E3A)
    CreatureType.BEAR -> Color(0xFF3A2E22)
    CreatureType.SPIDER -> Color(0xFF2A2A2A)
    CreatureType.TROLL -> Color(0xFF2E3A3A)
    CreatureType.HUMAN -> Color(0xFF343A46)
    CreatureType.ADVENTURER -> Color(0xFF2E3440)
}
