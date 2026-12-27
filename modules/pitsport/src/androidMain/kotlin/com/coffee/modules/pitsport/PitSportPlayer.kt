package com.coffee.modules.pitsport

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

private const val DESKTOP_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

private val blockedNavigationPatterns = listOf(
    "intent://",
    "pyppo.com",
    "llvpn.com",
    "market://",
)

internal fun buildPlayerHtml(source: PlaybackSource): String {
    val slug = embedSlugFromUrl(source.embedUrl).orEmpty()
    return when (source.method.lowercase().trim()) {
        "jwp2p" -> buildJwp2pPlayerHtml(source.url, slug)
        "jwp", "player", "hls" -> buildJwPlayerHtml(source.url)
        "salamus" -> buildIframePlayerHtml(slug, source.embedUrl)
        else -> buildJwPlayerHtml(source.url)
    }
}

private fun buildJwPlayerHtml(streamUrl: String): String {
    val url = jsString(streamUrl)
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
          <style>
            html, body, #player { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://pushembdz.store/js/jwplayer.js"></script>
          <script>
            jwplayer('player').setup({
              file: $url,
              width: '100%',
              height: '100%',
              type: 'hls',
              autostart: true,
              mute: false
            });
          </script>
        </body>
        </html>
    """.trimIndent()
}

private fun buildJwp2pPlayerHtml(streamUrl: String, slug: String): String {
    val url = jsString(streamUrl)
    val channelId = jsString(slug)
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
          <style>
            html, body, #player { margin: 0; padding: 0; width: 100%; height: 100%; background: #000; overflow: hidden; }
            .jwplayer, .jw-media, video { width: 100% !important; height: 100% !important; }
          </style>
        </head>
        <body>
          <div id="player"></div>
          <script src="https://cdn.jsdelivr.net/npm/@swarmcloud/hls@2.17.17/hls.min.js"></script>
          <script src="https://cdn.jsdelivr.net/npm/swarmcloud-jwplayer-hlsjs@0.1.3/dist/jwplayer.hlsjs.js"></script>
          <script src="https://pushembdz.store/js/jwplayer.js"></script>
          <script>
            (function () {
              var source = $url;
              var slug = $channelId;
              var p2pConfig = {
                logLevel: 'error',
                swFile: 'https://pushembdz.store/js/sw.js?v=1.7',
                live: true,
                announce: 'https://ann.pitcheck.space/v1',
                token: 'PIT',
                channelId: slug,
                startFromSegmentOffset: 0,
                dcDownloadTimeout: 45,
                httpLoadTime: 7.5,
                trickleICE: true
              };

              function setupPlayer() {
                var player = jwplayer('player');
                player.setup({
                  file: source,
                  width: '100%',
                  height: '100%',
                  type: 'hls',
                  mute: false,
                  autostart: true,
                  hlsjsdefault: true,
                  hlsjsConfig: {
                    p2pConfig: p2pConfig,
                    maxBufferSize: 0,
                    maxBufferLength: 6,
                    liveSyncDurationCount: 3
                  }
                });
                if (window.jwplayer_hls_provider) {
                  jwplayer_hls_provider.attach();
                }
              }

              var started = false;
              function setupPlayerOnce() {
                if (started) return;
                started = true;
                setupPlayer();
              }

              setTimeout(setupPlayerOnce, 2500);

              if (window.Hls && Hls.P2pEngine) {
                Hls.P2pEngine.tryRegisterServiceWorker(p2pConfig).finally(setupPlayerOnce);
              } else {
                setupPlayerOnce();
              }
            })();
          </script>
        </body>
        </html>
    """.trimIndent()
}

private fun buildIframePlayerHtml(slug: String, embedUrl: String): String {
    val iframeSrc = jsString(embedUrl.ifBlank { "https://pushembdz.store/embed/$slug" })
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
          <style>
            html, body, iframe { margin: 0; padding: 0; width: 100%; height: 100%; border: 0; background: #000; overflow: hidden; }
          </style>
        </head>
        <body>
          <iframe
            src=$iframeSrc
            allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
            allowfullscreen
          ></iframe>
        </body>
        </html>
    """.trimIndent()
}

private fun jsString(value: String): String =
    "\"" + value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r") + "\""

internal fun createStreamWebView(context: Context, source: PlaybackSource): WebView {
    return WebView(context).apply {
        configurePlaybackWebView(userAgent = DESKTOP_USER_AGENT)
        reloadStreamWebView(this, source)
    }
}

private fun shouldBlockNavigation(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val lower = url.lowercase()
    return blockedNavigationPatterns.any { lower.contains(it) }
}

internal fun reloadStreamWebView(webView: WebView, source: PlaybackSource) {
    val cacheKey = "${source.method}|${source.url}|${source.embedUrl}"
    if (webView.tag == cacheKey) return
    webView.tag = cacheKey
    webView.loadDataWithBaseURL(
        "https://pushembdz.store/",
        buildPlayerHtml(source),
        "text/html",
        "UTF-8",
        null,
    )
}

internal fun destroyStreamWebView(webView: WebView) {
    webView.loadUrl("about:blank")
    webView.stopLoading()
    webView.onPause()
    webView.destroy()
}

private fun WebView.configurePlaybackWebView(userAgent: String) {
    setBackgroundColor(Color.BLACK)
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.databaseEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.loadWithOverviewMode = true
    settings.useWideViewPort = true
    settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
    settings.userAgentString = userAgent
    settings.javaScriptCanOpenWindowsAutomatically = false
    settings.setSupportMultipleWindows(false)

    CookieManager.getInstance().setAcceptCookie(true)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
    }

    webChromeClient = object : WebChromeClient() {
        override fun onPermissionRequest(request: PermissionRequest?) {
            request?.grant(request.resources)
        }
    }

    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            return shouldBlockNavigation(request?.url?.toString())
        }

        @Deprecated("Deprecated in Java")
        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
            return shouldBlockNavigation(url)
        }
    }
}
