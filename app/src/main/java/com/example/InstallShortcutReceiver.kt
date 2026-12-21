package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import com.example.data.LauncherPreferencesRepository
import com.example.data.PinnedShortcut
import com.example.data.PinnedShortcutStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Legacy fallback receiver for com.android.launcher.action.INSTALL_SHORTCUT
 * sent by older browser versions and web-shortcut forks.
 */
class InstallShortcutReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_INSTALL_SHORTCUT) return

        val rawTarget = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_INTENT)
        }
        val safeTarget = PinnedShortcutStorage.sanitizeLegacyIntent(rawTarget) ?: return
        val label = intent.getStringExtra(Intent.EXTRA_SHORTCUT_NAME)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return

        val iconBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON, Bitmap::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON)
        }
        val iconRes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, Intent.ShortcutIconResource::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE)
        }

        val targetUri = safeTarget.toUri(Intent.URI_INTENT_SCHEME)
        val sourcePkg = safeTarget.`package`
            ?: safeTarget.component?.packageName
            ?: iconRes?.packageName
            ?: "web.shortcut"
        val stableId = PinnedShortcutStorage.stableId("legacy:$sourcePkg:$targetUri:$label")
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val iconPath = when {
                    iconBitmap != null -> PinnedShortcutStorage.saveIconBitmap(appContext, stableId, iconBitmap)
                    iconRes != null -> runCatching {
                        val res = appContext.packageManager.getResourcesForApplication(iconRes.packageName)
                        val resId = res.getIdentifier(iconRes.resourceName, null, null)
                        if (resId != 0) {
                            val d = res.getDrawable(resId, null)
                            PinnedShortcutStorage.saveIconDrawable(appContext, stableId, d)
                        } else {
                            ""
                        }
                    }.getOrDefault("")
                    else -> ""
                }
                val pinned = PinnedShortcut(
                    id = stableId,
                    sourcePackage = sourcePkg,
                    shortcutId = "",
                    legacyIntentUri = targetUri,
                    label = label,
                    iconPath = iconPath,
                    isLegacy = true,
                )
                LauncherPreferencesRepository(appContext).addAndPlacePinnedShortcut(pinned)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_SHORTCUT = "com.android.launcher.action.INSTALL_SHORTCUT"
    }
}
