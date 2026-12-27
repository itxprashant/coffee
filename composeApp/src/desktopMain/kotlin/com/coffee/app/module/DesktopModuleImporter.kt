package com.coffee.app.module

import kotlinx.serialization.json.Json
import java.io.File

class DesktopModuleImporter(
    private val modulesRoot: File,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun pickSource(): File? =
        DesktopSystemFilePicker.pickSource(DesktopWindowHolder.window, modulesRoot)

    fun importFrom(source: File): Result<String> = runCatching {
        val (jarFile, manifestFile) = resolveBundleFiles(source)
            ?: error("Select a folder containing module.jar and manifest.json, or select module.jar directly.")

        val manifest = json.decodeFromString<ModuleInstallManifest>(manifestFile.readText())
        if (manifest.apiVersion != MODULE_API_VERSION) {
            error("Module apiVersion ${manifest.apiVersion} != $MODULE_API_VERSION")
        }

        val targetDir = File(modulesRoot, manifest.id).apply { mkdirs() }
        jarFile.copyTo(File(targetDir, "module.jar"), overwrite = true)
        manifestFile.copyTo(File(targetDir, "manifest.json"), overwrite = true)
        File(targetDir, "module.dex").delete()

        manifest.id
    }

    private fun resolveBundleFiles(source: File): Pair<File, File>? {
        if (source.isDirectory) {
            val jar = File(source, "module.jar")
            val manifest = File(source, "manifest.json")
            return if (jar.isFile && manifest.isFile) jar to manifest else null
        }
        if (source.isFile && source.name.equals("module.jar", ignoreCase = true)) {
            val manifest = File(source.parentFile, "manifest.json")
            return if (manifest.isFile) source to manifest else null
        }
        if (source.isFile && source.name.equals("manifest.json", ignoreCase = true)) {
            val jar = File(source.parentFile, "module.jar")
            return if (jar.isFile) jar to source else null
        }
        return null
    }
}
