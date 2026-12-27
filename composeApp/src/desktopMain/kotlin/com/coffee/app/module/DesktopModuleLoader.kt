package com.coffee.app.module

import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLClassLoader

private const val BUNDLE_JAR = "module.jar"
private const val BUNDLE_MANIFEST = "manifest.json"

data class DesktopModuleLoadDiagnostics(
    val directory: String = "",
    val foldersFound: Int = 0,
    val loadedCount: Int = 0,
    val errors: List<String> = emptyList(),
)

class DesktopModuleLoader {
    private val json = Json { ignoreUnknownKeys = true }
    var lastDiagnostics: DesktopModuleLoadDiagnostics = DesktopModuleLoadDiagnostics()
        private set

    fun modulesDirectory(): File =
        File(System.getProperty("user.home"), ".coffee/coffee_modules").also { it.mkdirs() }

    fun loadAll(): List<FeatureModule> {
        val root = modulesDirectory()
        val bundleDirs = root.listFiles()?.filter { it.isDirectory }.orEmpty()
        val errors = mutableListOf<String>()

        if (bundleDirs.isEmpty()) {
            lastDiagnostics = DesktopModuleLoadDiagnostics(
                directory = root.absolutePath,
                foldersFound = 0,
                loadedCount = 0,
            )
            return emptyList()
        }

        val modules = bundleDirs.mapNotNull { dir ->
            when (val result = loadBundle(dir)) {
                is BundleLoadResult.Success -> result.module
                is BundleLoadResult.Failure -> {
                    errors.add("${dir.name}: ${result.reason}")
                    null
                }
            }
        }

        lastDiagnostics = DesktopModuleLoadDiagnostics(
            directory = root.absolutePath,
            foldersFound = bundleDirs.size,
            loadedCount = modules.size,
            errors = errors,
        )
        return modules
    }

    private sealed interface BundleLoadResult {
        data class Success(val module: FeatureModule) : BundleLoadResult
        data class Failure(val reason: String) : BundleLoadResult
    }

    private fun loadBundle(bundleDir: File): BundleLoadResult {
        val manifestFile = File(bundleDir, BUNDLE_MANIFEST)
        val jarFile = File(bundleDir, BUNDLE_JAR)
        if (!manifestFile.exists()) return BundleLoadResult.Failure("missing manifest.json")
        if (!jarFile.exists()) return BundleLoadResult.Failure("missing module.jar")

        return try {
            val manifest = json.decodeFromString<ModuleInstallManifest>(manifestFile.readText())
            if (manifest.apiVersion != MODULE_API_VERSION) {
                return BundleLoadResult.Failure("apiVersion ${manifest.apiVersion} != $MODULE_API_VERSION")
            }

            val loader = URLClassLoader(
                arrayOf(jarFile.toURI().toURL()),
                FeatureModule::class.java.classLoader,
            )
            val entryClass = loader.loadClass(manifest.entryClass)
            val instance = entryClass.getDeclaredConstructor().newInstance()
            if (instance !is FeatureModule) {
                return BundleLoadResult.Failure("${manifest.entryClass} does not implement FeatureModule")
            }
            if (instance.manifest.id != manifest.id) {
                return BundleLoadResult.Failure("manifest id mismatch")
            }

            BundleLoadResult.Success(DynamicFeatureModule(instance))
        } catch (e: Exception) {
            BundleLoadResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }
}

private class DynamicFeatureModule(
    private val delegate: FeatureModule,
) : FeatureModule {
    override val manifest: ModuleManifest =
        delegate.manifest.copy(source = ModuleSource.DYNAMIC)

    @androidx.compose.runtime.Composable
    override fun Screen() = delegate.Screen()
}
