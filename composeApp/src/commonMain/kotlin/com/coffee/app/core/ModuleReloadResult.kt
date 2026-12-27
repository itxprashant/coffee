package com.coffee.app.core

data class ModuleReloadResult(
    val dynamicCount: Int,
    val foldersFound: Int,
    val message: String,
    val needsStorageAccess: Boolean = false,
)
