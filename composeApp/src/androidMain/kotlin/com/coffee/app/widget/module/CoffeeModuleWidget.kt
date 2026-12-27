package com.coffee.app.widget.module

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionSendBroadcast
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.coffee.app.MainActivity
import com.coffee.app.module.ModuleWidgetPersistence
import com.coffee.app.module.ModuleWidgetSnapshot

private val WidgetBackground = Color(0xFFFDFAF4)
private val WidgetPrimary = Color(0xFF6E8C66)
private val WidgetOnSurface = Color(0xFF3D2F28)
private val WidgetMuted = Color(0xFF8C7868)
private val WidgetError = Color(0xFFC2503C)

class CoffeeModuleWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        ModuleWidgetConfig.syncLegacyConfig(context, appWidgetId, id)

        val prefs = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
        val moduleId = ModuleWidgetConfig.resolveModuleId(context, id, prefs)
        if (moduleId != null) {
            ensurePeriodicRefresh(context, moduleId)
            if (ModuleWidgetPersistence.load(context, moduleId) == null) {
                ModuleWidgetRefreshWorker.enqueueOneTime(context, moduleId)
            }
        }

        provideContent {
            CoffeeModuleWidgetContent()
        }
    }

    private fun ensurePeriodicRefresh(context: Context, moduleId: String) {
        val prefs = context.getSharedPreferences("coffee_widgets", Context.MODE_PRIVATE)
        val key = "periodic_$moduleId"
        if (!prefs.getBoolean(key, false)) {
            ModuleWidgetRefreshWorker.schedulePeriodic(context, moduleId)
            prefs.edit().putBoolean(key, true).apply()
        }
    }
}

@Composable
private fun CoffeeModuleWidgetContent() {
    val context = LocalContext.current
    val glancePrefs = currentState<Preferences>()
    val moduleId = glancePrefs.moduleId()
    val snapshot = moduleId?.let { ModuleWidgetPersistence.load(context, it) }

    val openApp = moduleId?.let { id ->
        actionStartActivity(
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_MODULE_ID, id)
            },
        )
    }
    val refresh = moduleId?.let { id ->
        actionSendBroadcast(
            Intent(ModuleWidgetPersistence.ACTION_REFRESH).apply {
                setPackage(context.packageName)
                putExtra(ModuleWidgetPersistence.EXTRA_MODULE_ID, id)
            },
        )
    }

    GlanceTheme {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ColorProvider(WidgetBackground))
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start,
        ) {
            HeaderRow(snapshot, refresh)

            Spacer(GlanceModifier.height(10.dp))

            when {
                moduleId == null -> UnconfiguredBody()
                snapshot?.error != null -> ErrorBody(snapshot, openApp)
                snapshot != null -> SnapshotBody(snapshot, openApp)
                else -> LoadingBody(moduleId, openApp)
            }
        }
    }
}

@Composable
private fun HeaderRow(snapshot: ModuleWidgetSnapshot?, refresh: androidx.glance.action.Action?) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = snapshot?.title ?: "Coffee",
            style = TextStyle(
                color = ColorProvider(WidgetPrimary),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            ),
        )
        Spacer(GlanceModifier.defaultWeight())
        if (refresh != null) {
            Text(
                text = "Refresh",
                modifier = GlanceModifier.clickable(refresh),
                style = TextStyle(
                    color = ColorProvider(WidgetPrimary),
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                ),
            )
        }
    }
}

@Composable
private fun SnapshotBody(snapshot: ModuleWidgetSnapshot, openApp: androidx.glance.action.Action?) {
    Column(
        modifier = openApp?.let { GlanceModifier.fillMaxWidth().clickable(it) }
            ?: GlanceModifier.fillMaxWidth(),
    ) {
        Text(
            text = snapshot.headline,
            style = TextStyle(
                color = ColorProvider(WidgetOnSurface),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
            ),
        )
        if (snapshot.subtitle.isNotBlank()) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = snapshot.subtitle,
                style = TextStyle(color = ColorProvider(WidgetMuted), fontSize = 12.sp),
            )
        }
        snapshot.detailLines.forEach { line ->
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = line,
                maxLines = 2,
                style = TextStyle(color = ColorProvider(WidgetMuted), fontSize = 12.sp),
            )
        }
    }
}

@Composable
private fun ErrorBody(snapshot: ModuleWidgetSnapshot, openApp: androidx.glance.action.Action?) {
    Column(
        modifier = openApp?.let { GlanceModifier.fillMaxWidth().clickable(it) }
            ?: GlanceModifier.fillMaxWidth(),
    ) {
        Text(
            text = snapshot.error.orEmpty(),
            maxLines = 3,
            style = TextStyle(color = ColorProvider(WidgetError), fontSize = 13.sp),
        )
        Spacer(GlanceModifier.height(8.dp))
        Text(
            text = "Tap to open Coffee",
            style = TextStyle(color = ColorProvider(WidgetMuted), fontSize = 12.sp),
        )
    }
}

@Composable
private fun LoadingBody(moduleId: String, openApp: androidx.glance.action.Action?) {
    Column(
        modifier = openApp?.let { GlanceModifier.fillMaxWidth().clickable(it) }
            ?: GlanceModifier.fillMaxWidth(),
    ) {
        Text(
            text = "Loading $moduleId…",
            style = TextStyle(color = ColorProvider(WidgetOnSurface), fontSize = 14.sp),
        )
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = "Tap refresh if this stays empty.",
            style = TextStyle(color = ColorProvider(WidgetMuted), fontSize = 12.sp),
        )
    }
}

@Composable
private fun UnconfiguredBody() {
    Text(
        text = "Re-add this widget and pick a module.",
        style = TextStyle(color = ColorProvider(WidgetMuted), fontSize = 13.sp),
    )
}
