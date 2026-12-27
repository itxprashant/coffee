package com.coffee.modules.pitsport

expect class StreamedNetworkSettings {
    var streamedProxyEnabled: Boolean
    var streamedProxyBase: String
    fun effectiveStreamedProxyBase(): String
    fun streamedApiBase(): String
    fun rewriteStreamedImageUrl(imagePath: String?, apiBase: String = streamedApiBase()): String?

    companion object {
        val DIRECT_STREAMED_API: String
        val DEFAULT_STREAMED_PROXY: String
        val PROXY_HELP: String
    }
}
