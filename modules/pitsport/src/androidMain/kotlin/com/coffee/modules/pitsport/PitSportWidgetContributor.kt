package com.coffee.modules.pitsport

import android.content.Context
import com.coffee.app.module.ModuleWidgetContributor
import com.coffee.app.module.ModuleWidgetPersistence
import com.coffee.app.module.ModuleWidgetSnapshot

class PitSportWidgetContributor : ModuleWidgetContributor {
    override val moduleId: String = MANIFEST_ID

    private val pitRepository = PitSportRepository()

    override suspend fun refreshWidget(context: Context): ModuleWidgetSnapshot {
        val settings = StreamedNetworkSettings(context)
        val streamedRepository = StreamedRepository(apiBase = { settings.streamedApiBase() })
        return try {
            val pitLive = runCatching { pitRepository.fetchStreams(StreamFeedFilter.Live) }.getOrElse { emptyList() }
            val streamedLive = runCatching { streamedRepository.fetchMatches(StreamedMatchFilter.Live) }.getOrElse { emptyList() }
            val totalLive = pitLive.size + streamedLive.size
            val headline = when {
                totalLive == 0 -> "Nothing live"
                totalLive == 1 -> "1 live event"
                else -> "$totalLive live events"
            }
            val subtitle = pitLive.firstOrNull()?.title
                ?: streamedLive.firstOrNull()?.title
                ?: "SportsStream"
            val lines = buildList {
                streamedLive.take(2).forEach { add("Streamed · ${it.title}") }
                pitLive.take(2).forEach { add("PitSport · ${it.title}") }
            }
            val snapshot = ModuleWidgetSnapshot(
                moduleId = moduleId,
                title = "SportsStream",
                headline = headline,
                subtitle = subtitle,
                detailLines = lines,
                updatedAt = System.currentTimeMillis(),
            )
            ModuleWidgetPersistence.save(context, snapshot)
            snapshot
        } catch (e: PitSportException) {
            ModuleWidgetPersistence.saveError(context, moduleId, e.message ?: "Could not load streams")
            throw e
        } catch (e: Exception) {
            ModuleWidgetPersistence.saveError(context, moduleId, "Could not reach sports APIs")
            throw e
        }
    }

    companion object {
        const val MANIFEST_ID = "pitsport"
    }
}
