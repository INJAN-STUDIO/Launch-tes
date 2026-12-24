package com.example

import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.data.LauncherPreferencesRepository
import com.example.data.PinnedShortcut
import com.example.data.PinnedShortcutStorage
import com.example.ui.components.toSafeImageBitmap
import com.example.ui.theme.AtelierTheme
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import com.example.ui.theme.PolarizInk
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Handles Android's standard LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT flow so
 * browsers like Firefox, Chrome, Brave, Edge, and Samsung Internet can pin
 * PWAs and website shortcuts directly onto the Polariz Atelier Home screen.
 */
class PinShortcutActivity : ComponentActivity() {

    private var pinRequest: LauncherApps.PinItemRequest? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val launcherApps = getSystemService(LauncherApps::class.java)
        val request = runCatching { launcherApps?.getPinItemRequest(intent) }.getOrNull()
        val info: ShortcutInfo? = if (
            request != null &&
            request.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT
        ) {
            request.shortcutInfo
        } else {
            null
        }

        val isValid = runCatching { request?.isValid == true }.getOrDefault(false)
        if (request == null || info == null || !isValid) {
            finish()
            return
        }
        pinRequest = request

        val label = runCatching {
            info.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                ?: info.longLabel?.toString()?.takeIf { it.isNotBlank() }
        }.getOrNull() ?: getString(R.string.pin_shortcut_default_label)
        val sourcePkg = runCatching { info.`package`.orEmpty() }.getOrDefault("")
        val sourceLabel = runCatching {
            val appInfo = packageManager.getApplicationInfo(sourcePkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(sourcePkg)
        val shortcutDrawable: Drawable? = runCatching {
            launcherApps?.getShortcutIconDrawable(info, resources.displayMetrics.densityDpi)
        }.getOrNull() ?: runCatching {
            packageManager.getApplicationIcon(sourcePkg)
        }.getOrNull()

        setContent {
            AtelierTheme(darkTheme = true, accentColor = PolarizCyan) {
                var isSaving by remember { mutableStateOf(false) }
                val iconBitmap = remember(info.id) { shortcutDrawable?.toSafeImageBitmap(192) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!isSaving) finish()
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF21406A).copy(alpha = 0.94f),
                                        Color(0xFF0E203A).copy(alpha = 0.96f),
                                    ),
                                ),
                            )
                            .border(
                                width = 1.2.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.16f),
                                    ),
                                ),
                                shape = RoundedCornerShape(28.dp),
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { /* consume tap inside card */ }
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.pin_shortcut_title),
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.pin_shortcut_from, sourceLabel),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (iconBitmap != null) {
                                Image(
                                    bitmap = iconBitmap,
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp)),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = label,
                                    tint = PolarizCyan,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = label,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable(enabled = !isSaving) { finish() }
                                    .testTag("pin_shortcut_cancel"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.action_cancel),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(PolarizCyan)
                                    .clickable(enabled = !isSaving) {
                                        isSaving = true
                                        acceptPinRequest(
                                            request = request,
                                            info = info,
                                            label = label,
                                            sourcePkg = sourcePkg,
                                            drawable = shortcutDrawable,
                                        )
                                    }
                                    .testTag("pin_shortcut_confirm"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.pin_shortcut_add),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PolarizInk,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun acceptPinRequest(
        request: LauncherApps.PinItemRequest,
        info: ShortcutInfo,
        label: String,
        sourcePkg: String,
        drawable: Drawable?,
    ) {
        val accepted = runCatching { request.accept() }.getOrDefault(false)
        if (!accepted) {
            finish()
            return
        }
        val appContext = applicationContext
        val shortcutId = info.id
        val stableId = PinnedShortcutStorage.stableId("modern:$sourcePkg:$shortcutId")
        val legacyFallbackUri = info.intent?.let { raw ->
            PinnedShortcutStorage.sanitizeLegacyIntent(raw)?.toUri(android.content.Intent.URI_INTENT_SCHEME)
        }.orEmpty()

        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                val iconPath = PinnedShortcutStorage.saveIconDrawable(appContext, stableId, drawable)
                val pinned = PinnedShortcut(
                    id = stableId,
                    sourcePackage = sourcePkg,
                    shortcutId = shortcutId,
                    legacyIntentUri = legacyFallbackUri,
                    label = label,
                    iconPath = iconPath,
                    isLegacy = false,
                )
                LauncherPreferencesRepository(appContext).addAndPlacePinnedShortcut(pinned)
            }
            finish()
        }
    }
}
