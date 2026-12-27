package com.coffee.modules.safexpress

import android.content.Context
import com.coffee.app.module.ModuleWidgetContributor
import com.coffee.app.module.ModuleWidgetPersistence
import com.coffee.app.module.ModuleWidgetSnapshot

class SafexpressWidgetContributor(
    private val context: Context,
) : ModuleWidgetContributor {
    override val moduleId: String = MANIFEST_ID

    private val store = WaybillStore(context)
    private val repository = SafexpressRepository()

    override suspend fun refreshWidget(context: Context): ModuleWidgetSnapshot {
        val waybill = store.load().ifBlank { WaybillStore.DEFAULT_WAYBILL }
        return try {
            val details = repository.fetchTracking(waybill)
            store.save(waybill)
            val snapshot = details.toModuleWidgetSnapshot()
            ModuleWidgetPersistence.save(context, snapshot)
            snapshot
        } catch (e: SafexpressException) {
            ModuleWidgetPersistence.saveError(context, moduleId, e.message ?: "Tracking failed")
            throw e
        } catch (e: Exception) {
            ModuleWidgetPersistence.saveError(context, moduleId, "Could not reach Safexpress")
            throw e
        }
    }

    companion object {
        const val MANIFEST_ID = "safexpress-tracker"
    }
}

internal fun ShipmentDetails.toModuleWidgetSnapshot(): ModuleWidgetSnapshot {
    val route = listOf(origin, destination).filter { it.isNotBlank() }.joinToString(" → ")
    val lines = buildList {
        if (route.isNotBlank()) add(route)
        if (edd.isNotBlank()) add("EDD $edd")
        events.firstOrNull()?.description?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    return ModuleWidgetSnapshot(
        moduleId = SafexpressWidgetContributor.MANIFEST_ID,
        title = "Safexpress",
        headline = status.replace('-', ' ').ifBlank { "Unknown status" },
        subtitle = waybill,
        detailLines = lines,
        updatedAt = System.currentTimeMillis(),
    )
}
