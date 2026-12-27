package com.coffee.app.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.coffee.app.module.ModuleHost
import com.coffee.app.module.PickedDocument
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Holds the in-flight pick so the activity-result callbacks can resume the suspended caller. */
private class PendingPick {
    var deferred: CompletableDeferred<Uri?>? = null

    fun begin(): CompletableDeferred<Uri?> {
        deferred?.complete(null)
        return CompletableDeferred<Uri?>().also { deferred = it }
    }

    fun finish(uri: Uri?) {
        deferred?.complete(uri)
        deferred = null
    }
}

@Composable
actual fun rememberModuleHost(): ModuleHost {
    val context = LocalContext.current
    val pending = remember { PendingPick() }

    val openFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> pending.finish(uri) }

    val openTree = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> pending.finish(uri) }

    return remember(context) {
        AndroidModuleHost(
            context = context.applicationContext,
            pending = pending,
            launchFile = { mimeTypes -> openFile.launch(mimeTypes) },
            launchTree = { openTree.launch(null) },
        )
    }
}

private class AndroidModuleHost(
    private val context: Context,
    private val pending: PendingPick,
    private val launchFile: (Array<String>) -> Unit,
    private val launchTree: () -> Unit,
) : ModuleHost {

    override suspend fun pickFile(extensions: List<String>): PickedDocument? {
        val uri = withContext(Dispatchers.Main) {
            val deferred = pending.begin()
            runCatching { launchFile(mimeTypesFor(extensions)) }
                .onFailure { pending.finish(null) }
            deferred
        }.await() ?: return null
        persistRead(uri)
        return AndroidPickedDocument(context, uri)
    }

    override suspend fun pickFolder(): PickedDocument? {
        val uri = withContext(Dispatchers.Main) {
            val deferred = pending.begin()
            runCatching { launchTree() }.onFailure { pending.finish(null) }
            deferred
        }.await() ?: return null
        persistRead(uri)
        return AndroidPickedDocument(context, uri)
    }

    private fun persistRead(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun mimeTypesFor(extensions: List<String>): Array<String> {
        if (extensions.isEmpty()) return arrayOf("*/*")
        val map = MimeTypeMap.getSingleton()
        val types = extensions
            .map { it.trimStart('.').lowercase() }
            .mapNotNull { map.getMimeTypeFromExtension(it) }
            .distinct()
        return if (types.isNotEmpty() && types.size == extensions.size) types.toTypedArray() else arrayOf("*/*")
    }
}

private class AndroidPickedDocument(
    private val context: Context,
    private val uri: Uri,
) : PickedDocument {

    override val name: String = resolveName()
    override val location: String = uri.toString()

    override suspend fun readBytes(): ByteArray = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Unable to open $uri")
    }

    private fun resolveName(): String {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/') ?: uri.toString()
    }
}
