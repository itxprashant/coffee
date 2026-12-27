package com.coffee.app.module

import android.content.Context

/** Implemented by modules that provide a home screen widget. */
interface ModuleWidgetCapable {
    fun createWidgetContributor(context: Context): ModuleWidgetContributor
}

/** Module-owned widget refresh logic (API calls, parsing, etc.). */
interface ModuleWidgetContributor {
    val moduleId: String
    suspend fun refreshWidget(context: Context): ModuleWidgetSnapshot
}
