package com.coffee.app.design

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing

// Exponential ease-out curves only. No bounce, no elastic.
object CoffeeMotion {
    val EaseOutQuint: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseOutQuart: Easing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)

    const val Quick = 150
    const val Medium = 220
    const val Gentle = 320
}
