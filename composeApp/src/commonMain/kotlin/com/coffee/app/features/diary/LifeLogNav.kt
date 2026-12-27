package com.coffee.app.features.diary

internal sealed interface LifeLogRoute {
    data object Timeline : LifeLogRoute
    data class Editor(val entryId: String?) : LifeLogRoute
}
