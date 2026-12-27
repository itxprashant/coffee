package com.coffee.app.module

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.coffee.app.design.CoffeeTheme

@Composable
fun ModuleAccent.toColor(): Color = when (this) {
    ModuleAccent.HONEY -> CoffeeTheme.colors.honey
    ModuleAccent.TERRACOTTA -> CoffeeTheme.colors.terracotta
    ModuleAccent.SAGE -> CoffeeTheme.colors.success
    ModuleAccent.MOCHA -> CoffeeTheme.colors.mutedText
}
