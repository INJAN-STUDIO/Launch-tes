package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object PinnedShortcutStorage {

    private const val DIR_NAME = "pinned_shortcuts"
    private const val MAX_ICON_PX = 256
    private const val MAX_PAGES = 6
    private const val GRID_ROWS = 6

    fun stableId(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun shortcutsDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun saveIconDrawable(context: Context, id: String, drawable: Drawable?): String {
        if (drawable == null) return ""
        return runCatching {
            val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                drawable.bitmap
            } else {
                val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(MAX_ICON_PX) ?: MAX_ICON_PX
                val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(MAX_ICON_PX) ?: MAX_ICON_PX
                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
            saveIconBitmap(context, id, bitmap)
        }.getOrDefault("")
    }

    fun saveIconBitmap(context: Context, id: String, source: Bitmap?): String {
        if (source == null || source.isRecycled) return ""
        return runCatching {
            val safeId = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val file = File(shortcutsDir(context), "$safeId.png")
            val scaled = if (source.width > MAX_ICON_PX || source.height > MAX_ICON_PX) {
                val ratio = MAX_ICON_PX.toFloat() / maxOf(source.width, source.height).toFloat()
                Bitmap.createScaledBitmap(
                    source,
                    (source.width * ratio).toInt().coerceAtLeast(1),
                    (source.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                source
            }
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (scaled !== source) {
                scaled.recycle()
            }
            file.absolutePath
        }.getOrDefault("")
    }

    fun loadIconDrawable(context: Context, iconPath: String): Drawable? {
        if (iconPath.isBlank()) return null
        return runCatching {
            val file = File(iconPath)
            if (!file.exists()) return@runCatching null
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            BitmapDrawable(context.resources, bitmap)
        }.getOrNull()
    }

    fun deleteIcon(iconPath: String) {
        if (iconPath.isBlank()) return
        runCatching {
            val file = File(iconPath)
            if (file.exists()) file.delete()
        }
    }

    /**
     * Validates legacy INSTALL_SHORTCUT intents so Polariz never launches
     * arbitrary file://, content://, or privilege-granting intents.
     */
    fun sanitizeLegacyIntent(raw: Intent?): Intent? {
        if (raw == null) return null
        val sanitized = Intent(raw)
        sanitized.removeFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
                Intent.FLAG_GRANT_PREFIX_URI_PERMISSION,
        )
        sanitized.clipData = null
        val action = sanitized.action
        val data: Uri? = sanitized.data
        val scheme = data?.scheme?.lowercase()

        val isWebView = action == Intent.ACTION_VIEW && (scheme == "http" || scheme == "https")
        val isMainLauncher = (action == Intent.ACTION_MAIN && sanitized.component != null)
        if (!isWebView && !isMainLauncher) return null
        return sanitized
    }

    fun extractShareableUrl(shortcut: PinnedShortcut): String? {
        if (shortcut.legacyIntentUri.isBlank()) return null
        return runCatching {
            val parsed = Intent.parseUri(shortcut.legacyIntentUri, Intent.URI_INTENT_SCHEME)
            val data = parsed.data
            val scheme = data?.scheme?.lowercase()
            if (scheme == "http" || scheme == "https") data.toString() else null
        }.getOrNull()
    }

    fun findFirstFreeHomeSlot(
        existing: List<HomeShortcut>,
        existingFolders: List<HomeFolder> = emptyList(),
        pageCount: Int,
        cols: Int,
    ): Triple<Int, Int, Int> {
        val safeCols = cols.coerceIn(4, 5)
        val occupied = existing.map { Triple(it.page, it.col, it.row) }.toSet() +
            existingFolders.map { Triple(it.page, it.col, it.row) }.toSet()
        for (page in 0 until MAX_PAGES) {
            for (row in 0 until GRID_ROWS) {
                for (col in 0 until safeCols) {
                    if (Triple(page, col, row) !in occupied) {
                        return Triple(page, col, row)
                    }
                }
            }
        }
        return Triple((pageCount - 1).coerceAtLeast(0), 0, 0)
    }
}
