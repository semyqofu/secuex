package com.semyqofu.secuex.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.R

enum class ReactionEmojiCategory(val labelRes: Int, val emojis: List<String>) {
    SMILEYS(
        R.string.reaction_cat_smileys,
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "🙃", "😉", "😊", "😇", "🥰", "😍", "🤩",
            "😘", "😗", "😚", "😋", "😛", "😜", "🤪", "😝",
            "🤑", "🤗", "🤭", "🤫", "🤔", "🫡", "🤐", "🤨",
            "😐", "😑", "😶", "😏", "😒", "🙄", "😬", "😌",
            "😔", "😪", "🤤", "😴", "😷", "🤒", "🤕", "🤢",
            "🤮", "🤧", "🥵", "🥶", "🥴", "😵", "🤯", "🤠",
            "🥳", "🥸", "😎", "🤓", "🧐", "😕", "🫤", "😟",
            "🙁", "😮", "😯", "😲", "😳", "🥺", "🥹", "😦",
            "😨", "😰", "😥", "😢", "😭", "😱", "😖", "😣",
            "😞", "😓", "😩", "😫", "🥱", "😤", "😡", "😠",
            "🤬", "😈", "👿", "💀", "☠️", "💩", "🤡", "👻"
        )
    ),
    GESTURES(
        R.string.reaction_cat_gestures,
        listOf(
            "👍", "👎", "👊", "✊", "🤛", "🤜", "👏", "🙌",
            "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅", "💪",
            "✌️", "🤞", "🫰", "🤟", "🤘", "👌", "🤌", "🤏",
            "👈", "👉", "👆", "👇", "☝️", "✋", "🤚", "🖐️",
            "🖖", "👋", "🤙", "🫡", "🙇", "🤷", "🤦", "🙋"
        )
    ),
    HEARTS(
        R.string.reaction_cat_hearts,
        listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "💔", "❤️‍🔥", "❤️‍🩹", "💕", "💞", "💓", "💗",
            "💖", "💘", "💝", "💟", "❣️", "💋", "💯", "💢",
            "💥", "💫", "💦", "💨", "🔥", "✨", "🌟", "⭐",
            "🌈", "☀️", "🌙", "❄️", "⚡", "🎉", "🎊", "🎈"
        )
    ),
    OBJECTS(
        R.string.reaction_cat_objects,
        listOf(
            "👀", "👁️", "🧠", "👑", "💎", "🎯", "🏆", "🥇",
            "🎮", "🎧", "🎵", "🎶", "☕", "🍵", "🍕", "🍔",
            "🍿", "🍺", "🥂", "🍰", "🚀", "✈️", "🚗", "🏠",
            "💡", "🔒", "🔑", "📌", "📎", "📝", "📷", "🎬",
            "✅", "❌", "⚠️", "❓", "❗", "💤", "➕", "♾️"
        )
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReactionEmojiPickerPanel(
    excludedQuickReactions: Set<String>,
    reactedByMe: Set<String>,
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(ReactionEmojiCategory.SMILEYS) }
    val emojis = remember(selectedCategory, excludedQuickReactions) {
        selectedCategory.emojis.filterNot { it in excludedQuickReactions }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReactionEmojiCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(stringResource(category.labelRes)) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    emojis.forEach { emoji ->
                        val reacted = emoji in reactedByMe
                        Surface(
                            onClick = { onEmojiSelected(emoji) },
                            shape = if (reacted) MaterialShapes.Cookie9Sided.toShape() else CircleShape,
                            color = if (reacted) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
