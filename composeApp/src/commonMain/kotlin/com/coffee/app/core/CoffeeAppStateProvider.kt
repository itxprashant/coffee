package com.coffee.app.core

import androidx.compose.runtime.Composable
import com.coffee.app.db.CoffeeDatabase

@Composable
expect fun rememberCoffeeAppState(database: CoffeeDatabase): CoffeeAppState
