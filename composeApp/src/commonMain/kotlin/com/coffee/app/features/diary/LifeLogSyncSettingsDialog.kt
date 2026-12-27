package com.coffee.app.features.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.coffee.app.design.components.CoffeePrimaryButton
import com.coffee.app.design.components.CoffeeTextField

@Composable
fun LifeLogSyncSettingsDialog(
    visible: Boolean,
    initial: LifeLogSyncConfig?,
    onDismiss: () -> Unit,
    onSave: (LifeLogSyncConfig) -> Unit,
    onClear: () -> Unit,
) {
    if (!visible) return

    var baseUrl by remember(initial) { mutableStateOf(initial?.baseUrl ?: LifeLogSyncConfig.default().baseUrl) }
    var username by remember(initial) { mutableStateOf(initial?.username ?: LifeLogSyncConfig.default().username) }
    var password by remember(initial) { mutableStateOf(initial?.password ?: LifeLogSyncConfig.default().password) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Life Log sync") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Sync Life Log entries and habits to your Postgres server using HTTP Basic Auth.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CoffeeTextField(
                    value = baseUrl,
                    onValueChange = { baseUrl = it },
                    label = "Server URL",
                    singleLine = true,
                )
                CoffeeTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = "Username",
                    singleLine = true,
                )
                CoffeeTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = {
            CoffeePrimaryButton(
                text = "Save",
                onClick = {
                    onSave(
                        LifeLogSyncConfig(
                            baseUrl = baseUrl.trim(),
                            username = username.trim(),
                            password = password,
                        ),
                    )
                    onDismiss()
                },
                enabled = baseUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
            )
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = {
                        onClear()
                        onDismiss()
                    }) {
                        Text("Clear")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
    )
}
