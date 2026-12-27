package com.coffee.app.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.coffee.app.module.DesktopSystemFilePicker
import com.coffee.app.module.DesktopWindowHolder
import com.coffee.app.module.ModuleHost
import com.coffee.app.module.PickedDocument
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun rememberModuleHost(): ModuleHost = remember { DesktopModuleHost() }

private class DesktopModuleHost : ModuleHost {
    override suspend fun pickFile(extensions: List<String>): PickedDocument? {
        val file = DesktopSystemFilePicker.pickFile(
            parent = DesktopWindowHolder.window,
            extensions = extensions,
        ) ?: return null
        return DesktopPickedDocument(file)
    }

    override suspend fun pickFolder(): PickedDocument? {
        val file = DesktopSystemFilePicker.pickDirectory(
            parent = DesktopWindowHolder.window,
        ) ?: return null
        return DesktopPickedDocument(file)
    }
}

private class DesktopPickedDocument(private val file: File) : PickedDocument {
    override val name: String = file.name
    override val location: String = file.absolutePath
    override suspend fun readBytes(): ByteArray = withContext(Dispatchers.IO) { file.readBytes() }
}
