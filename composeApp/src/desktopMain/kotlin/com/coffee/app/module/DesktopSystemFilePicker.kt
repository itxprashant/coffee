package com.coffee.app.module

import java.awt.FileDialog
import java.awt.Frame
import java.awt.Window
import java.io.File
import javax.swing.JFileChooser
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext

private sealed interface PickerResult {
    data object Cancelled : PickerResult
    data object Failed : PickerResult
    data class Selected(val file: File) : PickerResult
}

object DesktopSystemFilePicker {
    /** Module-import picker: a folder containing module.jar + manifest.json, or module.jar directly. */
    suspend fun pickSource(parent: Window?, modulesRoot: File): File? {
        if (!isMac() && !isWindows()) {
            when (val result = withContext(Dispatchers.IO) {
                runLinuxPicker(linuxFolderCommand(startPathFor(modulesRoot), MODULE_IMPORT_TITLE))
            }) {
                is PickerResult.Selected -> return result.file
                PickerResult.Cancelled -> return null
                PickerResult.Failed -> Unit
            }
        }
        return withContext(Dispatchers.Swing) {
            pickSwingDirectory(parent, modulesRoot, MODULE_IMPORT_TITLE) ?: pickJarFile(parent)
        }
    }

    /** Generic folder picker exposed to modules via the host. */
    suspend fun pickDirectory(parent: Window?, start: File = userHome(), title: String = "Choose a folder"): File? {
        if (!isMac() && !isWindows()) {
            when (val result = withContext(Dispatchers.IO) {
                runLinuxPicker(linuxFolderCommand(startPathFor(start), title))
            }) {
                is PickerResult.Selected -> return result.file
                PickerResult.Cancelled -> return null
                PickerResult.Failed -> Unit
            }
        }
        return withContext(Dispatchers.Swing) { pickSwingDirectory(parent, start, title) }
    }

    /** Generic file picker exposed to modules via the host. [extensions] are lowercase, no dot. */
    suspend fun pickFile(
        parent: Window?,
        extensions: List<String> = emptyList(),
        start: File = userHome(),
        title: String = "Choose a file",
    ): File? {
        if (!isMac() && !isWindows()) {
            when (val result = withContext(Dispatchers.IO) {
                runLinuxPicker(linuxFileCommand(startPathFor(start), extensions, title))
            }) {
                is PickerResult.Selected -> return result.file
                PickerResult.Cancelled -> return null
                PickerResult.Failed -> Unit
            }
        }
        return withContext(Dispatchers.Swing) { pickSwingFile(parent, start, extensions, title) }
    }

    private fun pickJarFile(parent: Window?): File? {
        val owner = parent as? Frame
        val dialog = FileDialog(owner, "Select module.jar", FileDialog.LOAD).apply {
            filenameFilter = java.io.FilenameFilter { _, name ->
                name.equals("module.jar", ignoreCase = true) || !name.contains('.')
            }
        }
        dialog.isVisible = true
        val directory = dialog.directory ?: return null
        val file = dialog.file ?: return null
        return File(directory, file)
    }

    private fun runLinuxPicker(command: Array<String>?): PickerResult {
        command ?: return PickerResult.Failed
        return runCatching {
            val process = ProcessBuilder(*command)
                .redirectErrorStream(true)
                .apply { applyDesktopEnvironment(environment()) }
                .start()
            val output = process.inputStream.bufferedReader().readText()
            // The picker may emit GTK/Qt warnings before the selected path; keep the
            // last non-blank line, which is the actual selection.
            val selected = output.lineSequence().map { it.trim() }.lastOrNull { it.isNotBlank() }.orEmpty()
            when (val code = process.waitFor()) {
                0 -> if (selected.isNotBlank()) {
                    PickerResult.Selected(File(selected))
                } else {
                    System.err.println("Coffee: picker returned no path (cmd=${command.firstOrNull()})")
                    PickerResult.Failed
                }
                1 -> PickerResult.Cancelled
                else -> {
                    System.err.println("Coffee: picker exited $code: ${output.trim()}")
                    PickerResult.Failed
                }
            }
        }.getOrElse {
            System.err.println("Coffee: failed to launch picker (${command.firstOrNull()}): ${it.message}")
            PickerResult.Failed
        }
    }

    /**
     * Prefer kdialog on KDE and on wlroots compositors (Hyprland, sway, river, …) where the
     * Swing/AWT chooser is unreliable under XWayland; otherwise zenity, then whatever is available.
     */
    private fun linuxFolderCommand(startPath: String, title: String): Array<String>? {
        val zenity = resolveExecutable("zenity")
        val kdialog = resolveExecutable("kdialog")
        fun kdialogCmd() = arrayOf(kdialog!!, "--getexistingdirectory", startPath, "--title", title)
        fun zenityCmd() = arrayOf(
            zenity!!,
            "--file-selection",
            "--directory",
            "--modal",
            "--title=$title",
            "--filename=$startPath/",
        )
        return when {
            (isKdeDesktop() || isWlrootsCompositor()) && kdialog != null -> kdialogCmd()
            zenity != null -> zenityCmd()
            kdialog != null -> kdialogCmd()
            else -> null
        }
    }

    private fun linuxFileCommand(startPath: String, extensions: List<String>, title: String): Array<String>? {
        val zenity = resolveExecutable("zenity")
        val kdialog = resolveExecutable("kdialog")
        val globs = extensions.filter { it.isNotBlank() }.map { "*.${it.trimStart('.')}" }
        fun kdialogCmd(): Array<String> {
            val base = mutableListOf(kdialog!!, "--getopenfilename", startPath)
            if (globs.isNotEmpty()) base += "${globs.joinToString(" ")}|Supported files"
            base += listOf("--title", title)
            return base.toTypedArray()
        }
        fun zenityCmd(): Array<String> {
            val base = mutableListOf(zenity!!, "--file-selection", "--modal", "--title=$title", "--filename=$startPath/")
            if (globs.isNotEmpty()) base += "--file-filter=Supported files | ${globs.joinToString(" ")}"
            return base.toTypedArray()
        }
        return when {
            (isKdeDesktop() || isWlrootsCompositor()) && kdialog != null -> kdialogCmd()
            zenity != null -> zenityCmd()
            kdialog != null -> kdialogCmd()
            else -> null
        }
    }

    private fun pickMacDirectory(parent: Window?, title: String): File? {
        System.setProperty("apple.awt.fileDialogForDirectories", "true")
        return try {
            val dialog = FileDialog(parent as? Frame, title, FileDialog.LOAD)
            dialog.isVisible = true
            val directory = dialog.directory ?: return null
            val file = dialog.file
            if (file != null) File(directory, file) else File(directory)
        } finally {
            System.setProperty("apple.awt.fileDialogForDirectories", "false")
        }
    }

    private fun pickSwingDirectory(parent: Window?, start: File, title: String): File? {
        if (isMac()) return pickMacDirectory(parent, title)

        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        val chooser = JFileChooser(start.takeIf { it.isDirectory } ?: start.parentFile ?: userHome()).apply {
            dialogTitle = title
            fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            isAcceptAllFileFilterUsed = false
        }
        val owner = parent as? java.awt.Component
        (parent as? Frame)?.toFront()
        val result = if (owner != null) chooser.showOpenDialog(owner) else chooser.showOpenDialog(null)
        return if (result != JFileChooser.APPROVE_OPTION) null else chooser.selectedFile
    }

    private fun pickSwingFile(parent: Window?, start: File, extensions: List<String>, title: String): File? {
        if (isMac()) {
            val dialog = FileDialog(parent as? Frame, title, FileDialog.LOAD).apply {
                if (extensions.isNotEmpty()) {
                    filenameFilter = java.io.FilenameFilter { _, name ->
                        extensions.any { name.endsWith(".${it.trimStart('.')}", ignoreCase = true) }
                    }
                }
            }
            dialog.isVisible = true
            val dir = dialog.directory ?: return null
            val file = dialog.file ?: return null
            return File(dir, file)
        }

        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
        val chooser = JFileChooser(start.takeIf { it.isDirectory } ?: start.parentFile ?: userHome()).apply {
            dialogTitle = title
            fileSelectionMode = JFileChooser.FILES_ONLY
            if (extensions.isNotEmpty()) {
                isAcceptAllFileFilterUsed = false
                fileFilter = FileNameExtensionFilter(
                    "Supported files",
                    *extensions.map { it.trimStart('.') }.toTypedArray(),
                )
            }
        }
        val owner = parent as? java.awt.Component
        (parent as? Frame)?.toFront()
        val result = if (owner != null) chooser.showOpenDialog(owner) else chooser.showOpenDialog(null)
        return if (result != JFileChooser.APPROVE_OPTION) null else chooser.selectedFile
    }

    private fun resolveExecutable(name: String): String? {
        sequenceOf(
            "/usr/bin/$name",
            "/bin/$name",
            "/usr/local/bin/$name",
        ).map(::File).firstOrNull { it.canExecute() }?.absolutePath?.let { return it }

        System.getenv("PATH")
            ?.split(':')
            ?.asSequence()
            ?.map { File(it, name) }
            ?.firstOrNull { it.canExecute() }
            ?.absolutePath
            ?.let { return it }

        return null
    }

    private fun startPathFor(start: File): String =
        (start.takeIf { it.isDirectory } ?: start.parentFile?.takeIf { it.isDirectory } ?: userHome()).absolutePath

    private fun userHome(): File = File(System.getProperty("user.home") ?: ".")

    private fun applyDesktopEnvironment(env: MutableMap<String, String>) {
        listOf(
            "DISPLAY",
            "WAYLAND_DISPLAY",
            "XDG_RUNTIME_DIR",
            "DBUS_SESSION_BUS_ADDRESS",
            "XDG_SESSION_TYPE",
            "XDG_CURRENT_DESKTOP",
            "DESKTOP_SESSION",
            "GDK_BACKEND",
            "QT_QPA_PLATFORM",
        ).forEach { key ->
            System.getenv(key)?.let { env[key] = it }
        }
    }

    private fun isMac(): Boolean =
        System.getProperty("os.name").contains("Mac", ignoreCase = true)

    private fun isWindows(): Boolean =
        System.getProperty("os.name").contains("Windows", ignoreCase = true)

    private fun isKdeDesktop(): Boolean {
        val desktop = System.getenv("XDG_CURRENT_DESKTOP").orEmpty()
        val session = System.getenv("DESKTOP_SESSION").orEmpty()
        return desktop.contains("KDE", ignoreCase = true) ||
            session.contains("plasma", ignoreCase = true) ||
            session.contains("kde", ignoreCase = true)
    }

    /** wlroots-based Wayland compositors where the AWT/Swing chooser is flaky under XWayland. */
    private fun isWlrootsCompositor(): Boolean {
        val markers = listOf(
            System.getenv("XDG_CURRENT_DESKTOP"),
            System.getenv("DESKTOP_SESSION"),
            System.getenv("XDG_SESSION_DESKTOP"),
        ).joinToString(" ") { it.orEmpty() }
        val wlroots = listOf("hyprland", "sway", "river", "wayfire", "niri", "labwc", "wlroots")
        if (System.getenv("HYPRLAND_INSTANCE_SIGNATURE") != null) return true
        if (System.getenv("SWAYSOCK") != null) return true
        return wlroots.any { markers.contains(it, ignoreCase = true) }
    }

    private const val MODULE_IMPORT_TITLE = "Import Coffee module folder"
}
