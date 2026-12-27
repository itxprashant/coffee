package com.coffee.app.module

import android.content.Context
import android.os.Environment
import android.util.Log
import dalvik.system.DexClassLoader
import kotlinx.serialization.json.Json
import java.io.File

private const val TAG = "CoffeeModuleLoader"
private const val BUNDLE_DEX = "module.dex"
private const val BUNDLE_JAR = "module.jar"
private const val BUNDLE_MANIFEST = "manifest.json"

data class ModuleLoadDiagnostics(
    val directory: String = "",
    val canRead: Boolean = false,
    val foldersFound: Int = 0,
    val loadedCount: Int = 0,
    val errors: List<String> = emptyList(),
)

/**
 * Loads dynamic modules from Internal storage / coffee_modules via [DexClassLoader].
 */
class AndroidModuleLoader(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    var lastDiagnostics: ModuleLoadDiagnostics = ModuleLoadDiagnostics()
        private set

    fun modulesDirectory(): File = appModulesDirectory()

    fun sideloadDirectory(): File = coffeeModulesDir()

    fun loadAll(): List<FeatureModule> {
        val bundleDirs = discoverBundleDirs()
        val errors = mutableListOf<String>()

        if (bundleDirs.isEmpty()) {
            val appDir = appModulesDirectory()
            val sdcardDir = coffeeModulesDir()
            lastDiagnostics = ModuleLoadDiagnostics(
                directory = "${appDir.absolutePath} (also ${sdcardDir.absolutePath})",
                canRead = true,
                foldersFound = 0,
                loadedCount = 0,
                errors = listOf("No modules installed yet. Browse the store or sideload to coffee_modules."),
            )
            return emptyList()
        }

        val modules = bundleDirs.mapNotNull { bundleDir ->
            when (val result = loadBundle(bundleDir)) {
                is BundleLoadResult.Success -> result.module
                is BundleLoadResult.Failure -> {
                    errors.add("${bundleDir.name}: ${result.reason}")
                    null
                }
            }
        }

        lastDiagnostics = ModuleLoadDiagnostics(
            directory = bundleDirs.firstOrNull()?.parent ?: appModulesDirectory().absolutePath,
            canRead = true,
            foldersFound = bundleDirs.size,
            loadedCount = modules.size,
            errors = errors,
        )

        return modules
    }

    fun appModulesDirectory(): File = File(context.filesDir, "coffee_modules").also { it.mkdirs() }

    private fun discoverBundleDirs(): List<File> {
        val byId = linkedMapOf<String, File>()

        appModulesDirectory().listFiles()
            ?.filter { it.isDirectory }
            ?.forEach { byId[it.name] = it }

        val sdcardDir = coffeeModulesDir()
        if (sdcardDir.exists() && sdcardDir.canRead()) {
            sdcardDir.listFiles()
                ?.filter { it.isDirectory }
                ?.forEach { dir ->
                    byId.putIfAbsent(dir.name, dir)
                }
        } else if (sdcardDir.exists()) {
            Log.w(TAG, "Cannot read sideload directory ${sdcardDir.absolutePath}")
        }

        return byId.values.toList()
    }

    private sealed interface BundleLoadResult {
        data class Success(val module: FeatureModule) : BundleLoadResult
        data class Failure(val reason: String) : BundleLoadResult
    }

    private fun loadBundle(bundleDir: File): BundleLoadResult {
        val manifestFile = File(bundleDir, BUNDLE_MANIFEST)
        if (!manifestFile.exists()) {
            Log.w(TAG, "Skipping ${bundleDir.name}: missing $BUNDLE_MANIFEST")
            return BundleLoadResult.Failure("missing manifest.json")
        }

        val sourceDex = resolveCodeFile(bundleDir)
        if (sourceDex == null) {
            Log.w(TAG, "Skipping ${bundleDir.name}: missing $BUNDLE_DEX or $BUNDLE_JAR")
            return BundleLoadResult.Failure("missing module.dex (re-export with exportCoffeeModule)")
        }

        return try {
            val manifest = json.decodeFromString<ModuleInstallManifest>(manifestFile.readText())
            if (manifest.apiVersion != MODULE_API_VERSION) {
                val reason = "apiVersion ${manifest.apiVersion} != $MODULE_API_VERSION"
                Log.e(TAG, "Skipping ${manifest.id}: $reason")
                return BundleLoadResult.Failure(reason)
            }

            // DexClassLoader rejects writable paths (e.g. /sdcard/). Stage into app storage.
            val stagedDex = stageDex(sourceDex, manifest.id)
            val optimizedDir = File(context.codeCacheDir, "modules/${manifest.id}").apply { mkdirs() }
            val loader = DexClassLoader(
                stagedDex.absolutePath,
                optimizedDir.absolutePath,
                null,
                context.classLoader,
            )

            val entryClass = loader.loadClass(manifest.entryClass)
            val instance = entryClass.getDeclaredConstructor().newInstance()
            val apiClass = FeatureModule::class.java
            if (!apiClass.isInstance(instance)) {
                val reason = "${manifest.entryClass} does not implement FeatureModule"
                Log.e(TAG, reason)
                return BundleLoadResult.Failure(reason)
            }

            @Suppress("UNCHECKED_CAST")
            val module = instance as FeatureModule

            if (module.manifest.id != manifest.id) {
                val reason = "manifest id ${manifest.id} != module id ${module.manifest.id}"
                Log.e(TAG, reason)
                return BundleLoadResult.Failure(reason)
            }

            Log.i(TAG, "Loaded module ${manifest.id} from ${bundleDir.absolutePath}")
            val wrapped = if (module is ModuleWidgetCapable) {
                DynamicWidgetFeatureModule(module)
            } else {
                DynamicFeatureModule(module)
            }
            BundleLoadResult.Success(wrapped)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load module from ${bundleDir.absolutePath}", e)
            BundleLoadResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun resolveCodeFile(bundleDir: File): File? {
        listOf(BUNDLE_DEX, "classes.dex", BUNDLE_JAR).forEach { name ->
            File(bundleDir, name).takeIf { it.exists() }?.let { return it }
        }
        return null
    }

    /** Copy sideloaded dex into private storage; Android only loads read-only dex files. */
    private fun stageDex(source: File, moduleId: String): File {
        val stageDir = File(context.filesDir, "installed_modules/$moduleId").apply { mkdirs() }
        val staged = File(stageDir, BUNDLE_DEX)
        val needsCopy = !staged.exists() ||
            source.lastModified() > staged.lastModified() ||
            source.length() != staged.length()

        if (needsCopy) {
            val temp = File(stageDir, "$BUNDLE_DEX.tmp")
            source.inputStream().use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            if (staged.exists()) staged.delete()
            check(temp.renameTo(staged)) { "Failed to stage module dex for $moduleId" }
        }

        staged.setReadOnly()
        return staged
    }

    companion object {
        fun coffeeModulesDir(): File {
            @Suppress("DEPRECATION")
            return File(Environment.getExternalStorageDirectory(), "coffee_modules")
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

    @androidx.compose.runtime.Composable
    override fun HomeGlance(onOpen: () -> Unit) = delegate.HomeGlance(onOpen)
}

private class DynamicWidgetFeatureModule(
    private val delegate: FeatureModule,
) : FeatureModule, ModuleWidgetCapable {
    override val manifest: ModuleManifest =
        delegate.manifest.copy(source = ModuleSource.DYNAMIC)

    @androidx.compose.runtime.Composable
    override fun Screen() = delegate.Screen()

    @androidx.compose.runtime.Composable
    override fun HomeGlance(onOpen: () -> Unit) = delegate.HomeGlance(onOpen)

    override fun createWidgetContributor(context: android.content.Context): ModuleWidgetContributor =
        (delegate as ModuleWidgetCapable).createWidgetContributor(context)
}
