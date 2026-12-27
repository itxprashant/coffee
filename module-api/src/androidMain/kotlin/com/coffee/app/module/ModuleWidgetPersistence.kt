package com.coffee.app.module

import android.content.Context
import android.content.Intent
import kotlinx.serialization.json.Json

object ModuleWidgetPersistence {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun save(context: Context, snapshot: ModuleWidgetSnapshot) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(snapshotKey(snapshot.moduleId), encode(snapshot))
            .remove(errorKey(snapshot.moduleId))
            .apply()
        notifyUpdate(context, snapshot.moduleId)
    }

    fun saveError(context: Context, moduleId: String, message: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(errorKey(moduleId), message)
            .apply()
        notifyUpdate(context, moduleId)
    }

    fun load(context: Context, moduleId: String): ModuleWidgetSnapshot? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getString(errorKey(moduleId), null)?.let { error ->
            return ModuleWidgetSnapshot(
                moduleId = moduleId,
                title = moduleId,
                headline = "Error",
                error = error,
            )
        }
        val raw = prefs.getString(snapshotKey(moduleId), null) ?: return null
        return runCatching { decode(raw) }.getOrNull()
    }

    fun notifyUpdate(context: Context, moduleId: String) {
        context.sendBroadcast(
            Intent(ACTION_UPDATE).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_MODULE_ID, moduleId)
            },
        )
    }

    private fun encode(snapshot: ModuleWidgetSnapshot): String =
        json.encodeToString(ModuleWidgetSnapshot.serializer(), snapshot)

    private fun decode(raw: String): ModuleWidgetSnapshot =
        json.decodeFromString(ModuleWidgetSnapshot.serializer(), raw)

    private fun snapshotKey(moduleId: String) = "snapshot_$moduleId"
    private fun errorKey(moduleId: String) = "error_$moduleId"

    const val PREFS = "coffee_module_widgets"
    const val ACTION_UPDATE = "com.coffee.app.UPDATE_MODULE_WIDGET"
    const val ACTION_REFRESH = "com.coffee.app.REFRESH_MODULE_WIDGET"
    const val EXTRA_MODULE_ID = "module_id"
}
