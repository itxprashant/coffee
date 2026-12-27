package com.coffee.modules.pitsport

import java.awt.Desktop
import java.net.URI

internal fun openExternalUrl(url: String) {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return
    if (!Desktop.isDesktopSupported()) return
    runCatching { Desktop.getDesktop().browse(URI(trimmed)) }
}

internal fun launchMpv(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return false
    return runCatching {
        ProcessBuilder("mpv", "--force-window=immediate", trimmed)
            .inheritIO()
            .start()
        true
    }.getOrDefault(false)
}
