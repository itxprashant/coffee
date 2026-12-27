package com.coffee.app.widget.module

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager

object CoffeeModuleWidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        manager.getGlanceIds(CoffeeModuleWidget::class.java).forEach { glanceId ->
            CoffeeModuleWidget().update(context, glanceId)
        }
    }

    suspend fun updateForModule(context: Context, moduleId: String) {
        val manager = GlanceAppWidgetManager(context)
        manager.getGlanceIds(CoffeeModuleWidget::class.java).forEach { glanceId ->
            val appWidgetId = manager.getAppWidgetId(glanceId)
            val boundModule = ModuleWidgetConfig.loadModuleId(context, appWidgetId)
            if (boundModule == moduleId) {
                CoffeeModuleWidget().update(context, glanceId)
            }
        }
    }
}
