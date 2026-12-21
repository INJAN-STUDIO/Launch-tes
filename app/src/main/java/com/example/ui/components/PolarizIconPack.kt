package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp

enum class PolarizBadgeStyle {
    STANDARD,
    YOUTUBE,
}

data class PolarizGlyphSpec(
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color,
    val style: PolarizBadgeStyle = PolarizBadgeStyle.STANDARD,
)

private data class PolarizRule(
    val glyphId: String,
    val spec: PolarizGlyphSpec,
    val exactLabels: Set<String>,
    val exactPackages: Set<String> = emptySet(),
    val packageSegments: Set<String> = emptySet(),
)

private val polarizRules: List<PolarizRule> = listOf(
    PolarizRule(
        glyphId = "files",
        spec = PolarizGlyphSpec(Icons.Rounded.Folder, Color(0xFF56B8FF), Color(0xFF2174E0)),
        exactLabels = setOf("files", "my files", "file manager", "downloads"),
        exactPackages = setOf("com.google.android.apps.nbu.files", "com.android.documentsui"),
        packageSegments = setOf("documentsui", "myfiles"),
    ),
    PolarizRule(
        glyphId = "browser",
        spec = PolarizGlyphSpec(Icons.Rounded.Public, Color(0xFF39C7A6), Color(0xFF14858A)),
        exactLabels = setOf("chrome", "browser", "internet", "samsung internet"),
        exactPackages = setOf("com.android.chrome", "com.android.browser"),
        packageSegments = setOf("chrome", "browser"),
    ),
    PolarizRule(
        glyphId = "terminal",
        spec = PolarizGlyphSpec(Icons.Rounded.Terminal, Color(0xFF8C66FF), Color(0xFF4F34CC)),
        exactLabels = setOf("terminal", "termux", "console"),
        exactPackages = setOf("com.termux"),
    ),
    PolarizRule(
        glyphId = "settings",
        spec = PolarizGlyphSpec(Icons.Rounded.Settings, Color(0xFF8DB7DE), Color(0xFF5A84B5)),
        exactLabels = setOf("settings"),
        exactPackages = setOf("com.android.settings"),
    ),
    PolarizRule(
        glyphId = "store",
        spec = PolarizGlyphSpec(Icons.Rounded.ShoppingBag, Color(0xFF5886FA), Color(0xFF2E52D9)),
        exactLabels = setOf("play store", "store", "galaxy store", "f-droid"),
        exactPackages = setOf("com.android.vending", "org.fdroid.fdroid"),
    ),
    PolarizRule(
        glyphId = "mail",
        spec = PolarizGlyphSpec(Icons.Rounded.MailOutline, Color(0xFF5CA4FF), Color(0xFF2F6FE0)),
        exactLabels = setOf("gmail", "mail", "email"),
        exactPackages = setOf("com.google.android.gm", "com.android.email"),
    ),
    PolarizRule(
        glyphId = "music",
        spec = PolarizGlyphSpec(Icons.Rounded.MusicNote, Color(0xFFFF72AB), Color(0xFFD93072)),
        exactLabels = setOf("music", "yt music", "youtube music"),
        exactPackages = setOf("com.google.android.apps.youtube.music", "com.android.music"),
    ),
    PolarizRule(
        glyphId = "phone",
        spec = PolarizGlyphSpec(Icons.Rounded.Call, Color(0xFF4DD6A8), Color(0xFF189976)),
        exactLabels = setOf("phone", "dialer"),
        exactPackages = setOf("com.google.android.dialer", "com.android.dialer"),
        packageSegments = setOf("dialer"),
    ),
    PolarizRule(
        glyphId = "messages",
        spec = PolarizGlyphSpec(Icons.Rounded.ChatBubbleOutline, Color(0xFF4EB8FF), Color(0xFF2278D6)),
        exactLabels = setOf("messages", "messaging", "sms"),
        exactPackages = setOf("com.google.android.apps.messaging", "com.android.messaging", "com.android.mms"),
        packageSegments = setOf("messaging", "mms"),
    ),
    PolarizRule(
        glyphId = "camera",
        spec = PolarizGlyphSpec(Icons.Rounded.CameraAlt, Color(0xFF7B98B8), Color(0xFF3E5878)),
        exactLabels = setOf("camera"),
        exactPackages = setOf("com.google.android.GoogleCamera", "com.android.camera", "com.android.camera2"),
        packageSegments = setOf("camera", "camera2"),
    ),
    PolarizRule(
        glyphId = "photos",
        spec = PolarizGlyphSpec(Icons.Rounded.PhotoLibrary, Color(0xFF6DD4E8), Color(0xFF2F8CC9)),
        exactLabels = setOf("photos", "gallery"),
        exactPackages = setOf("com.google.android.apps.photos", "com.android.gallery3d"),
    ),
    PolarizRule(
        glyphId = "calendar",
        spec = PolarizGlyphSpec(Icons.Rounded.CalendarMonth, Color(0xFF66B2FF), Color(0xFF2A6CD9)),
        exactLabels = setOf("calendar"),
        exactPackages = setOf("com.google.android.calendar", "com.android.calendar"),
        packageSegments = setOf("calendar"),
    ),
    PolarizRule(
        glyphId = "clock",
        spec = PolarizGlyphSpec(Icons.Rounded.Schedule, Color(0xFF7FA3CC), Color(0xFF456691)),
        exactLabels = setOf("clock", "alarm"),
        exactPackages = setOf("com.google.android.deskclock", "com.android.deskclock"),
        packageSegments = setOf("deskclock"),
    ),
    PolarizRule(
        glyphId = "maps",
        spec = PolarizGlyphSpec(Icons.Rounded.Map, Color(0xFF56CF9E), Color(0xFF1E8F78)),
        exactLabels = setOf("maps"),
        exactPackages = setOf("com.google.android.apps.maps"),
    ),
    PolarizRule(
        glyphId = "contacts",
        spec = PolarizGlyphSpec(Icons.Rounded.Contacts, Color(0xFF88AEE0), Color(0xFF4A73AB)),
        exactLabels = setOf("contacts"),
        exactPackages = setOf("com.google.android.contacts", "com.android.contacts"),
        packageSegments = setOf("contacts"),
    ),
    PolarizRule(
        glyphId = "calculator",
        spec = PolarizGlyphSpec(Icons.Rounded.Calculate, Color(0xFF6FA8DC), Color(0xFF3A6A9E)),
        exactLabels = setOf("calculator"),
        exactPackages = setOf("com.google.android.calculator", "com.android.calculator2"),
        packageSegments = setOf("calculator", "calculator2"),
    ),
    PolarizRule(
        glyphId = "video",
        spec = PolarizGlyphSpec(
            icon = Icons.Rounded.PlayArrow,
            topColor = Color(0xFFFF1A3C),
            bottomColor = Color(0xFFB8001F),
            style = PolarizBadgeStyle.YOUTUBE,
        ),
        exactLabels = setOf("youtube"),
        exactPackages = setOf("com.google.android.youtube"),
    ),
    PolarizRule(
        glyphId = "notes",
        spec = PolarizGlyphSpec(Icons.Rounded.Description, Color(0xFF7CCDF2), Color(0xFF3B8AC4)),
        exactLabels = setOf("notes", "keep notes", "keep"),
        exactPackages = setOf("com.google.android.keep"),
    ),
)

/**
 * Assigns each custom Polariz Glass glyph to AT MOST ONE installed app using
 * strict exact label/package matching. Any secondary app in the same category
 * (or any third-party app) keeps its own distinct real Android icon framed in
 * Polariz glass so two different apps never share the same icon.
 */
fun buildPolarizIconMap(apps: List<InstalledApp>): Map<String, PolarizGlyphSpec> {
    val assignments = mutableMapOf<String, PolarizGlyphSpec>()
    val usedGlyphIds = mutableSetOf<String>()
    val usedAppKeys = mutableSetOf<String>()

    // Pass 1: exact package match (highest confidence)
    for (rule in polarizRules) {
        if (rule.glyphId in usedGlyphIds) continue
        val match = apps.firstOrNull { app ->
            app.uniqueKey !in usedAppKeys && app.packageName in rule.exactPackages
        }
        if (match != null) {
            assignments[match.uniqueKey] = rule.spec
            usedGlyphIds.add(rule.glyphId)
            usedAppKeys.add(match.uniqueKey)
        }
    }

    // Pass 2: exact lowercase label match
    for (rule in polarizRules) {
        if (rule.glyphId in usedGlyphIds) continue
        val match = apps.firstOrNull { app ->
            app.uniqueKey !in usedAppKeys && app.label.trim().lowercase() in rule.exactLabels
        }
        if (match != null) {
            assignments[match.uniqueKey] = rule.spec
            usedGlyphIds.add(rule.glyphId)
            usedAppKeys.add(match.uniqueKey)
        }
    }

    // Pass 3: exact dot-separated package segment match
    for (rule in polarizRules) {
        if (rule.glyphId in usedGlyphIds || rule.packageSegments.isEmpty()) continue
        val match = apps.firstOrNull { app ->
            if (app.uniqueKey in usedAppKeys) return@firstOrNull false
            val segments = app.packageName.lowercase().split('.', '_', '-')
            segments.any { it in rule.packageSegments }
        }
        if (match != null) {
            assignments[match.uniqueKey] = rule.spec
            usedGlyphIds.add(rule.glyphId)
            usedAppKeys.add(match.uniqueKey)
        }
    }

    return assignments
}

@Composable
fun PolarizCustomIconBadge(
    spec: PolarizGlyphSpec,
    shape: Shape,
    iconSize: Dp,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(iconSize)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(spec.topColor, spec.bottomColor),
                ),
            )
            // Soft glossy top sheen matching the Polariz Glass dock icons
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.14f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.18f),
                    ),
                ),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (spec.style == PolarizBadgeStyle.YOUTUBE) {
            Canvas(
                modifier = Modifier
                    .size(iconSize * 0.68f)
                    .semantics { this.contentDescription = contentDescription },
            ) {
                val pillW = size.width
                val pillH = size.height * 0.70f
                val pillTop = (size.height - pillH) / 2f
                val corner = CornerRadius(pillH * 0.28f, pillH * 0.28f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = corner,
                )
                val cx = size.width * 0.52f
                val cy = size.height * 0.5f
                val triH = pillH * 0.44f
                val triW = triH * 0.90f
                val playPath = Path().apply {
                    moveTo(cx - triW * 0.45f, cy - triH / 2f)
                    lineTo(cx + triW * 0.55f, cy)
                    lineTo(cx - triW * 0.45f, cy + triH / 2f)
                    close()
                }
                drawPath(path = playPath, color = Color(0xFFD90024))
            }
        } else {
            Icon(
                imageVector = spec.icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(iconSize * 0.56f),
            )
        }
    }
}
