package com.coffee.app.features.modules

import androidx.compose.runtime.Composable
import com.coffee.app.core.CoffeeAppState

@Composable
expect fun ModulesScreen(state: CoffeeAppState, onOpenModule: (String) -> Unit)
