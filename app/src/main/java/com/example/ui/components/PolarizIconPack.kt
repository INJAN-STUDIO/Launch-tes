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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class PolarizBadgeStyle {
    STANDARD,
    YOUTUBE,
    DOWNLOADS,
    CLOCK,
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
        exactLabels = setOf("files", "my files", "file manager"),
        exactPackages = setOf("com.google.android.apps.nbu.files", "com.android.documentsui"),
        packageSegments = setOf("documentsui", "myfiles"),
    ),
    PolarizRule(
        glyphId = "downloads",
        spec = PolarizGlyphSpec(
            icon = Icons.Rounded.Folder,
            topColor = Color(0xFF3FD8FF),
            bottomColor = Color(0xFF1565D8),
            style = PolarizBadgeStyle.DOWNLOADS,
        ),
        exactLabels = setOf("downloads", "download"),
        exactPackages = setOf("com.android.providers.downloads.ui"),
        packageSegments = setOf("downloads"),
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
        spec = PolarizGlyphSpec(
            icon = Icons.Rounded.Schedule,
            topColor = Color(0xFF1C355C),
            bottomColor = Color(0xFF0A162B),
            style = PolarizBadgeStyle.CLOCK,
        ),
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
        when (spec.style) {
            PolarizBadgeStyle.YOUTUBE -> {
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
            }
            PolarizBadgeStyle.DOWNLOADS -> {
                Canvas(
                    modifier = Modifier
                        .size(iconSize * 0.64f)
                        .semantics { this.contentDescription = contentDescription },
                ) {
                    val w = size.width
                    val h = size.height
                    val strokeW = w * 0.125f

                    // Glowing tray base
                    val trayPath = Path().apply {
                        moveTo(w * 0.14f, h * 0.62f)
                        lineTo(w * 0.14f, h * 0.80f)
                        quadraticTo(w * 0.14f, h * 0.88f, w * 0.24f, h * 0.88f)
                        lineTo(w * 0.76f, h * 0.88f)
                        quadraticTo(w * 0.86f, h * 0.88f, w * 0.86f, h * 0.80f)
                        lineTo(w * 0.86f, h * 0.62f)
                    }
                    drawPath(
                        path = trayPath,
                        color = Color.White.copy(alpha = 0.94f),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )

                    // Bold downward arrow shaft + chevron
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.5f, h * 0.14f),
                        end = Offset(w * 0.5f, h * 0.62f),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                    val arrowHead = Path().apply {
                        moveTo(w * 0.27f, h * 0.42f)
                        lineTo(w * 0.5f, h * 0.65f)
                        lineTo(w * 0.73f, h * 0.42f)
                    }
                    drawPath(
                        path = arrowHead,
                        color = Color.White,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }
            PolarizBadgeStyle.CLOCK -> {
                Canvas(
                    modifier = Modifier
                        .size(iconSize * 0.76f)
                        .semantics { this.contentDescription = contentDescription },
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val radius = size.minDimension * 0.46f

                    // Crisp white translucent analog dial face
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFF6FAFF), Color(0xFFD8E8FA)),
                        ),
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                    // Subtle inner cyan halo ring
                    drawCircle(
                        color = Color(0xFF82E4FA).copy(alpha = 0.7f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = size.minDimension * 0.045f),
                    )

                    // 12 clean tick marks (bolder at 12, 3, 6, 9)
                    for (i in 0 until 12) {
                        val angleRad = (i * 30.0 - 90.0) * (PI / 180.0)
                        val isCardinal = i % 3 == 0
                        val outerR = radius * 0.86f
                        val innerR = radius * if (isCardinal) 0.68f else 0.77f
                        drawLine(
                            color = if (isCardinal) Color(0xFF10243F) else Color(0xFF5A789B),
                            start = Offset(
                                x = cx + (cos(angleRad) * innerR).toFloat(),
                                y = cy + (sin(angleRad) * innerR).toFloat(),
                            ),
                            end = Offset(
                                x = cx + (cos(angleRad) * outerR).toFloat(),
                                y = cy + (sin(angleRad) * outerR).toFloat(),
                            ),
                            strokeWidth = size.minDimension * if (isCardinal) 0.055f else 0.028f,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Hour hand (10:10 style)
                    val hourAngle = (305.0 - 90.0) * (PI / 180.0)
                    drawLine(
                        color = Color(0xFF0E2038),
                        start = Offset(cx, cy),
                        end = Offset(
                            x = cx + (cos(hourAngle) * radius * 0.48f).toFloat(),
                            y = cy + (sin(hourAngle) * radius * 0.48f).toFloat(),
                        ),
                        strokeWidth = size.minDimension * 0.072f,
                        cap = StrokeCap.Round,
                    )
                    // Minute hand
                    val minuteAngle = (58.0 - 90.0) * (PI / 180.0)
                    drawLine(
                        color = Color(0xFF0E2038),
                        start = Offset(cx, cy),
                        end = Offset(
                            x = cx + (cos(minuteAngle) * radius * 0.68f).toFloat(),
                            y = cy + (sin(minuteAngle) * radius * 0.68f).toFloat(),
                        ),
                        strokeWidth = size.minDimension * 0.052f,
                        cap = StrokeCap.Round,
                    )
                    // Coral-cyan accent second hand
                    val secondAngle = (182.0 - 90.0) * (PI / 180.0)
                    drawLine(
                        color = Color(0xFFFF5252),
                        start = Offset(
                            x = cx - (cos(secondAngle) * radius * 0.16f).toFloat(),
                            y = cy - (sin(secondAngle) * radius * 0.16f).toFloat(),
                        ),
                        end = Offset(
                            x = cx + (cos(secondAngle) * radius * 0.72f).toFloat(),
                            y = cy + (sin(secondAngle) * radius * 0.72f).toFloat(),
                        ),
                        strokeWidth = size.minDimension * 0.028f,
                        cap = StrokeCap.Round,
                    )
                    // Center pin
                    drawCircle(
                        color = Color(0xFF0E2038),
                        radius = size.minDimension * 0.055f,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = Color(0xFFFF5252),
                        radius = size.minDimension * 0.028f,
                        center = Offset(cx, cy),
                    )
                }
            }
            PolarizBadgeStyle.STANDARD -> {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = contentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize * 0.56f),
                )
            }
        }
    }
}
