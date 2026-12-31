package com.er.forever.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class EmojiCategory(
    val title: String,
    val emojis: List<String>
)

private val EMOJI_CATEGORIES = listOf(
    EmojiCategory(
        title = "家务生活",
        emojis = listOf(
            "🧹", "🧺", "🧽", "🧼", "🫧", "🗑️", "🛏️", "🛋️", "🪴", "🚿",
            "🍳", "🍲", "🥗", "🍱", "🛒", "📦", "🔧", "💡", "🐶", "🐱",
            "🚗", "⛽", "👕", "🧦", "🧴", "🪥", "🪞", "🪟", "🔑", "📬"
        )
    ),
    EmojiCategory(
        title = "美食礼物",
        emojis = listOf(
            "🧋", "☕", "🍵", "🍰", "🧁", "🍩", "🍪", "🍫", "🍬", "🍭",
            "🍓", "🍒", "🍑", "🍉", "🍕", "🍔", "🍟", "🍜", "🍣", "🍢",
            "🍦", "🥂", "🍷", "🎁", "💐", "🌹", "🧸", "🎀", "💌", "👑"
        )
    ),
    EmojiCategory(
        title = "心情表情",
        emojis = listOf(
            "💗", "❤️", "💖", "💕", "💓", "🥰", "😍", "😘", "😊", "🤗",
            "🥹", "😭", "😴", "🥱", "😌", "🤔", "😤", "😡", "🥺", "🤒",
            "🤧", "🤯", "🤩", "🥳", "😎", "🤭", "🫶", "🤝", "👍", "✨"
        )
    ),
    EmojiCategory(
        title = "约会旅行",
        emojis = listOf(
            "🎬", "🎤", "🎮", "📸", "🎨", "📚", "🎵", "💆", "🛁", "🧘",
            "✈️", "🚄", "🚗", "🚲", "🏕️", "⛺", "🏖️", "⛰️", "🏔️", "🌊",
            "🌅", "🌇", "❄️", "☔", "🌸", "🎡", "🎢", "🌆", "🌙", "⭐",
            "☀️", "🌈", "🔥", "🪂", "🐾", "🏠"
        )
    ),
    EmojiCategory(
        title = "浪漫仪式",
        emojis = listOf(
            "💕", "💍", "💌", "💐", "🎆", "🎇", "🎂", "🥂", "🕯️", "🧸",
            "🎀", "📸", "🎤", "🧩", "🎹", "🪴", "🏡", "🌹", "🌷", "🍀",
            "🦋", "🌙", "⭐", "🌈", "🎠", "🎡", "🎡", "💝", "🎉", "🎊"
        )
    ),
    EmojiCategory(
        title = "兴趣运动",
        emojis = listOf(
            "🏃", "🚴", "🏊", "🏸", "🏀", "⚽", "🎾", "🎿", "🏄", "🧗",
            "🎳", "🎯", "🎲", "🎮", "🎸", "🎧", "📖", "✍️", "🖌️", "🧶",
            "🧁", "☕", "🎬", "🏅"
        )
    )
)

@Composable
fun EmojiPickerField(
    label: String,
    selectedEmoji: String,
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    defaultCategoryIndex: Int = 0
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable { showPicker = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedEmoji.ifBlank { "✨" },
                fontSize = 24.sp
            )
            Text(
                text = "点击选择 Emoji",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (showPicker) {
        var tabIndex by remember { mutableIntStateOf(defaultCategoryIndex.coerceIn(EMOJI_CATEGORIES.indices)) }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text("选择 Emoji") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EMOJI_CATEGORIES.forEachIndexed { index, cat ->
                            FilterChip(
                                selected = tabIndex == index,
                                onClick = { tabIndex = index },
                                label = { Text(cat.title) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(EMOJI_CATEGORIES[tabIndex].emojis) { emoji ->
                            val isSelected = emoji == selectedEmoji
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    )
                                    .clickable {
                                        onEmojiSelected(emoji)
                                        showPicker = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("关闭")
                }
            }
        )
    }
}
