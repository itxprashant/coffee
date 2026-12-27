package com.coffee.app.widget.module

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.coffee.app.core.ThemePreferences
import com.coffee.app.design.CoffeeAppTheme
import com.coffee.app.design.enableCoffeeEdgeToEdge
import kotlinx.coroutines.launch

class ModuleWidgetConfigureActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableCoffeeEdgeToEdge()
        super.onCreate(savedInstanceState)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        setResult(RESULT_CANCELED)

        val modules = ModuleWidgetRegistry.listWidgetModules(applicationContext)

        setContent {
            val prefs = remember { ThemePreferences(applicationContext) }
            var isDark by remember { mutableStateOf(prefs.isDark()) }
            CoffeeAppTheme(darkTheme = isDark) {
                Scaffold { padding ->
                    Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                        Text(
                            text = "Choose module",
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (modules.isEmpty()) {
                            Text(
                                text = "No widget-capable modules installed.\n\nPush a module to coffee_modules, open Coffee → Modules → Reload, then add this widget again.",
                                modifier = Modifier.padding(horizontal = 20.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                items(modules) { option ->
                                    Text(
                                        text = option.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { finishWithModule(appWidgetId, option.moduleId) }
                                            .padding(horizontal = 20.dp, vertical = 16.dp),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun finishWithModule(appWidgetId: Int, moduleId: String) {
        lifecycleScope.launch {
            ModuleWidgetConfig.bindModule(applicationContext, appWidgetId, moduleId)
            ModuleWidgetRefreshWorker.enqueueOneTime(applicationContext, moduleId)

            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
            )
            finish()
        }
    }
}
