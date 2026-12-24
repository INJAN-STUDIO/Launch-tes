package com.example.data

import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SystemLauncherRepository(private val context: Context) {

    suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        val myPkg = context.packageName
        resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != null && it.activityInfo.packageName != myPkg }
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                val act = activityInfo.name ?: return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val icon = runCatching { info.loadIcon(pm) }.getOrNull()
                val flags = activityInfo.applicationInfo?.flags ?: 0
                val isSystem = (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                InstalledApp(
                    packageName = pkg,
                    activityName = act,
                    label = label,
                    icon = icon,
                    isSystemApp = isSystem,
                )
            }
            .distinctBy { it.uniqueKey }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    suspend fun loadPinnedShortcutApps(pinnedShortcuts: List<PinnedShortcut>): List<InstalledApp> =
        withContext(Dispatchers.IO) {
            val launcherApps = context.getSystemService(LauncherApps::class.java)
            val densityDpi = context.resources.displayMetrics.densityDpi
            pinnedShortcuts.map { sc ->
                val cachedIcon = PinnedShortcutStorage.loadIconDrawable(context, sc.iconPath)
                val resolvedIcon = cachedIcon ?: runCatching {
                    if (!sc.isLegacy && sc.shortcutId.isNotBlank() && launcherApps != null) {
                        val query = LauncherApps.ShortcutQuery().apply {
                            setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
                            setPackage(sc.sourcePackage)
                            setShortcutIds(listOf(sc.shortcutId))
                        }
                        val info = launcherApps.getShortcuts(query, Process.myUserHandle())?.firstOrNull()
                        if (info != null) launcherApps.getShortcutIconDrawable(info, densityDpi) else null
                    } else {
                        null
                    }
                }.getOrNull() ?: runCatching {
                    context.packageManager.getApplicationIcon(sc.sourcePackage)
                }.getOrNull()

                InstalledApp(
                    packageName = sc.sourcePackage,
                    activityName = sc.activityName,
                    label = sc.label,
                    icon = resolvedIcon,
                    isSystemApp = false,
                    shortcut = sc,
                )
            }
        }

    fun launchApp(app: InstalledApp): Boolean = runCatching {
        val shortcut = app.shortcut
        if (shortcut != null) {
            if (!shortcut.isLegacy && shortcut.shortcutId.isNotBlank()) {
                val launcherApps = context.getSystemService(LauncherApps::class.java)
                val launched = if (launcherApps != null) {
                    runCatching {
                        launcherApps.startShortcut(
                            shortcut.sourcePackage,
                            shortcut.shortcutId,
                            null,
                            null,
                            Process.myUserHandle(),
                        )
                        true
                    }.getOrDefault(false)
                } else {
                    false
                }
                if (launched) return@runCatching true
            }
            if (shortcut.legacyIntentUri.isNotBlank()) {
                val parsed = Intent.parseUri(shortcut.legacyIntentUri, Intent.URI_INTENT_SCHEME)
                val safe = PinnedShortcutStorage.sanitizeLegacyIntent(parsed) ?: return@runCatching false
                safe.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(safe)
                return@runCatching true
            }
            return@runCatching false
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun openAppInfo(packageName: String): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun uninstallApp(packageName: String): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun shareApp(app: InstalledApp): Boolean = runCatching {
        val shareText = if (app.shortcut != null) {
            val url = PinnedShortcutStorage.extractShareableUrl(app.shortcut)
            if (url != null) "${app.label}\n$url" else app.label
        } else {
            "${app.label}\nhttps://play.google.com/store/apps/details?id=${app.packageName}"
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, app.label)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${app.label}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun isDefaultHomeLauncher(): Boolean {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun buildDefaultHomeRequestIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun openHomeSettings(): Boolean = runCatching {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    suspend fun applySystemWallpaper(config: LauncherConfig): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val customUri = config.customWallpaperUri
            if (!customUri.isNullOrBlank()) {
                val uri = Uri.parse(customUri)
                val bitmap = decodeSafeWallpaperFromUri(uri, maxDimension = 2160)
                if (bitmap != null) {
                    wm.setBitmap(bitmap)
                    bitmap.recycle()
                    return@runCatching true
                }
                return@runCatching false
            }

            when (val asset = ThemeCatalog.wallpaperById(config.wallpaperId)) {
                is WallpaperAsset.DrawableAsset -> {
                    val opts = BitmapFactory.Options().apply { inScaled = false }
                    val bitmap = BitmapFactory.decodeResource(context.resources, asset.resId, opts)
                    if (bitmap != null) {
                        wm.setBitmap(bitmap)
                        bitmap.recycle()
                        true
                    } else {
                        false
                    }
                }

                is WallpaperAsset.GradientAsset -> {
                    val width = 1080
                    val height = 2400
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = LinearGradient(
                            0f,
                            0f,
                            0f,
                            height.toFloat(),
                            intArrayOf(
                                asset.topColor.toArgb(),
                                asset.midColor.toArgb(),
                                asset.bottomColor.toArgb(),
                            ),
                            floatArrayOf(0f, 0.5f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                    }
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                    wm.setBitmap(bitmap)
                    bitmap.recycle()
                    true
                }
            }
        }.getOrDefault(false)
    }

    private fun decodeSafeWallpaperFromUri(uri: Uri, maxDimension: Int): Bitmap? = runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sample = 1
        if (maxSide > maxDimension) {
            while (maxSide / sample > maxDimension) {
                sample *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()

    fun copyPhotoToInternalWallpaper(uri: Uri): String? = runCatching {
        val dir = context.filesDir
        val outFile = java.io.File(dir, "custom_wallpaper.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        if (outFile.exists() && outFile.length() > 0L) {
            Uri.fromFile(outFile).toString()
        } else {
            null
        }
    }.getOrNull()
}
