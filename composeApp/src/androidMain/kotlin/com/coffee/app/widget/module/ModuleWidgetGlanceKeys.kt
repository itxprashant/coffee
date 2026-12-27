package com.coffee.app.widget.module

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey

object ModuleWidgetGlanceKeys {
    val MODULE_ID = stringPreferencesKey("module_id")
}

fun Preferences.moduleId(): String? = this[ModuleWidgetGlanceKeys.MODULE_ID]
