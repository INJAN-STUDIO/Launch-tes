package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InstalledApp

data class PolarizGlyphSpec(
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color,
)

/**
 * Matches real installed Android apps to custom glossy Polariz Glass icons
 * inspired by the reference dock aesthetic (Files, Browser, Terminal, Settings,
 * Discover/Store, Mail, Music, and cohesive system utilities).
 */
fun resolvePolarizGlyph(app: InstalledApp): PolarizGlyphSpec? {
    val key = "${app.label.lowercase()} ${app.packageName.lowercase()}"
    return when {
        key.containsAny("file", "explorer", "documentui", "downloads", "myfiles") ->
            PolarizGlyphSpec(Icons.Rounded.Folder, Color(0xFF56B8FF), Color(0xFF2174E0))

        key.containsAny("chrome", "browser", "firefox", "edge", "brave", "opera", "duckduckgo", "webview", "internet") ->
            PolarizGlyphSpec(Icons.Rounded.Public, Color(0xFF39C7A6), Color(0xFF14858A))

        key.containsAny("terminal", "termux", "console", "shell", "adb") ->
            PolarizGlyphSpec(Icons.Rounded.Terminal, Color(0xFF8C66FF), Color(0xFF4F34CC))

        key.containsAny("setting", "preferences", "polariz") ->
            PolarizGlyphSpec(Icons.Rounded.Settings, Color(0xFF8DB7DE), Color(0xFF5A84B5))

        key.containsAny("store", "vending", "play store", "market", "f-droid", "discover", "appstore", "shop") ->
            PolarizGlyphSpec(Icons.Rounded.ShoppingBag, Color(0xFF5886FA), Color(0xFF2E52D9))

        key.containsAny("gmail", "mail", "email", "outlook", "thunderbird", "proton") ->
            PolarizGlyphSpec(Icons.Rounded.MailOutline, Color(0xFF5CA4FF), Color(0xFF2F6FE0))

        key.containsAny("music", "spotify", "audio", "podcast", "sound", "player", "radio", "ytmusic") ->
            PolarizGlyphSpec(Icons.Rounded.MusicNote, Color(0xFFFF72AB), Color(0xFFD93072))

        key.containsAny("phone", "dialer", "telecom", "call") ->
            PolarizGlyphSpec(Icons.Rounded.Call, Color(0xFF4DD6A8), Color(0xFF189976))

        key.containsAny("message", "sms", "mms", "whatsapp", "telegram", "signal", "chat", "messenger") ->
            PolarizGlyphSpec(Icons.Rounded.ChatBubbleOutline, Color(0xFF4EB8FF), Color(0xFF2278D6))

        key.containsAny("camera", "cam") ->
            PolarizGlyphSpec(Icons.Rounded.CameraAlt, Color(0xFF7B98B8), Color(0xFF3E5878))

        key.containsAny("photo", "gallery", "image", "album") ->
            PolarizGlyphSpec(Icons.Rounded.PhotoLibrary, Color(0xFF6DD4E8), Color(0xFF2F8CC9))

        key.containsAny("calendar", "cal") ->
            PolarizGlyphSpec(Icons.Rounded.CalendarMonth, Color(0xFF66B2FF), Color(0xFF2A6CD9))

        key.containsAny("clock", "alarm", "timer", "deskclock") ->
            PolarizGlyphSpec(Icons.Rounded.Schedule, Color(0xFF7FA3CC), Color(0xFF456691))

        key.containsAny("map", "nav", "waze", "earth") ->
            PolarizGlyphSpec(Icons.Rounded.Map, Color(0xFF56CF9E), Color(0xFF1E8F78))

        key.containsAny("contact", "people") ->
            PolarizGlyphSpec(Icons.Rounded.Contacts, Color(0xFF88AEE0), Color(0xFF4A73AB))

        key.containsAny("calc", "calculator") ->
            PolarizGlyphSpec(Icons.Rounded.Calculate, Color(0xFF6FA8DC), Color(0xFF3A6A9E))

        key.containsAny("youtube", "video", "vlc", "movie", "netflix", "tv") ->
            PolarizGlyphSpec(Icons.Rounded.PlayArrow, Color(0xFFFF6D8A), Color(0xFFCF2E59))

        key.containsAny("note", "keep", "docs", "notion", "editor", "memo") ->
            PolarizGlyphSpec(Icons.Rounded.Description, Color(0xFF7CCDF2), Color(0xFF3B8AC4))

        else -> null
    }
}

private fun String.containsAny(vararg tokens: String): Boolean =
    tokens.any { this.contains(it) }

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
        Icon(
            imageVector = spec.icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize * 0.56f),
        )
    }
}
