package com.coffee.app.core

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate

@Composable
actual fun PlatformDatePicker(
    initialDate: LocalDate,
    onSelect: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        var finished = false
        fun finish() {
            if (finished) return
            finished = true
            onDismiss()
        }

        val dialog = DatePickerDialog(
            context,
            { _, year, month, day ->
                if (finished) return@DatePickerDialog
                finished = true
                onSelect(LocalDate(year, month + 1, day))
                onDismiss()
            },
            initialDate.year,
            initialDate.monthNumber - 1,
            initialDate.dayOfMonth,
        )
        dialog.setOnCancelListener { finish() }
        dialog.setOnDismissListener { finish() }
        dialog.show()
    }
}
