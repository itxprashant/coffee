package com.coffee.modules.pitsport

import android.content.Context

private const val PREFS = "coffee_pitsport_network"
private const val KEY_STREAMED_PROXY = "streamed_proxy_base"
private const val KEY_STREAMED_PROXY_ENABLED = "streamed_proxy_enabled"

actual class StreamedNetworkSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    actual var streamedProxyEnabled: Boolean
        get() = prefs.getBoolean(KEY_STREAMED_PROXY_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_STREAMED_PROXY_ENABLED, value).apply()
        }

    actual var streamedProxyBase: String
        get() = prefs.getString(KEY_STREAMED_PROXY, "").orEmpty().trim()
        set(value) {
            prefs.edit().putString(KEY_STREAMED_PROXY, value.trim()).apply()
        }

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
                "When disabled, Coffee talks to streamed.pk directly; in-app playback relay needs the proxy."
    }
}
