package com.coffee.modules.safexpress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.content.Context
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.ModuleSource
import com.coffee.app.module.ModuleWidgetCapable
import com.coffee.app.module.ModuleWidgetPersistence
import kotlinx.coroutines.launch

class SafexpressModule : FeatureModule, ModuleWidgetCapable {
    override val manifest = ModuleManifest(
        id = "safexpress-tracker",
        title = "Safexpress",
        tagline = "Track your courier shipment",
        icon = Icons.Rounded.LocalShipping,
        accent = ModuleAccent.SAGE,
        source = ModuleSource.DYNAMIC,
    )

    override fun createWidgetContributor(context: Context) =
        SafexpressWidgetContributor(context.applicationContext)

    @Composable
    override fun Screen() {
        SafexpressScreen()
    }
}

private sealed interface TrackUiState {
    data object Idle : TrackUiState
    data object Loading : TrackUiState
    data class Success(val details: ShipmentDetails) : TrackUiState
    data class Error(val message: String) : TrackUiState
}

@Composable
private fun SafexpressScreen() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val store = remember(context) { WaybillStore(context) }
    val repository = remember { SafexpressRepository() }

    var waybill by remember { mutableStateOf(store.load()) }
    var uiState by remember { mutableStateOf<TrackUiState>(TrackUiState.Idle) }

    fun track(target: String = waybill) {
        scope.launch {
            waybill = target
            uiState = TrackUiState.Loading
            store.save(waybill)
            uiState = try {
                val details = repository.fetchTracking(waybill)
                store.save(waybill)
                ModuleWidgetPersistence.save(context, details.toModuleWidgetSnapshot())
                TrackUiState.Success(details)
            } catch (e: SafexpressException) {
                ModuleWidgetPersistence.saveError(context, SafexpressWidgetContributor.MANIFEST_ID, e.message ?: "Tracking failed")
                TrackUiState.Error(e.message ?: "Tracking failed")
            } catch (e: Exception) {
                ModuleWidgetPersistence.saveError(context, SafexpressWidgetContributor.MANIFEST_ID, "Could not reach Safexpress")
                TrackUiState.Error("Could not reach Safexpress. Check your connection and try again.")
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text(
                "Safexpress",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "Enter your waybill number to see where your package is.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = waybill,
                onValueChange = { waybill = it.filter { c -> c.isDigit() } },
                modifier = Modifier.weight(1f),
                label = { Text("Waybill number") },
                placeholder = { Text("e.g. ${WaybillStore.DEFAULT_WAYBILL}") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ),
            )
            Button(
                onClick = { track() },
                enabled = waybill.isNotBlank() && uiState !is TrackUiState.Loading,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Track", modifier = Modifier.size(20.dp))
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            AssistChip(
                onClick = { track(WaybillStore.DEFAULT_WAYBILL) },
                enabled = uiState !is TrackUiState.Loading,
                label = { Text(WaybillStore.DEFAULT_WAYBILL) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(AssistChipDefaults.IconSize),
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }

        when (val state = uiState) {
            TrackUiState.Idle -> {
                Box(
                    Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "Your shipment details will appear here.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TrackUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is TrackUiState.Error -> {
                Box(
                    Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
            is TrackUiState.Success -> {
                ShipmentContent(
                    details = state.details,
                    onRefresh = { track() },
                    refreshing = false,
                )
            }
        }
    }
}

@Composable
private fun ShipmentContent(
    details: ShipmentDetails,
    onRefresh: () -> Unit,
    refreshing: Boolean,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Shipment",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                IconButton(onClick = onRefresh, enabled = !refreshing) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
            }
        }

        item {
            StatusHeroCard(details)
        }

        item {
            DetailsCard(details)
        }

        item {
            Text(
                "History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }

        if (details.events.isEmpty()) {
            item {
                Text(
                    "No tracking events yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            itemsIndexed(details.events) { index, event ->
                TimelineEvent(
                    event = event,
                    isFirst = index == 0,
                )
            }
        }
    }
}

@Composable
private fun StatusHeroCard(details: ShipmentDetails) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                details.status.replace('-', ' '),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                details.waybill,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RouteColumn("From", details.origin)
                RouteColumn("To", details.destination, alignEnd = true)
            }
        }
    }
}

@Composable
private fun RouteColumn(label: String, value: String, alignEnd: Boolean = false) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun DetailsCard(details: ShipmentDetails) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailRow("Estimated delivery", details.edd)
            DetailRow("Pickup", details.pickup)
            DetailRow("Consignee", details.consignee)
            if (details.sender.isNotBlank()) DetailRow("Sender", details.sender)
            if (details.productType.isNotBlank()) DetailRow("Product", details.productType)
            if (details.weight.isNotBlank()) DetailRow("Weight", "${details.weight} kg")
            if (details.refNo.isNotBlank()) DetailRow("Reference", details.refNo)
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

@Composable
private fun TimelineEvent(event: TrackingEvent, isFirst: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (isFirst) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                shape = CircleShape,
                color = if (isFirst) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(10.dp),
            ) {}
            Column {
                Text(
                    event.description.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isFirst) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    listOfNotNull(event.date, event.status).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}
