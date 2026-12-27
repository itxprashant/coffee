package com.coffee.modules.pitsport

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsMotorsports
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.coffee.app.module.FeatureModule
import com.coffee.app.module.ModuleAccent
import com.coffee.app.module.ModuleManifest
import com.coffee.app.module.ModuleSource
import com.coffee.app.module.ModuleWidgetCapable
import com.coffee.app.module.ModuleWidgetPersistence
import kotlinx.coroutines.launch

class PitSportModule : FeatureModule, ModuleWidgetCapable {
    override val manifest = ModuleManifest(
        id = "pitsport",
        title = "SportsStream",
        tagline = "Live sports streams and motorsport",
        icon = Icons.Rounded.SportsMotorsports,
        accent = ModuleAccent.TERRACOTTA,
        source = ModuleSource.DYNAMIC,
    )

    override fun createWidgetContributor(context: Context) =
        PitSportWidgetContributor()

    @Composable
    override fun Screen() {
        PitSportScreen()
    }

    @Composable
    override fun HomeGlance(onOpen: () -> Unit) {
        val context = LocalContext.current.applicationContext
        val repository = remember { PitSportRepository() }
        var summary by remember { mutableStateOf("Open for live motorsport") }

        LaunchedEffect(Unit) {
            summary = runCatching {
                val live = repository.fetchStreams(StreamFeedFilter.Live)
                when {
                    live.isEmpty() -> "No live streams right now"
                    live.size == 1 -> "Live: ${live.first().title}"
                    else -> "${live.size} live streams"
                }
            }.getOrElse { "Tap to browse SportsStream" }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    Icons.Rounded.SportsMotorsports,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        manifest.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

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

private sealed interface ListUiState {
    data object Loading : ListUiState
    data class Success(val streams: List<PitSportStream>) : ListUiState
    data class Error(val message: String) : ListUiState
}

private sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(val feed: PitSportFeed) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

@Composable
private fun PitSportScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pitRepository = remember { PitSportRepository() }
    val settings = remember(context) { StreamedNetworkSettings(context) }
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

    var service by remember { mutableStateOf(StreamService.Streamed) }
    var filter by remember { mutableStateOf(StreamFeedFilter.Live) }
    var listState by remember { mutableStateOf<ListUiState>(ListUiState.Loading) }
    var selectedStream by remember { mutableStateOf<PitSportStream?>(null) }
    var detailState by remember { mutableStateOf<DetailUiState?>(null) }

    var streamedFilter by remember { mutableStateOf(StreamedMatchFilter.Live) }
    var streamedSportId by remember { mutableStateOf<String?>(null) }
    var streamedListState by remember { mutableStateOf<StreamedListUiState>(StreamedListUiState.Loading) }
    var selectedStreamedMatch by remember { mutableStateOf<StreamedMatch?>(null) }
    var streamedDetailState by remember { mutableStateOf<StreamedDetailUiState?>(null) }

    fun loadPitStreams(targetFilter: StreamFeedFilter = filter) {
        scope.launch {
            filter = targetFilter
            listState = ListUiState.Loading
            listState = try {
                val streams = pitRepository.fetchStreams(targetFilter)
                ModuleWidgetPersistence.save(
                    context.applicationContext,
                    streams.toModuleWidgetSnapshot(targetFilter),
                )
                ListUiState.Success(streams)
            } catch (e: PitSportException) {
                ModuleWidgetPersistence.saveError(
                    context.applicationContext,
                    PitSportWidgetContributor.MANIFEST_ID,
                    e.message ?: "Could not load streams",
                )
                ListUiState.Error(e.message ?: "Could not load streams")
            } catch (_: Exception) {
                ModuleWidgetPersistence.saveError(
                    context.applicationContext,
                    PitSportWidgetContributor.MANIFEST_ID,
                    "Could not reach PitSport",
                )
                ListUiState.Error("Could not reach PitSport. Check your connection and try again.")
            }
        }
    }

    fun loadStreamedMatches(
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
                StreamedListUiState.Error("Could not reach Streamed.pk. Check your connection and try again.")
            }
        }
    }

    fun openStream(stream: PitSportStream) {
        selectedStream = stream
        detailState = DetailUiState.Loading
        scope.launch {
            detailState = try {
                DetailUiState.Success(pitRepository.fetchStreamDetail(stream.id))
            } catch (e: PitSportException) {
                DetailUiState.Error(e.message ?: "Could not load stream")
            } catch (_: Exception) {
                DetailUiState.Error("Could not reach PitSport. Check your connection and try again.")
            }
        }
    }

    fun openStreamedMatch(match: StreamedMatch) {
        selectedStreamedMatch = match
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

    LaunchedEffect(service) {
        when (service) {
            StreamService.Streamed -> loadStreamedMatches(StreamedMatchFilter.Live)
            StreamService.PitSport -> loadPitStreams(StreamFeedFilter.Live)
        }
    }

    val selected = selectedStream
    if (service == StreamService.PitSport && selected != null && detailState != null) {
        StreamDetailScreen(
            stream = selected,
            state = detailState!!,
            onBack = {
                selectedStream = null
                detailState = null
            },
            onOpenUrl = { url -> openExternalUrl(context, url) },
        )
        return
    }

    val selectedMatch = selectedStreamedMatch
    if (service == StreamService.Streamed && selectedMatch != null && streamedDetailState != null) {
        StreamedMatchDetailScreen(
            match = selectedMatch,
            state = streamedDetailState!!,
            gatewayBase = { settings.streamedApiBase() },
            proxyEnabled = settings.streamedProxyEnabled,
            onBack = {
                selectedStreamedMatch = null
                streamedDetailState = null
            },
            onOpenUrl = { url -> openExternalUrl(context, url) },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        HeaderRow(
            service = service,
            proxyEnabled = proxyEnabled,
            onRefresh = {
                when (service) {
                    StreamService.PitSport -> loadPitStreams()
                    StreamService.Streamed -> loadStreamedMatches()
                }
            },
            onSettings = {
                proxyEnabledDraft = settings.streamedProxyEnabled
                proxyDraft = settings.streamedProxyBase.ifBlank { StreamedNetworkSettings.DEFAULT_STREAMED_PROXY }
                showSettings = true
            },
            refreshing = when (service) {
                StreamService.PitSport -> listState is ListUiState.Loading
                StreamService.Streamed -> streamedListState is StreamedListUiState.Loading
            },
        )

        if (showSettings) {
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("Network settings") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            label = { Text("Streamed.pk proxy URL") },
                            placeholder = { Text(StreamedNetworkSettings.DEFAULT_STREAMED_PROXY) },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            settings.streamedProxyEnabled = proxyEnabledDraft
                            if (proxyEnabledDraft) {
                                settings.streamedProxyBase = proxyDraft
                            }
                            proxyEnabled = proxyEnabledDraft
                            showSettings = false
                            if (service == StreamService.Streamed) {
                                loadStreamedMatches()
                            }
                        },
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            proxyEnabledDraft = false
                            proxyDraft = StreamedNetworkSettings.DEFAULT_STREAMED_PROXY
                            settings.streamedProxyEnabled = false
                            settings.streamedProxyBase = ""
                            proxyEnabled = false
                            showSettings = false
                            if (service == StreamService.Streamed) {
                                loadStreamedMatches()
                            }
                        },
                    ) {
                        Text("Reset")
                    }
                },
            )
        }

        ServiceRow(
            selected = service,
            onSelect = { service = it },
        )

        when (service) {
            StreamService.PitSport -> {
                FilterRow(
                    selected = filter,
                    onSelect = { loadPitStreams(it) },
                    loading = listState is ListUiState.Loading,
                )

                when (val state = listState) {
                    ListUiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is ListUiState.Error -> {
                        ErrorPane(message = state.message, onRetry = { loadPitStreams() })
                    }
                    is ListUiState.Success -> {
                        if (state.streams.isEmpty()) {
                            EmptyPane(filter = filter, onRefresh = { loadPitStreams() })
                        } else {
                            StreamList(
                                streams = state.streams,
                                onOpen = ::openStream,
                            )
                        }
                    }
                }
            }
            StreamService.Streamed -> {
                StreamedFilterSection(
                    selectedFilter = streamedFilter,
                    selectedSportId = streamedSportId,
                    sports = (streamedListState as? StreamedListUiState.Success)?.sports.orEmpty(),
                    loading = streamedListState is StreamedListUiState.Loading,
                    onFilterSelect = { loadStreamedMatches(it, null) },
                    onSportSelect = { sportId ->
                        loadStreamedMatches(streamedFilter, sportId)
                    },
                )

                when (val state = streamedListState) {
                    StreamedListUiState.Loading -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    is StreamedListUiState.Error -> {
                        ErrorPane(message = state.message, onRetry = { loadStreamedMatches() })
                    }
                    is StreamedListUiState.Success -> {
                        if (state.matches.isEmpty()) {
                            StreamedEmptyPane(filter = streamedFilter, onRefresh = { loadStreamedMatches() })
                        } else {
                            StreamedMatchList(
                                matches = state.matches,
                                onOpen = ::openStreamedMatch,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderRow(
    service: StreamService,
    proxyEnabled: Boolean,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    refreshing: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "SportsStream",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                buildString {
                    when (service) {
                        StreamService.Streamed -> append("Multi-sport from streamed.pk")
                        StreamService.PitSport -> append("Motorsport from pitsport.xyz")
                    }
                    if (service == StreamService.Streamed && proxyEnabled) {
                        append(" · API via proxy")
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "Network settings")
        }
        IconButton(onClick = onRefresh, enabled = !refreshing) {
            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
        }
    }
}

@Composable
private fun ServiceRow(
    selected: StreamService,
    onSelect: (StreamService) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StreamService.entries.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option.label) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamedFilterSection(
    selectedFilter: StreamedMatchFilter,
    selectedSportId: String?,
    sports: List<StreamedSport>,
    loading: Boolean,
    onFilterSelect: (StreamedMatchFilter) -> Unit,
    onSportSelect: (String?) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StreamedMatchFilter.entries.forEach { option ->
                FilterChip(
                    selected = selectedFilter == option && selectedSportId == null,
                    onClick = { onFilterSelect(option) },
                    enabled = !loading,
                    label = { Text(option.label) },
                    leadingIcon = if (option == StreamedMatchFilter.Live) {
                        {
                            Icon(
                                Icons.Rounded.LiveTv,
                                contentDescription = null,
                                modifier = Modifier.size(AssistChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }

        if (sports.isNotEmpty()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedSportId == null,
                    onClick = { onSportSelect(null) },
                    enabled = !loading,
                    label = { Text("All sports") },
                )
                sports.forEach { sport ->
                    FilterChip(
                        selected = selectedSportId == sport.id,
                        onClick = { onSportSelect(sport.id) },
                        enabled = !loading,
                        label = { Text(sport.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterRow(
    selected: StreamFeedFilter,
    onSelect: (StreamFeedFilter) -> Unit,
    loading: Boolean,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StreamFeedFilter.entries.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                enabled = !loading,
                label = { Text(option.label) },
                leadingIcon = if (option == StreamFeedFilter.Live) {
                    {
                        Icon(
                            Icons.Rounded.LiveTv,
                            contentDescription = null,
                            modifier = Modifier.size(AssistChipDefaults.IconSize),
                        )
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun StreamList(
    streams: List<PitSportStream>,
    onOpen: (PitSportStream) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(streams, key = { it.id }) { stream ->
            StreamCard(stream = stream, onOpen = { onOpen(stream) })
        }
    }
}

@Composable
private fun StreamCard(stream: PitSportStream, onOpen: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            AssistChip(
                onClick = {},
                enabled = false,
                label = { Text(stream.category) },
                colors = AssistChipDefaults.assistChipColors(
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
            Text(
                stream.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp),
            )
            if (stream.startLabel.isNotBlank()) {
                Text(
                    stream.startLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun StreamDetailScreen(
    stream: PitSportStream,
    state: DetailUiState,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stream.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (stream.startLabel.isNotBlank()) {
                    Text(
                        stream.startLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        when (state) {
            DetailUiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            is DetailUiState.Error -> {
                ErrorPane(message = state.message, onRetry = onBack)
            }
            is DetailUiState.Success -> {
                StreamPlayerContent(
                    feed = state.feed,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun StreamedMatchList(
    matches: List<StreamedMatch>,
    onOpen: (StreamedMatch) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(matches, key = { it.id }) { match ->
            StreamedMatchCard(match = match, onOpen = { onOpen(match) })
        }
    }
}

@Composable
private fun StreamedMatchCard(match: StreamedMatch, onOpen: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = { Text(match.categoryLabel) },
                    colors = AssistChipDefaults.assistChipColors(
                        disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
                if (match.popular) {
                    AssistChip(
                        onClick = {},
                        enabled = false,
                        label = { Text("Popular") },
                    )
                }
            }
            Text(
                match.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp),
            )
            if (match.homeTeam != null && match.awayTeam != null) {
                Text(
                    "${match.homeTeam} vs ${match.awayTeam}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (match.dateLabel.isNotBlank()) {
                Text(
                    match.dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (match.sources.isNotEmpty()) {
                Text(
                    "${match.sources.size} source(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StreamedMatchDetailScreen(
    match: StreamedMatch,
    state: StreamedDetailUiState,
    gatewayBase: () -> String,
    proxyEnabled: Boolean,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    match.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
            is StreamedDetailUiState.Error -> {
                ErrorPane(message = state.message, onRetry = onBack)
            }
            is StreamedDetailUiState.Success -> {
                StreamedPlayerContent(
                    match = state.match,
                    streams = state.streams,
                    gatewayBase = gatewayBase,
                    proxyEnabled = proxyEnabled,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamedPlayerContent(
    match: StreamedMatch,
    streams: List<StreamedStream>,
    gatewayBase: () -> String,
    proxyEnabled: Boolean,
    onOpenUrl: (String) -> Unit,
) {
    val hlsRepository = remember(gatewayBase) {
        StreamedHlsRepository(gatewayBase = gatewayBase)
    }
    var selectedIndex by remember(streams) { mutableStateOf(0) }
    val selectedStream = streams.getOrNull(selectedIndex) ?: streams.firstOrNull()
    var playbackState by remember(selectedStream?.embedUrl, proxyEnabled) {
        mutableStateOf<StreamedPlaybackUiState>(StreamedPlaybackUiState.Loading)
    }

    LaunchedEffect(selectedStream?.embedUrl, proxyEnabled) {
        val embed = selectedStream?.embedUrl?.trim().orEmpty()
        if (embed.isBlank()) {
            playbackState = StreamedPlaybackUiState.Error("No embed URL for this stream")
            return@LaunchedEffect
        }
        if (!proxyEnabled) {
            playbackState = StreamedPlaybackUiState.Error(
                "Enable the proxy in settings for in-app playback, or open the embed in your browser.",
            )
            return@LaunchedEffect
        }
        playbackState = StreamedPlaybackUiState.Loading
        playbackState = try {
            val relay = hlsRepository.resolveRelayUrl(embed)
            StreamedPlaybackUiState.Ready(relay)
        } catch (e: PitSportException) {
            StreamedPlaybackUiState.Error(e.message ?: "Could not start stream")
        } catch (e: Exception) {
            StreamedPlaybackUiState.Error("Could not start stream. Try Open in browser.")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            match.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        if (streams.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                streams.forEachIndexed { index, stream ->
                    FilterChip(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        label = { Text(stream.label) },
                    )
                }
            }
        }

        when {
            selectedStream == null -> {
                Text(
                    "No streams available for this match.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                when (val state = playbackState) {
                    StreamedPlaybackUiState.Loading -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f),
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
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    is StreamedPlaybackUiState.Ready -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black,
                        ) {
                            StreamedHlsPlayerView(
                                relayUrl = state.relayUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f),
                            )
                        }
                    }
                }
                Text(
                    selectedStream.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                EmbedLinkActions(
                    url = selectedStream.embedUrl,
                    shareTitle = match.title,
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

private sealed interface StreamedPlaybackUiState {
    data object Loading : StreamedPlaybackUiState
    data class Ready(val relayUrl: String) : StreamedPlaybackUiState
    data class Error(val message: String) : StreamedPlaybackUiState
}

@Composable
private fun StreamedEmptyPane(filter: StreamedMatchFilter, onRefresh: () -> Unit) {
    Box(
        Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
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
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 16.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text("Refresh", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun EmptyPane(filter: StreamFeedFilter, onRefresh: () -> Unit) {
    Box(
        Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (filter) {
                    StreamFeedFilter.Live -> "Nothing live right now."
                    StreamFeedFilter.All -> "No upcoming events listed."
                    StreamFeedFilter.Next24h -> "No events in the next 24 hours."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 16.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text("Refresh", modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ErrorPane(message: String, onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(20.dp),
                )
            }
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.padding(top = 16.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Try again")
            }
        }
    }
}

@Composable
private fun StreamPlayerContent(
    feed: PitSportFeed,
    onOpenUrl: (String) -> Unit,
) {
    val repository = remember { PitSportRepository() }
    val feeds = feed.feeds
    var selectedIndex by remember(feeds) { mutableStateOf(0) }
    val selectedFeed = feeds.getOrNull(selectedIndex) ?: feeds.firstOrNull()
    var playbackState by remember(selectedFeed?.iframe) { mutableStateOf<PlaybackUiState>(PlaybackUiState.Loading) }

    LaunchedEffect(selectedFeed?.iframe) {
        val embed = selectedFeed?.iframe ?: return@LaunchedEffect
        playbackState = PlaybackUiState.Loading
        playbackState = try {
            PlaybackUiState.Ready(repository.resolvePlayback(embed))
        } catch (e: PitSportException) {
            PlaybackUiState.Error(e.message ?: "Could not load stream")
        } catch (_: Exception) {
            PlaybackUiState.Error("Could not resolve playback link")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            feed.stream.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )

        feed.twitchChat?.takeIf { it.isNotBlank() }?.let { chat ->
            Text(
                "Chat: $chat",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (feeds.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                feeds.forEachIndexed { index, item ->
                    FilterChip(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        label = {
                            Text(item.customText?.takeIf { it.isNotBlank() } ?: "Feed ${index + 1}")
                        },
                    )
                }
            }
        }

        when {
            selectedFeed == null -> {
                Text(
                    "No playable feeds for this event.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            playbackState is PlaybackUiState.Loading -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black,
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            playbackState is PlaybackUiState.Error -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        (playbackState as PlaybackUiState.Error).message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                EmbedLinkActions(
                    url = selectedFeed.iframe,
                    shareTitle = feed.stream.title,
                    openLabel = "Open embed in browser",
                    onOpenUrl = onOpenUrl,
                )
            }
            playbackState is PlaybackUiState.Ready -> {
                val source = (playbackState as PlaybackUiState.Ready).source
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black,
                ) {
                    StreamPlayerView(
                        source = source,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    )
                }
                if (source.title.isNotBlank()) {
                    Text(
                        source.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                EmbedLinkActions(
                    url = selectedFeed.iframe,
                    shareTitle = feed.stream.title,
                    openLabel = "Open embed in browser",
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun EmbedLinkActions(
    url: String,
    shareTitle: String,
    openLabel: String = "Open in browser",
    onOpenUrl: (String) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(
            onClick = { onOpenUrl(url) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
            Text(openLabel, modifier = Modifier.padding(start = 8.dp))
        }
        OutlinedButton(
            onClick = { shareLink(context, url, shareTitle) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Rounded.Share, contentDescription = null)
            Text("Share link", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private sealed interface PlaybackUiState {
    data object Loading : PlaybackUiState
    data class Ready(val source: PlaybackSource) : PlaybackUiState
    data class Error(val message: String) : PlaybackUiState
}

@Composable
private fun StreamPlayerView(
    source: PlaybackSource,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    AndroidView(
        modifier = modifier,
        factory = { createStreamWebView(context.applicationContext, source) },
        update = { webView -> reloadStreamWebView(webView, source) },
        onRelease = { webView -> destroyStreamWebView(webView) },
    )
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun shareLink(context: Context, url: String, title: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, url)
        }
        context.startActivity(Intent.createChooser(intent, "Share link"))
    }
}

internal fun List<PitSportStream>.toModuleWidgetSnapshot(filter: StreamFeedFilter): com.coffee.app.module.ModuleWidgetSnapshot {
    val headline = when {
        isEmpty() -> when (filter) {
            StreamFeedFilter.Live -> "Nothing live"
            StreamFeedFilter.All -> "No events listed"
            StreamFeedFilter.Next24h -> "Nothing in 24h"
        }
        filter == StreamFeedFilter.Live -> "$size live now"
        else -> "${size} events"
    }
    val subtitle = firstOrNull()?.title.orEmpty()
    val lines = take(3).map { stream ->
        buildString {
            append(stream.category)
            if (stream.startLabel.isNotBlank()) {
                append(" · ")
                append(stream.startLabel)
            }
        }
    }
    return com.coffee.app.module.ModuleWidgetSnapshot(
        moduleId = PitSportWidgetContributor.MANIFEST_ID,
        title = "SportsStream",
        headline = headline,
        subtitle = subtitle,
        detailLines = lines,
        updatedAt = System.currentTimeMillis(),
    )
}
