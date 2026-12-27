package com.coffee.app.module

class ModuleRegistry(
    private val builtin: List<FeatureModule>,
    dynamic: List<FeatureModule> = emptyList(),
) {
    private val dynamicById = dynamic.associateBy { it.manifest.id }

    /** Built-in modules first, then dynamic modules that do not override a built-in id. */
    val modules: List<FeatureModule> = buildList {
        addAll(builtin)
        dynamicById.values.forEach { module ->
            if (builtin.none { it.manifest.id == module.manifest.id }) {
                add(module)
            }
        }
    }

    fun byId(id: String): FeatureModule? = modules.firstOrNull { it.manifest.id == id }

    fun sourceOf(id: String): ModuleSource? = byId(id)?.manifest?.source

    val dynamicModules: List<FeatureModule> =
        modules.filter { it.manifest.source == ModuleSource.DYNAMIC }

    val builtinModules: List<FeatureModule> = builtin
}
