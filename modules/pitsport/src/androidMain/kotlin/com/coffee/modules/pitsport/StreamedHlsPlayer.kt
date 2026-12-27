package com.coffee.modules.pitsport

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@Composable
internal fun StreamedHlsPlayerView(
    relayUrl: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            createStreamedHlsPlayerView(context, relayUrl)
        },
        update = { view ->
            reloadStreamedHlsPlayerView(view, relayUrl)
        },
        onRelease = { view ->
            releaseStreamedHlsPlayerView(view)
        },
    )
}

private fun createStreamedHlsPlayerView(context: Context, relayUrl: String): PlayerView {
    return PlayerView(context).apply {
        useController = true
        controllerShowTimeoutMs = 4_000
        player = buildExoPlayer(context, relayUrl)
        tag = relayUrl
    }
}

private fun reloadStreamedHlsPlayerView(view: PlayerView, relayUrl: String) {
    val target = relayUrl.trim()
    if (target.isBlank()) return
    if (view.tag == target) return
    view.tag = target
    view.player?.release()
    view.player = buildExoPlayer(view.context, target)
}

private fun buildExoPlayer(context: Context, relayUrl: String): ExoPlayer {
    return ExoPlayer.Builder(context).build().apply {
        setMediaItem(MediaItem.fromUri(relayUrl))
        repeatMode = Player.REPEAT_MODE_OFF
        playWhenReady = true
        prepare()
    }
}

private fun releaseStreamedHlsPlayerView(view: PlayerView) {
    view.player?.release()
    view.player = null
}
