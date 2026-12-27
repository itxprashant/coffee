package com.coffee.app.module

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * A file or folder the user chose through the host's native system picker.
 *
 * On desktop the picker is kdialog/zenity (or the platform file dialog); on Android it is the
 * Storage Access Framework document picker. Modules never spawn their own picker — they ask the
 * host so the experience matches the user's environment (e.g. kdialog on KDE/Hyprland).
 */
interface PickedDocument {
    /** Display name including extension, e.g. `"export.json"`. */
    val name: String

    /**
     * Platform locator for the selection:
     * desktop returns an absolute filesystem path, Android returns a `content://` URI string.
     */
    val location: String

    /** Reads the full contents of a picked file. May throw for a picked folder. */
    suspend fun readBytes(): ByteArray
}

/** Convenience text reader for a picked file (UTF-8). */
suspend fun PickedDocument.readText(): String = readBytes().decodeToString()

/**
 * Capabilities the Coffee host exposes to modules. Obtain the current instance from
 * [LocalModuleHost] inside a module's [FeatureModule.Screen]. All methods suspend and must be
 * called from a coroutine scope (e.g. `rememberCoroutineScope().launch { ... }`).
 */
interface ModuleHost {
    /**
     * Opens the system file picker and returns the chosen file, or `null` if the user cancelled
     * or the picker could not be shown.
     *
     * @param extensions optional lowercase extensions without the dot (e.g. `listOf("json", "csv")`).
     *   An empty list allows any file.
     */
    suspend fun pickFile(extensions: List<String> = emptyList()): PickedDocument?

    /** Opens the system folder picker and returns the chosen directory, or `null` if cancelled. */
    suspend fun pickFolder(): PickedDocument?
}

/**
 * The host capabilities available above every module screen. This is `null` only when no host is
 * wired (for example, in a Compose preview), so modules should null-check before use.
 *
 * This is an additive contract: modules compiled before it existed are unaffected, and modules
 * that use it degrade gracefully (the value is simply `null`) when run on an older host.
 */
val LocalModuleHost = staticCompositionLocalOf<ModuleHost?> { null }
