package com.coffee.modules.pitsport

import java.util.prefs.Preferences

private const val KEY_STREAMED_PROXY = "streamed_proxy_base"
private const val KEY_STREAMED_PROXY_ENABLED = "streamed_proxy_enabled"

actual class StreamedNetworkSettings {
    private val prefs: Preferences = Preferences.userRoot().node("com/coffee/modules/pitsport")

    actual var streamedProxyEnabled: Boolean
        get() = prefs.getBoolean(KEY_STREAMED_PROXY_ENABLED, false)
        set(value) = prefs.putBoolean(KEY_STREAMED_PROXY_ENABLED, value)

    actual var streamedProxyBase: String
        get() = prefs.get(KEY_STREAMED_PROXY, "").trim()
        set(value) = prefs.put(KEY_STREAMED_PROXY, value.trim())

    actual fun effectiveStreamedProxyBase(): String {
        val custom = streamedProxyBase.trimEnd('/')
        return custom.ifBlank { DEFAULT_STREAMED_PROXY }
    }

    actual fun streamedApiBase(): String =
        if (streamedProxyEnabled) effectiveStreamedProxyBase() else DIRECT_STREAMED_API

    actual fun rewriteStreamedImageUrl(imagePath: String?, apiBase: String): String? {
        if (imagePath.isNullOrBlank()) return null
        if (imagePath.startsWith("http://") || imagePath.startsWith("https://")) return imagePath
        val base = apiBase.trimEnd('/')
        return "$base/${imagePath.removePrefix("/")}"
    }

    actual companion object {
        actual val DIRECT_STREAMED_API: String = "https://streamed.pk"
        actual val DEFAULT_STREAMED_PROXY: String = "https://4-246-65-142.sslip.io/streamed-proxy"
        actual val PROXY_HELP: String =
            "When enabled, API, HLS resolve (/api/stream), and playback relay go through your proxy. " +
                "When disabled, Coffee talks to streamed.pk directly; mpv/browser playback relay needs the proxy."
    }
}
