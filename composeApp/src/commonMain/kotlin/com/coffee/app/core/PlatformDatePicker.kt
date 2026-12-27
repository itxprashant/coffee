package com.coffee.app.core

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

@Composable
expect fun PlatformDatePicker(
    initialDate: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
)
