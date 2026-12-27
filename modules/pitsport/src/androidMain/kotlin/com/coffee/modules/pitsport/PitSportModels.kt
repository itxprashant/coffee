package com.coffee.modules.pitsport

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class StreamsResponse(
    val success: Boolean = false,
    val timestamp: Long = 0,
    val categories: List<CategoryBlock> = emptyList(),
)

@Serializable
data class CategoryBlock(
    val category: String,
    val id: Int,
    val thumbnail: String = "",
    val streams: List<StreamItem> = emptyList(),
)

@Serializable
data class StreamItem(
    val title: String,
    val uri: String,
    val thumbnail: String = "",
    val timestamp: Long,
    val endtime: Long,
)

@Serializable
data class StreamDetailResponse(
    val success: Boolean = false,
    val timestamp: Long = 0,
    val title: String = "",
    val twitchChat: String? = null,
    val content: List<StreamFeed> = emptyList(),
)

@Serializable
data class StreamFeed(
    val iframe: String,
    val customText: String? = null,
)

@Serializable
data class PushEmbdzStreamResponse(
    val success: Boolean = false,
    val error: String? = null,
    val stream: PushEmbdzStream? = null,
)

@Serializable
data class PushEmbdzStream(
    val title: String = "",
    val link: String = "",
    val method: String = "",
)

data class PlaybackSource(
    val title: String,
    val url: String,
    val method: String,
    val embedUrl: String,
)

enum class StreamFeedFilter(val label: String, val path: String) {
    Live("Live", "live"),
    All("All", ""),
    Next24h("24h", "24h"),
}

data class PitSportStream(
    val id: String,
    val title: String,
    val category: String,
    val thumbnail: String,
    val startTime: Long,
    val endTime: Long,
) {
    val startLabel: String get() = formatEpochSeconds(startTime)
    val endLabel: String get() = formatEpochSeconds(endTime)
}

data class PitSportFeed(
    val stream: PitSportStream,
    val feeds: List<StreamFeed>,
    val twitchChat: String?,
)

internal fun CategoryBlock.toStreams(): List<PitSportStream> =
    streams.mapNotNull { item ->
        val id = item.streamId() ?: return@mapNotNull null
        PitSportStream(
            id = id,
            title = item.title,
            category = category,
            thumbnail = item.thumbnail,
            startTime = item.timestamp,
            endTime = item.endtime,
        )
    }

internal fun StreamItem.streamId(): String? =
    uri.removePrefix("/watch/").takeIf { it.isNotBlank() && it != uri }

internal fun embedSlugFromUrl(embedUrl: String): String? =
    embedUrl.substringAfterLast('/').substringBefore('?').takeIf { it.isNotBlank() }

internal fun formatEpochSeconds(epoch: Long): String {
    if (epoch <= 0L) return ""
    return Instant.ofEpochSecond(epoch)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm"))
}
