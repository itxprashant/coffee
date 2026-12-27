package com.coffee.app.widget.module

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coffee.app.module.ModuleWidgetPersistence
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ModuleWidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ModuleWidgetPersistence.ACTION_UPDATE) return
        val moduleId = intent.getStringExtra(ModuleWidgetPersistence.EXTRA_MODULE_ID) ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                CoffeeModuleWidgetUpdater.updateForModule(context, moduleId)
            } finally {
                pending.finish()
            }
        }
    }
}
