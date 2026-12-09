package com.crimsonangel.anime

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import dalvik.system.PathClassLoader
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.AnimeSourceFactory
import java.io.File

/**
 * Loads Aniyomi-compatible anime extension APKs and private .ext bundles for CrimsonAngel.
 */
@SuppressLint("PackageManagerGetSignatures")
object CrimsonAnimeExtensionLoader {

    private const val TAG = "CrimsonAnimeLoader"
    private const val EXTENSION_FEATURE = "tachiyomi.animeextension"
    private const val METADATA_SOURCE_CLASS = "tachiyomi.animeextension.class"
    private const val METADATA_SOURCE_FACTORY = "tachiyomi.animeextension.factory"
    private const val METADATA_NSFW = "tachiyomi.animeextension.nsfw"

    @Suppress("DEPRECATION")
    private val PACKAGE_FLAGS = PackageManager.GET_CONFIGURATIONS or
        PackageManager.GET_META_DATA

    fun getPrivateExtensionDir(context: Context): File {
        return File(context.filesDir, "crimson_anime_exts").apply { mkdirs() }
    }

    fun loadInstalledExtensions(context: Context): List<CrimsonAnimeExtension> {
        val pm = context.packageManager
        val installed = mutableListOf<Pair<PackageInfo, Boolean>>()

        @Suppress("DEPRECATION")
        val sysPackages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
        } else {
            pm.getInstalledPackages(PACKAGE_FLAGS)
        }
        for (pkg in sysPackages) {
            if (isPackageAnExtension(pkg)) {
                installed.add(pkg to false)
            }
        }

        val privDir = getPrivateExtensionDir(context)
        val extFiles = privDir.listFiles { f -> f.isFile && (f.name.endsWith(".ext") || f.name.endsWith(".apk")) }
            ?: emptyArray()
        for (file in extFiles) {
            @Suppress("DEPRECATION")
            val pkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(PACKAGE_FLAGS.toLong()))
            } else {
                pm.getPackageArchiveInfo(file.absolutePath, PACKAGE_FLAGS)
            } ?: continue
            pkg.applicationInfo?.sourceDir = file.absolutePath
            pkg.applicationInfo?.publicSourceDir = file.absolutePath
            if (isPackageAnExtension(pkg)) {
                installed.add(pkg to true)
            }
        }

        return installed.mapNotNull { (pkg, isPrivate) ->
            loadExtension(context, pkg, isPrivate)
        }
    }

    fun installPrivateExtensionFile(context: Context, apkFile: File, pkgName: String): Boolean {
        return try {
            val target = File(getPrivateExtensionDir(context), "$pkgName.ext")
            apkFile.copyTo(target, overwrite = true)
            target.setReadOnly()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to install private anime extension $pkgName: ${e.message}")
            false
        }
    }

    fun uninstallPrivateExtension(context: Context, pkgName: String) {
        File(getPrivateExtensionDir(context), "$pkgName.ext").delete()
        File(getPrivateExtensionDir(context), "$pkgName.apk").delete()
    }

    private fun isPackageAnExtension(pkgInfo: PackageInfo): Boolean {
        return pkgInfo.reqFeatures.orEmpty().any { it.name == EXTENSION_FEATURE }
    }

    private fun loadExtension(
        context: Context,
        pkgInfo: PackageInfo,
        isPrivate: Boolean,
    ): CrimsonAnimeExtension? {
        val appInfo = pkgInfo.applicationInfo ?: return null
        val pkgManager = context.packageManager
        val metaData = appInfo.metaData ?: return null

        val sourceClassEntry = metaData.getString(METADATA_SOURCE_CLASS)
            ?: metaData.getString(METADATA_SOURCE_FACTORY)
            ?: return null

        val classLoader = try {
            PathClassLoader(appInfo.sourceDir, appInfo.nativeLibraryDir, context.classLoader)
        } catch (e: Throwable) {
            Log.e(TAG, "ClassLoader failed for ${pkgInfo.packageName}: ${e.message}")
            return null
        }

        val sources = sourceClassEntry.split(";").mapNotNull { rawClass ->
            val className = rawClass.trim().let {
                if (it.startsWith(".")) pkgInfo.packageName + it else it
            }
            try {
                when (val obj = Class.forName(className, false, classLoader).getDeclaredConstructor().newInstance()) {
                    is AnimeSource -> listOf(obj)
                    is AnimeSourceFactory -> obj.createSources()
                    else -> emptyList()
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to instantiate anime source $className: ${e.message}")
                emptyList()
            }
        }.flatten()

        if (sources.isEmpty()) return null

        val rawName = pkgManager.getApplicationLabel(appInfo).toString()
        val cleanName = rawName
            .removePrefix("Aniyomi: ")
            .removePrefix("Tachiyomi: ")
            .trim()
        val lang = sources.firstOrNull()?.lang ?: "all"
        val isNsfw = metaData.getInt(METADATA_NSFW, 0) == 1
        val icon = runCatching { pkgManager.getApplicationIcon(appInfo) }.getOrNull()

        return CrimsonAnimeExtension(
            name = cleanName,
            pkgName = pkgInfo.packageName,
            versionName = pkgInfo.versionName ?: "1.0",
            versionCode = PackageInfoCompat.getLongVersionCode(pkgInfo),
            lang = lang,
            isNsfw = isNsfw,
            sources = sources,
            icon = icon,
            isPrivate = isPrivate,
        )
    }
}
