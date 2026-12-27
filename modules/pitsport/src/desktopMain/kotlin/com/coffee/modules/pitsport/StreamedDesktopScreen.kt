package com.coffee.modules.pitsport

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private sealed interface StreamedListUiState {
    data object Loading : StreamedListUiState
    data class Success(val matches: List<StreamedMatch>, val sports: List<StreamedSport>) : StreamedListUiState
    data class Error(val message: String) : StreamedListUiState
}

private sealed interface StreamedDetailUiState {
    data object Loading : StreamedDetailUiState
    data class Success(val match: StreamedMatch, val streams: List<StreamedStream>) : StreamedDetailUiState
    data class Error(val message: String) : StreamedDetailUiState
}

private sealed interface StreamedPlaybackUiState {
    data object Loading : StreamedPlaybackUiState
    data class Ready(val relayUrl: String) : StreamedPlaybackUiState
    data class Error(val message: String) : StreamedPlaybackUiState
}

@Composable
internal fun StreamedDesktopScreen() {
    val scope = rememberCoroutineScope()
    val settings = remember { StreamedNetworkSettings() }
    val streamedRepository = remember(settings) {
        StreamedRepository(apiBase = { settings.streamedApiBase() })
    }

    var showSettings by remember { mutableStateOf(false) }
    var proxyEnabled by remember { mutableStateOf(settings.streamedProxyEnabled) }
    var proxyEnabledDraft by remember { mutableStateOf(settings.streamedProxyEnabled) }
    var proxyDraft by remember {
        mutableStateOf(
            settings.streamedProxyBase.ifBlank { StreamedNetworkSettings.DEFAULT_STREAMED_PROXY },
        )
    }
    var streamedFilter by remember { mutableStateOf(StreamedMatchFilter.Live) }
    var streamedSportId by remember { mutableStateOf<String?>(null) }
    var streamedListState by remember { mutableStateOf<StreamedListUiState>(StreamedListUiState.Loading) }
    var selectedMatch by remember { mutableStateOf<StreamedMatch?>(null) }
    var streamedDetailState by remember { mutableStateOf<StreamedDetailUiState?>(null) }

    fun loadMatches(
        targetFilter: StreamedMatchFilter = streamedFilter,
        sportId: String? = streamedSportId,
    ) {
        scope.launch {
            streamedFilter = targetFilter
            streamedSportId = sportId
            streamedListState = StreamedListUiState.Loading
            streamedListState = try {
                val sports = streamedRepository.fetchSports()
                val matches = streamedRepository.fetchMatches(targetFilter, sportId)
                StreamedListUiState.Success(matches, sports)
            } catch (e: PitSportException) {
                StreamedListUiState.Error(e.message ?: "Could not load matches")
            } catch (_: Exception) {
                StreamedListUiState.Error("Could not reach Streamed.pk. Check your connection and proxy settings.")
            }
        }
    }

    fun openMatch(match: StreamedMatch) {
        selectedMatch = match
        streamedDetailState = StreamedDetailUiState.Loading
        scope.launch {
            streamedDetailState = try {
                val streams = streamedRepository.fetchStreamsForMatch(match)
                if (streams.isEmpty()) {
                    StreamedDetailUiState.Error("No streams available for this match yet.")
                } else {
                    StreamedDetailUiState.Success(match, streams)
                }
            } catch (e: PitSportException) {
                StreamedDetailUiState.Error(e.message ?: "Could not load streams")
            } catch (_: Exception) {
                StreamedDetailUiState.Error("Could not reach Streamed.pk. Check your connection and try again.")
            }
        }
    }

    LaunchedEffect(Unit) { loadMatches(StreamedMatchFilter.Live) }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Streamed.pk proxy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        StreamedNetworkSettings.PROXY_HELP,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use proxy", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = proxyEnabledDraft,
                            onCheckedChange = { proxyEnabledDraft = it },
                        )
                    }
                    OutlinedTextField(
                        value = proxyDraft,
                        onValueChange = { proxyDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = proxyEnabledDraft,
                        label = { Text("Proxy URL") },
                        placeholder = { Text(StreamedNetworkSettings.DEFAULT_STREAMED_PROXY) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.streamedProxyEnabled = proxyEnabledDraft
                    if (proxyEnabledDraft) {
                        settings.streamedProxyBase = proxyDraft
                    }
                    proxyEnabled = proxyEnabledDraft
                    showSettings = false
                    loadMatches()
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    proxyEnabledDraft = false
                    proxyDraft = StreamedNetworkSettings.DEFAULT_STREAMED_PROXY
                    settings.streamedProxyEnabled = false
                    settings.streamedProxyBase = ""
                    proxyEnabled = false
                    showSettings = false
                    loadMatches()
                }) { Text("Reset") }
            },
        )
    }

    val detailMatch = selectedMatch
    if (detailMatch != null && streamedDetailState != null) {
        StreamedDesktopDetailScreen(
            match = detailMatch,
            state = streamedDetailState!!,
            gatewayBase = { settings.streamedApiBase() },
            proxyEnabled = settings.streamedProxyEnabled,
            onBack = {
                selectedMatch = null
                streamedDetailState = null
            },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("SportsStream", style = MaterialTheme.typography.headlineSmall)
                Text(
                    buildString {
                        append("Live sports from Streamed.pk")
                        if (proxyEnabled) append(" · via proxy")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { loadMatches() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
            }
            IconButton(onClick = {
                proxyEnabledDraft = settings.streamedProxyEnabled
                proxyDraft = settings.streamedProxyBase.ifBlank { StreamedNetworkSettings.DEFAULT_STREAMED_PROXY }
                showSettings = true
            }) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings")
            }
        }

        StreamedFilterRow(
            selectedFilter = streamedFilter,
            selectedSportId = streamedSportId,
            sports = (streamedListState as? StreamedListUiState.Success)?.sports.orEmpty(),
            loading = streamedListState is StreamedListUiState.Loading,
            onFilterSelect = { loadMatches(it, null) },
            onSportSelect = { sportId -> loadMatches(streamedFilter, sportId) },
        )

        when (val state = streamedListState) {
            StreamedListUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is StreamedListUiState.Error -> {
                ErrorPane(message = state.message, onRetry = { loadMatches() })
            }
            is StreamedListUiState.Success -> {
                if (state.matches.isEmpty()) {
                    EmptyPane(filter = streamedFilter, onRefresh = { loadMatches() })
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(state.matches, key = { it.id }) { match ->
                            StreamedMatchRow(match = match, onOpen = { openMatch(match) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamedFilterRow(
    selectedFilter: StreamedMatchFilter,
    selectedSportId: String?,
    sports: List<StreamedSport>,
    loading: Boolean,
    onFilterSelect: (StreamedMatchFilter) -> Unit,
    onSportSelect: (String?) -> Unit,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StreamedMatchFilter.entries.forEach { option ->
                FilterChip(
                    selected = selectedFilter == option && selectedSportId == null,
                    onClick = { onFilterSelect(option) },
                    label = { Text(option.label) },
                    leadingIcon = if (option == StreamedMatchFilter.Live) {
                        { Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.padding(2.dp)) }
                    } else {
                        null
                    },
                )
            }
        }
        if (sports.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sports.forEach { sport ->
                    FilterChip(
                        selected = selectedSportId == sport.id,
                        onClick = { onSportSelect(if (selectedSportId == sport.id) null else sport.id) },
                        label = { Text(sport.name) },
                        enabled = !loading,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamedMatchRow(match: StreamedMatch, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                match.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    match.categoryLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (match.dateLabel.isNotBlank()) {
                    Text(
                        match.dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamedDesktopDetailScreen(
    match: StreamedMatch,
    state: StreamedDetailUiState,
    gatewayBase: () -> String,
    proxyEnabled: Boolean,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(match.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                if (match.dateLabel.isNotBlank()) {
                    Text(
                        match.dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        when (state) {
            StreamedDetailUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is StreamedDetailUiState.Error -> ErrorPane(message = state.message, onRetry = onBack)
            is StreamedDetailUiState.Success -> {
                StreamedDesktopPlayer(
                    match = state.match,
                    streams = state.streams,
                    gatewayBase = gatewayBase,
                    proxyEnabled = proxyEnabled,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamedDesktopPlayer(
    match: StreamedMatch,
    streams: List<StreamedStream>,
    gatewayBase: () -> String,
    proxyEnabled: Boolean,
) {
    val hlsRepository = remember(gatewayBase) { StreamedHlsRepository(gatewayBase = gatewayBase) }
    var selectedIndex by remember(streams) { mutableStateOf(0) }
    val selectedStream = streams.getOrNull(selectedIndex) ?: streams.firstOrNull()
    var playbackState by remember(selectedStream?.embedUrl, proxyEnabled) {
        mutableStateOf<StreamedPlaybackUiState>(StreamedPlaybackUiState.Loading)
    }
    var mpvHint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedStream?.embedUrl, proxyEnabled) {
        val embed = selectedStream?.embedUrl?.trim().orEmpty()
        if (embed.isBlank()) {
            playbackState = StreamedPlaybackUiState.Error("No embed URL for this stream")
            return@LaunchedEffect
        }
        if (!proxyEnabled) {
            playbackState = StreamedPlaybackUiState.Error(
                "Enable the proxy in settings for HLS relay playback, or open the embed in your browser.",
            )
            return@LaunchedEffect
        }
        playbackState = StreamedPlaybackUiState.Loading
        playbackState = try {
            val relay = hlsRepository.resolveRelayUrl(embed)
            StreamedPlaybackUiState.Ready(relay)
        } catch (e: PitSportException) {
            StreamedPlaybackUiState.Error(e.message ?: "Could not start stream")
        } catch (_: Exception) {
            StreamedPlaybackUiState.Error("Could not resolve stream. Try opening in browser.")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (streams.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                streams.forEachIndexed { index, stream ->
                    FilterChip(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        label = { Text(stream.label) },
                    )
                }
            }
        }

        when (val state = playbackState) {
            StreamedPlaybackUiState.Loading -> {
                Surface(
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black,
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            is StreamedPlaybackUiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        state.message,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            is StreamedPlaybackUiState.Ready -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Stream ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Desktop playback uses mpv or your browser. Install mpv for the best in-window experience.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openExternalUrl(state.relayUrl) }) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                                Text("Open HLS", modifier = Modifier.padding(start = 6.dp))
                            }
                            OutlinedButton(onClick = {
                                val ok = launchMpv(state.relayUrl)
                                mpvHint = if (ok) "Launched mpv" else "mpv not found. Install mpv or use Open HLS."
                            }) {
                                Text("Launch mpv")
                            }
                        }
                        mpvHint?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        selectedStream?.let { stream ->
            OutlinedButton(onClick = { openExternalUrl(stream.embedUrl) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                Text("Open embed in browser", modifier = Modifier.padding(start = 8.dp))
            }
            Text(
                stream.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyPane(filter: StreamedMatchFilter, onRefresh: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (filter) {
                    StreamedMatchFilter.Live -> "Nothing live right now on Streamed.pk."
                    StreamedMatchFilter.Today -> "No matches scheduled for today."
                    StreamedMatchFilter.All -> "No matches listed."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onRefresh, modifier = Modifier.padding(top = 16.dp)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text("Refresh", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ErrorPane(message: String, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) {
                Text("Try again")
            }
        }
    }
}
