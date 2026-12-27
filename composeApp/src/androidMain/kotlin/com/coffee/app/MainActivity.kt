package com.coffee.app

import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.util.Consumer
import com.coffee.app.core.DatabaseDriverFactory
import com.coffee.app.core.createDatabase
import com.coffee.app.design.enableCoffeeEdgeToEdge

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableCoffeeEdgeToEdge()
        super.onCreate(savedInstanceState)

        CookieManager.getInstance().setAcceptCookie(true)

        var moduleIntent by mutableStateOf(intent?.getStringExtra(EXTRA_MODULE_ID))

        addOnNewIntentListener(
            Consumer { newIntent ->
                moduleIntent = newIntent.getStringExtra(EXTRA_MODULE_ID)
            },
        )

        setContent {
            val database = remember {
                createDatabase(DatabaseDriverFactory(applicationContext))
            }
            App(
                database = database,
                openModuleId = moduleIntent,
            )
        }
    }

    companion object {
        const val EXTRA_MODULE_ID = "module_id"
    }
}
