package com.coffee.modules.pitsport

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Serializable
data class StreamedSport(
    val id: String,
    val name: String,
)

@Serializable
data class StreamedMatchDto(
    val id: String,
    val title: String,
    val category: String,
    val date: Long = 0,
    val poster: String? = null,
    val popular: Boolean = false,
    val teams: StreamedTeams? = null,
    val sources: List<StreamedSourceRef> = emptyList(),
)

@Serializable
data class StreamedTeams(
    val home: StreamedTeam? = null,
    val away: StreamedTeam? = null,
)

@Serializable
data class StreamedTeam(
    val name: String = "",
    val badge: String = "",
)

@Serializable
data class StreamedSourceRef(
    val source: String,
    val id: String,
)

@Serializable
data class StreamedStreamDto(
    val id: String = "",
    val streamNo: Int = 0,
    val language: String = "",
    val hd: Boolean = false,
    val embedUrl: String = "",
    val source: String = "",
    val viewers: Int = 0,
)

data class StreamedMatch(
    val id: String,
    val title: String,
    val category: String,
    val dateMillis: Long,
    val popular: Boolean,
    val sources: List<StreamedSourceRef>,
    val posterUrl: String?,
    val homeTeam: String?,
    val awayTeam: String?,
) {
    val dateLabel: String get() = formatEpochMillis(dateMillis)
    val categoryLabel: String get() = category.replace('-', ' ').replaceFirstChar { it.titlecase() }
}

data class StreamedStream(
    val id: String,
    val streamNo: Int,
    val language: String,
    val hd: Boolean,
    /** Direct embed URL from streamed.pk (use for external browser). */
    val embedUrl: String,
    val source: String,
    val viewers: Int,
) {
    val label: String
        get() = buildString {
            append(language.ifBlank { "Stream $streamNo" })
            if (hd) append(" · HD")
            if (viewers > 0) append(" · $viewers viewers")
        }
}

enum class StreamService(val label: String) {
    Streamed("Streamed"),
    PitSport("PitSport"),
}

enum class StreamedMatchFilter(val label: String) {
    Live("Live"),
    Today("Today"),
    All("All"),
}

internal fun StreamedMatchDto.toMatch(apiBase: String = STREAMED_BASE_URL): StreamedMatch =
    StreamedMatch(
        id = id,
        title = title,
        category = category,
        dateMillis = date,
        popular = popular,
        sources = sources,
        posterUrl = poster?.let { path ->
            if (path.startsWith("http")) path else "${apiBase.trimEnd('/')}/${path.removePrefix("/")}"
        },
        homeTeam = teams?.home?.name?.takeIf { it.isNotBlank() },
        awayTeam = teams?.away?.name?.takeIf { it.isNotBlank() },
    )

internal fun StreamedStreamDto.toStream(): StreamedStream? {
    if (embedUrl.isBlank()) return null
    return StreamedStream(
        id = id,
        streamNo = streamNo,
        language = language,
        hd = hd,
        embedUrl = embedUrl,
        source = source,
        viewers = viewers,
    )
}

internal fun formatEpochMillis(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE, MMM d · HH:mm"))
}

internal const val STREAMED_BASE_URL = "https://streamed.pk"
