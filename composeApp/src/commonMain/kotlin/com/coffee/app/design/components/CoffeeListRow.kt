package com.coffee.app.design.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.coffee.app.design.CoffeeSpacing

@Composable
fun CoffeeListSection(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionBand(title = title, count = count)
        content()
    }
}

@Composable
fun SectionBand(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CoffeeSpacing.listRowHorizontal, vertical = CoffeeSpacing.sectionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            androidx.compose.material3.Text(
                count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun CoffeeListRow(
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    showDivider: Boolean = true,
    leading: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(
                    horizontal = CoffeeSpacing.listRowHorizontal,
                    vertical = CoffeeSpacing.listRowVertical,
                ),
            verticalAlignment = Alignment.Top,
        ) {
            if (leading != null) {
                Row(content = leading)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp),
                    content = content,
                )
            } else {
                Column(modifier = Modifier.weight(1f), content = content)
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = CoffeeSpacing.listRowHorizontal),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}
