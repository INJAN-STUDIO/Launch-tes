package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.ClockStyle
import com.example.data.DockStyle
import com.example.data.IconFinishStyle
import com.example.data.InstalledApp
import com.example.data.LauncherConfig
import com.example.data.ThemeCatalog
import com.example.data.WallpaperAsset
import com.example.data.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun wallpaperUsesLightForeground(config: LauncherConfig): Boolean {
    if (!config.customWallpaperUri.isNullOrBlank()) return true
    return when (val asset = ThemeCatalog.wallpaperById(config.wallpaperId)) {
        is WallpaperAsset.DrawableAsset -> asset.isDarkBackdrop || config.wallpaperDim >= 0.35f
        is WallpaperAsset.GradientAsset -> asset.isDarkBackdrop || config.wallpaperDim >= 0.35f
    }
}

@Composable
fun WallpaperBackdrop(
    config: LauncherConfig,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        val customUri = config.customWallpaperUri
        if (!customUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(customUri),
                contentDescription = "Custom wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            when (val asset = ThemeCatalog.wallpaperById(config.wallpaperId)) {
                is WallpaperAsset.DrawableAsset -> {
                    Image(
                        painter = painterResource(id = asset.resId),
                        contentDescription = asset.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is WallpaperAsset.GradientAsset -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(asset.topColor, asset.midColor, asset.bottomColor),
                                ),
                            ),
                    )
                }
            }
        }

        if (config.wallpaperDim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = config.wallpaperDim.coerceIn(0f, 0.72f))),
            )
        }
    }
}

@Composable
fun rememberCurrentClock(): Triple<String, String, String> {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val hourText = remember(now) { SimpleDateFormat("HH", Locale.getDefault()).format(now) }
    val minuteText = remember(now) { SimpleDateFormat("mm", Locale.getDefault()).format(now) }
    val dateText = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now) }
    return Triple(hourText, minuteText, dateText)
}

@Composable
fun ThemedClockWidget(
    config: LauncherConfig,
    lightForeground: Boolean,
    modifier: Modifier = Modifier,
) {
    val (hour, minute, dateLabel) = rememberCurrentClock()
    val fg = if (lightForeground) Color(0xFFF6F3EE) else Color(0xFF15171A)
    val muted = fg.copy(alpha = 0.72f)
    val accent = parseHexColor(config.accentHex)

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        val widthFactor = (maxWidth.value / 320f).coerceIn(0.42f, 1.35f)
        val heightFactor = (maxHeight.value / 150f).coerceIn(0.42f, 1.65f)
        val scale = minOf(widthFactor, heightFactor)

        when (config.clockStyle) {
            ClockStyle.EDITORIAL -> {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = dateLabel.uppercase(Locale.getDefault()),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (11f * scale).coerceIn(8f, 18f).sp,
                        letterSpacing = (1.6f * scale).coerceIn(0.6f, 2.4f).sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height((2f * scale).dp))
                    Text(
                        text = "$hour:$minute",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = (64f * scale).coerceIn(26f, 108f).sp,
                        lineHeight = (64f * scale).coerceIn(26f, 108f).sp,
                        letterSpacing = (-2.5f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }

            ClockStyle.STACKED -> {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy((12f * scale).dp),
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = hour,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = (54f * scale).coerceIn(22f, 92f).sp,
                            lineHeight = (48f * scale).coerceIn(20f, 82f).sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            maxLines = 1,
                        )
                        Text(
                            text = minute,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = (54f * scale).coerceIn(22f, 92f).sp,
                            lineHeight = (48f * scale).coerceIn(20f, 82f).sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = dateLabel.uppercase(Locale.getDefault()),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = (12f * scale).coerceIn(8f, 18f).sp,
                        letterSpacing = (1.2f * scale).coerceIn(0.5f, 2f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = muted,
                        maxLines = 2,
                        modifier = Modifier.padding(bottom = (8f * scale).dp),
                    )
                }
            }

            ClockStyle.MONO -> {
                Column(
                    modifier = Modifier
                        .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                        .background(fg.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                        .padding(
                            horizontal = (16f * scale).coerceIn(8f, 28f).dp,
                            vertical = (12f * scale).coerceIn(6f, 22f).dp,
                        ),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = "// $dateLabel",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (11f * scale).coerceIn(8f, 18f).sp,
                        color = muted,
                        maxLines = 1,
                    )
                    Text(
                        text = "$hour:$minute",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (42f * scale).coerceIn(20f, 78f).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (2f * scale).sp,
                        color = fg,
                        maxLines = 1,
                    )
                }
            }

            ClockStyle.GLASS_PILL -> {
                val cardShape = RoundedCornerShape((24f * scale).coerceIn(14f, 34f).dp)
                val glassBrush = if (lightForeground) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF6B9DD6).copy(alpha = 0.44f),
                            Color(0xFF2E578A).copy(alpha = 0.56f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFFDCEAF8).copy(alpha = 0.62f),
                        ),
                    )
                }
                val rimBrush = if (lightForeground) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFEAF5FF).copy(alpha = 0.72f),
                            Color(0xFF8CC4F0).copy(alpha = 0.28f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f),
                            Color(0xFF7CA4CC).copy(alpha = 0.35f),
                        ),
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(cardShape)
                        .background(glassBrush)
                        .border(1.2.dp, rimBrush, cardShape)
                        .padding(
                            horizontal = (24f * scale).coerceIn(10f, 38f).dp,
                            vertical = (16f * scale).coerceIn(6f, 28f).dp,
                        ),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "$hour:$minute",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = (54f * scale).coerceIn(22f, 92f).sp,
                        lineHeight = (56f * scale).coerceIn(24f, 94f).sp,
                        letterSpacing = (-1.5f * scale).sp,
                        fontWeight = FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height((4f * scale).coerceIn(1f, 10f).dp))
                    Text(
                        text = dateLabel,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = (14f * scale).coerceIn(9f, 22f).sp,
                        fontWeight = FontWeight.Normal,
                        color = fg.copy(alpha = 0.88f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

internal fun Drawable.toSafeImageBitmap(sizePx: Int = 144): ImageBitmap? = runCatching {
    if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
        return@runCatching bitmap.asImageBitmap()
    }
    val w = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
    val h = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    bmp.asImageBitmap()
}.getOrNull()

@Composable
fun ThemedAppIcon(
    app: InstalledApp,
    config: LauncherConfig,
    iconSize: Dp,
    lightForeground: Boolean,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
    polarizSpec: PolarizGlyphSpec? = null,
) {
    val shape = config.iconShape.toShape()
    val accent = parseHexColor(config.accentHex)
    val effectivePolarizSpec = if (config.iconFinish == IconFinishStyle.POLARIZ) polarizSpec else null
    val iconBitmap = remember(app.uniqueKey) { app.icon?.toSafeImageBitmap() }
    val monochromeFilter = remember {
        val cm = ColorMatrix().apply { setToSaturation(0f) }
        ColorFilter.colorMatrix(cm)
    }
    val containerBg = when (config.iconFinish) {
        IconFinishStyle.POLARIZ -> Color(0xFF4C7DB5).copy(alpha = 0.36f)
        IconFinishStyle.ORIGINAL -> Color.Transparent
        IconFinishStyle.MONOCHROME -> if (lightForeground) Color(0xFF14171E).copy(alpha = 0.72f) else Color(0xFFFAF8F4).copy(alpha = 0.9f)
        IconFinishStyle.GLASS -> if (lightForeground) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
        IconFinishStyle.SOFT_TINT -> accent.copy(alpha = if (lightForeground) 0.24f else 0.18f)
    }
    val borderColor = when (config.iconFinish) {
        IconFinishStyle.POLARIZ -> Color.White.copy(alpha = 0.48f)
        IconFinishStyle.ORIGINAL -> Color.Transparent
        IconFinishStyle.MONOCHROME -> if (lightForeground) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.16f)
        IconFinishStyle.GLASS -> if (lightForeground) Color.White.copy(alpha = 0.34f) else Color.Black.copy(alpha = 0.14f)
        IconFinishStyle.SOFT_TINT -> accent.copy(alpha = 0.42f)
    }
    val innerPadding = when (config.iconFinish) {
        IconFinishStyle.POLARIZ -> 3.dp
        IconFinishStyle.ORIGINAL -> 0.dp
        IconFinishStyle.MONOCHROME -> 8.dp
        IconFinishStyle.GLASS -> 7.dp
        IconFinishStyle.SOFT_TINT -> 7.dp
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (effectivePolarizSpec != null) {
            PolarizCustomIconBadge(
                spec = effectivePolarizSpec,
                shape = shape,
                iconSize = iconSize,
                contentDescription = app.label,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(shape)
                    .background(containerBg)
                    .then(
                        if (borderColor != Color.Transparent) {
                            Modifier.border(1.dp, borderColor, shape)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.label,
                            contentScale = ContentScale.Crop,
                            colorFilter = if (config.iconFinish == IconFinishStyle.MONOCHROME) monochromeFilter else null,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(shape),
                        )
                    } else {
                        val fallbackFg = if (accent.luminance() > 0.45f) Color(0xFF121418) else Color(0xFFF6F3EE)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(shape)
                                .background(accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = app.label.take(1).uppercase(Locale.getDefault()),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = fallbackFg,
                            )
                        }
                    }
                }

                PolarizIconGlossOverlay(
                    shape = shape,
                    intensity = if (config.iconFinish == IconFinishStyle.ORIGINAL) 0.78f else 1f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (lightForeground) Color(0xFFF5F2EC) else Color(0xFF16181D),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun MiniPhonePreview(
    config: LauncherConfig,
    isActive: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lightFg = wallpaperUsesLightForeground(config)
    val fg = if (lightFg) Color(0xFFF6F3EE) else Color(0xFF15171A)
    val accent = parseHexColor(config.accentHex)
    val secondary = parseHexColor(config.secondaryHex)
    val iconShape = config.iconShape.toShape()
    val phoneShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(phoneShape)
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) accent else fg.copy(alpha = 0.22f),
                shape = phoneShape,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = phoneShape,
        color = Color.Transparent,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WallpaperBackdrop(config = config, modifier = Modifier.fillMaxSize())

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Status pill
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(fg.copy(alpha = 0.45f)),
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Mini clock
                when (config.clockStyle) {
                    ClockStyle.EDITORIAL -> {
                        Text(
                            text = "09:41",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                        )
                    }
                    ClockStyle.STACKED -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "09",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                            )
                            Text(
                                text = "41",
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 18.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                        }
                    }
                    ClockStyle.MONO -> {
                        Text(
                            text = "09:41",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier
                                .border(0.75.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    ClockStyle.GLASS_PILL -> {
                        Text(
                            text = "09:41",
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(fg.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Sample mini app grid
                val swatchColors = listOf(accent, secondary, fg.copy(alpha = 0.78f), Color(0xFFE07A5F), Color(0xFF81B29A), Color(0xFF7AA2FF), fg.copy(alpha = 0.55f), accent.copy(alpha = 0.8f))
                val cols = config.gridColumns
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(2) { rowIdx ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            repeat(cols) { colIdx ->
                                val tileColor = swatchColors[(rowIdx * cols + colIdx) % swatchColors.size]
                                val bg = when (config.iconFinish) {
                                    IconFinishStyle.POLARIZ -> tileColor.copy(alpha = 0.92f)
                                    IconFinishStyle.MONOCHROME -> fg.copy(alpha = if (lightFg) 0.78f else 0.85f)
                                    IconFinishStyle.GLASS -> fg.copy(alpha = 0.24f)
                                    IconFinishStyle.SOFT_TINT -> accent.copy(alpha = 0.34f)
                                    IconFinishStyle.ORIGINAL -> tileColor
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(iconShape)
                                        .background(bg)
                                        .border(
                                            width = if (config.iconFinish == IconFinishStyle.GLASS || config.iconFinish == IconFinishStyle.POLARIZ) 0.75.dp else 0.dp,
                                            color = if (config.iconFinish == IconFinishStyle.GLASS || config.iconFinish == IconFinishStyle.POLARIZ) fg.copy(alpha = 0.55f) else Color.Transparent,
                                            shape = iconShape,
                                        ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Mini dock
                val dockBg = when (config.dockStyle) {
                    DockStyle.FLOATING_PILL -> fg.copy(alpha = 0.16f)
                    DockStyle.FROSTED_BAR -> fg.copy(alpha = 0.22f)
                    DockStyle.MINIMAL -> Color.Transparent
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(if (config.dockStyle == DockStyle.FLOATING_PILL) CircleShape else RoundedCornerShape(8.dp))
                        .background(dockBg)
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(iconShape)
                                .background(
                                    if (config.iconFinish == IconFinishStyle.MONOCHROME) fg.copy(alpha = 0.85f)
                                    else swatchColors[i].copy(alpha = 0.92f),
                                ),
                        )
                    }
                }
            }
        }
    }
}
