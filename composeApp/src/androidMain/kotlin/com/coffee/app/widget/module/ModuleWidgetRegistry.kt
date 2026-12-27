package com.coffee.app.widget.module

import android.content.Context
import com.coffee.app.module.AndroidModuleLoader
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleStorageAccess
import com.coffee.app.module.ModuleWidgetCapable
import com.coffee.app.module.ModuleWidgetContributor
import com.coffee.app.module.ModuleWidgetPersistence
import com.coffee.app.module.ModuleWidgetSnapshot

data class WidgetModuleOption(
    val moduleId: String,
    val title: String,
)

object ModuleWidgetRegistry {

    fun listWidgetModules(context: Context): List<WidgetModuleOption> =
        loadCapableModules(context).map { module ->
            WidgetModuleOption(
                moduleId = module.manifest.id,
                title = module.manifest.title,
            )
        }

    fun findContributor(context: Context, moduleId: String): ModuleWidgetContributor? {
        val module = loadCapableModules(context).firstOrNull { it.manifest.id == moduleId } ?: return null
        return (module as ModuleWidgetCapable).createWidgetContributor(context.applicationContext)
    }

    suspend fun refresh(context: Context, moduleId: String): ModuleWidgetSnapshot? {
        val contributor = findContributor(context, moduleId)
            ?: run {
                ModuleWidgetPersistence.saveError(
                    context,
                    moduleId,
                    "Module not installed. Add it under coffee_modules and reload.",
                )
                return null
            }
        return try {
            contributor.refreshWidget(context.applicationContext)
        } catch (_: Exception) {
            ModuleWidgetPersistence.load(context, moduleId)
        }
    }

    private fun loadCapableModules(context: Context): List<FeatureModule> {
        if (!ModuleStorageAccess.hasAccess(context)) return emptyList()
        return AndroidModuleLoader(context.applicationContext)
            .loadAll()
            .filter { it is ModuleWidgetCapable }
    }
}
