package com.coffee.app.widget.module

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.appwidget.state.getAppWidgetState

object ModuleWidgetConfig {
    private const val PREFS = "coffee_widget_config"
    private const val KEY_PREFIX = "widget_module_"

    fun saveModuleId(context: Context, appWidgetId: Int, moduleId: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(key(appWidgetId), moduleId)
            .commit()
    }

    fun loadModuleId(context: Context, appWidgetId: Int): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(key(appWidgetId), null)

    fun remove(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(key(appWidgetId))
            .commit()
    }

    /** Persist module choice in Glance state (primary) and SharedPreferences (fallback). */
    suspend fun bindModule(context: Context, appWidgetId: Int, moduleId: String) {
        saveModuleId(context, appWidgetId, moduleId)
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val glanceId = manager.getGlanceIdBy(appWidgetId)
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[ModuleWidgetGlanceKeys.MODULE_ID] = moduleId
            }
            CoffeeModuleWidget().update(context, glanceId)
        }
    }

    /** Copy SharedPreferences config into Glance state when the widget first renders. */
    suspend fun syncLegacyConfig(context: Context, appWidgetId: Int, glanceId: GlanceId) {
        val legacy = loadModuleId(context, appWidgetId) ?: return
        val current = getAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId)
        if (current.moduleId() != null) return
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[ModuleWidgetGlanceKeys.MODULE_ID] = legacy
        }
    }

    suspend fun resolveModuleId(
        context: Context,
        glanceId: GlanceId,
        prefs: Preferences,
    ): String? {
        prefs.moduleId()?.let { return it }
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        val legacy = loadModuleId(context, appWidgetId) ?: return null
        updateAppWidgetState(context, glanceId) { mutable ->
            mutable[ModuleWidgetGlanceKeys.MODULE_ID] = legacy
        }
        return legacy
    }

    private fun key(appWidgetId: Int) = "$KEY_PREFIX$appWidgetId"
}
