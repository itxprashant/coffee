package com.coffee.app.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val CoffeeShapes = Shapes(
    extraSmall = RoundedCornerShape(CoffeeRadius.xs),
    small = RoundedCornerShape(CoffeeRadius.sm),
    medium = RoundedCornerShape(CoffeeRadius.md),
    large = RoundedCornerShape(CoffeeRadius.lg),
    extraLarge = RoundedCornerShape(CoffeeRadius.xl),
)
