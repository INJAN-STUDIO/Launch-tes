package com.example.ui.components

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import kotlin.math.hypot
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.PlacedWidget
import com.example.data.WidgetType
import com.example.ui.LauncherViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PolarizCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

const val APPWIDGET_HOST_ID = 1024

class PolarizAppWidgetHost(
    context: Context,
    hostId: Int,
) : AppWidgetHost(context, hostId) {
    override fun onCreateView(
        context: Context,
        appWidgetId: Int,
        appWidget: AppWidgetProviderInfo?,
    ): AppWidgetHostView = PolarizAppWidgetHostView(context)
}

class PolarizAppWidgetHostView(context: Context) : AppWidgetHostView(context) {
    var onLongPressListener: (() -> Unit)? = null

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val longPressTimeoutMs = ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var longPressFired = false

    private val longPressRunnable = Runnable {
        longPressFired = true
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        parent?.requestDisallowInterceptTouchEvent(true)
        onLongPressListener?.invoke()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                longPressFired = false
                removeCallbacks(longPressRunnable)
                postDelayed(longPressRunnable, longPressTimeoutMs)
            }
            MotionEvent.ACTION_MOVE -> {
                if (longPressFired) return true
                if (hypot(ev.x - downX, ev.y - downY) > touchSlop) {
                    removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (longPressFired) {
                    longPressFired = false
                    return true
                }
            }
        }
        return false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            removeCallbacks(longPressRunnable)
            if (longPressFired) {
                longPressFired = false
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }
}

data class SystemWidgetOption(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val icon: Drawable?,
    val spanCols: Int,
    val spanRows: Int,
) {
    val uniqueKey: String get() = info.provider.flattenToString()
}

suspend fun loadInstalledSystemWidgets(context: Context): List<SystemWidgetOption> =
    withContext(Dispatchers.IO) {
        val manager = AppWidgetManager.getInstance(context) ?: return@withContext emptyList()
        val pm = context.packageManager
        val densityDpi = context.resources.displayMetrics.densityDpi
        val providers = runCatching { manager.installedProviders }.getOrDefault(emptyList())
        providers
            .mapNotNull { info ->
                val provider = info.provider ?: return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).orEmpty() }.getOrDefault("").ifBlank {
                    provider.shortClassName.substringAfterLast('.')
                }
                val appLabel = runCatching {
                    val appInfo = pm.getApplicationInfo(provider.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                }.getOrDefault(provider.packageName)
                val icon = runCatching {
                    info.loadIcon(context, densityDpi) ?: pm.getApplicationIcon(provider.packageName)
                }.getOrNull()
                val cols = estimateSpan(info.minWidth)
                val rows = estimateSpan(info.minHeight).coerceIn(1, 3)
                SystemWidgetOption(
                    info = info,
                    label = label,
                    appLabel = appLabel,
                    icon = icon,
                    spanCols = cols,
                    spanRows = rows,
                )
            }
            .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
    }

private fun estimateSpan(minSizeDp: Int): Int {
    if (minSizeDp <= 0) return 2
    return ceil((minSizeDp + 30) / 70.0).toInt().coerceIn(1, 4)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SystemWidgetCard(
    widget: PlacedWidget,
    appWidgetHost: AppWidgetHost?,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier,
    widthDp: androidx.compose.ui.unit.Dp? = null,
    heightDp: androidx.compose.ui.unit.Dp? = null,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val latestOnOpenOptions by rememberUpdatedState(onOpenOptions)
    val providerInfo = remember(widget.appWidgetId) {
        runCatching {
            AppWidgetManager.getInstance(context)?.getAppWidgetInfo(widget.appWidgetId)
        }.getOrNull()
    }
    val shape = RoundedCornerShape(24.dp)
    val cardHeight = heightDp ?: when (widget.spanRows) {
        1 -> 92.dp
        3 -> 220.dp
        else -> 152.dp
    }

    if (appWidgetHost == null || providerInfo == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(shape)
                .background(Color(0xFF142D4E).copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnOpenOptions()
                    },
                )
                .padding(horizontal = 16.dp)
                .testTag("system_widget_unavailable_${widget.id}"),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = "Widget unavailable · Hold to remove",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.8f),
            )
        }
        return
    }

    var lastSentSize by remember(widget.appWidgetId) { mutableStateOf<Pair<Int, Int>?>(null) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight)
            .testTag("system_widget_${widget.appWidgetId}"),
    ) {
        AndroidView(
            factory = { ctx ->
                runCatching {
                    val hostView: AppWidgetHostView = appWidgetHost.createView(
                        ctx.applicationContext,
                        widget.appWidgetId,
                        providerInfo,
                    )
                    hostView.setAppWidget(widget.appWidgetId, providerInfo)
                    hostView.layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    if (hostView is PolarizAppWidgetHostView) {
                        hostView.onLongPressListener = { latestOnOpenOptions() }
                    }
                    hostView
                }.getOrElse {
                    android.widget.FrameLayout(ctx)
                }
            },
            update = { view ->
                if (view is PolarizAppWidgetHostView) {
                    view.onLongPressListener = { latestOnOpenOptions() }
                }
                if (view is AppWidgetHostView && widthDp != null && heightDp != null) {
                    val w = widthDp.value.toInt().coerceAtLeast(60)
                    val h = heightDp.value.toInt().coerceAtLeast(60)
                    val nextSize = w to h
                    if (lastSentSize != nextSize) {
                        lastSentSize = nextSize
                        runCatching {
                            @Suppress("DEPRECATION")
                            view.updateAppWidgetSize(null, w, h, w, h)
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPickerSheet(
    systemWidgets: List<SystemWidgetOption>,
    hasClockWidget: Boolean,
    onAddClockWidget: () -> Unit,
    onSelectSystemWidget: (SystemWidgetOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }

    val filtered = remember(systemWidgets, search) {
        val q = search.trim()
        if (q.isEmpty()) systemWidgets
        else systemWidgets.filter {
            it.label.contains(q, ignoreCase = true) ||
                it.appLabel.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.home_widgets_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(min = 48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (search.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_widgets_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = search,
                        onValueChange = { search = it },
                        singleLine = true,
                        cursorBrush = SolidColor(PolarizCyan),
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_picker_search"),
                    )
                }
                if (search.isNotEmpty()) {
                    IconButton(
                        onClick = { search = "" },
                        modifier = Modifier.testTag("widget_picker_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                if (search.isBlank() ||
                    "polariz".contains(search, ignoreCase = true) ||
                    "clock".contains(search, ignoreCase = true)
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.home_widgets_polariz_section).uppercase(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            letterSpacing = 1.1.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    item {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.home_widget_clock_title)) },
                            supportingContent = { Text(stringResource(R.string.home_widget_clock_desc)) },
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                            trailingContent = {
                                if (hasClockWidget) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_widget_already_added),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !hasClockWidget) {
                                    onAddClockWidget()
                                    onDismiss()
                                }
                                .testTag("widget_picker_polariz_clock"),
                        )
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.home_widgets_system_section).uppercase(),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.1.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.home_widgets_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.uniqueKey }) { option ->
                        val bitmap = remember(option.uniqueKey) {
                            option.icon?.toSafeImageBitmap(sizePx = 128)
                        }
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = option.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = option.appLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingContent = {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = option.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Widgets,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            },
                            trailingContent = {
                                Text(
                                    text = "${option.spanCols}×${option.spanRows}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    onSelectSystemWidget(option)
                                }
                                .testTag("widget_picker_sys_${option.info.provider.packageName}"),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetActionsSheet(
    widget: PlacedWidget,
    onDismiss: () -> Unit,
    onMoveAndResize: () -> Unit,
    onMoveToPage: (Int) -> Unit,
    onCustomizeClock: () -> Unit,
    onRemove: () -> Unit,
) {
    val title = if (widget.type == WidgetType.POLARIZ_CLOCK) {
        stringResource(R.string.home_widget_clock_title)
    } else {
        "System widget"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (widget.type == WidgetType.POLARIZ_CLOCK) {
                        Icons.Outlined.Schedule
                    } else {
                        Icons.Outlined.Widgets
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Page ${widget.page + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ListItem(
                headlineContent = { Text(stringResource(R.string.home_widget_move_resize)) },
                leadingContent = { Icon(Icons.Outlined.OpenWith, contentDescription = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onMoveAndResize()
                    }
                    .testTag("widget_action_move_resize"),
            )

            if (widget.type == WidgetType.POLARIZ_CLOCK) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_widget_customize_clock)) },
                    leadingContent = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onCustomizeClock()
                        }
                        .testTag("widget_action_customize"),
                )
            }

            if (widget.page > 0) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_widget_move_prev)) },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onMoveToPage(widget.page - 1)
                        }
                        .testTag("widget_action_move_prev"),
                )
            }

            if (widget.page < LauncherViewModel.MAX_HOME_PAGES - 1) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.home_widget_move_next)) },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .clickable {
                            onDismiss()
                            onMoveToPage(widget.page + 1)
                        }
                        .testTag("widget_action_move_next"),
                )
            }

            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.home_widget_remove),
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clickable {
                        onDismiss()
                        onRemove()
                    }
                    .testTag("widget_action_remove"),
            )
        }
    }
}
