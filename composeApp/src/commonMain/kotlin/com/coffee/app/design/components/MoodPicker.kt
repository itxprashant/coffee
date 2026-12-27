package com.coffee.app.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coffee.app.design.CoffeeRadius

enum class Mood(val label: String, val glyph: String) {
    JOYFUL("Joyful", "\u2600\uFE0F"),
    CALM("Calm", "\uD83C\uDF43"),
    TIRED("Tired", "\uD83C\uDF19"),
    LOW("Low", "\uD83C\uDF27\uFE0F"),
    GRATEFUL("Grateful", "\uD83E\uDEF6"),
}

@Composable
fun MoodPicker(
    selected: Mood?,
    onSelect: (Mood) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Mood.entries.forEach { mood ->
            val isSelected = selected == mood
            Surface(
                onClick = { onSelect(mood) },
                shape = RoundedCornerShape(CoffeeRadius.sm),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(mood.glyph, style = TextStyle(fontSize = 20.sp))
                }
            }
        }
    }
}
