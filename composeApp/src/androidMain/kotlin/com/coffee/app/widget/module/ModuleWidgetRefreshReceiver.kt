package com.coffee.app.widget.module

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.coffee.app.module.ModuleWidgetPersistence

class ModuleWidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ModuleWidgetPersistence.ACTION_REFRESH) return
        val moduleId = intent.getStringExtra(ModuleWidgetPersistence.EXTRA_MODULE_ID) ?: return
        ModuleWidgetRefreshWorker.enqueueOneTime(context, moduleId)
    }
}
