package com.novaisland.pro

import android.accessibilityservice.AccessibilityService
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.novaisland.pro.data.CapsuleStyle
import com.novaisland.pro.data.CapsuleSlotMetrics
import com.novaisland.pro.data.CapsuleSlots
import com.novaisland.pro.data.SlotContent
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.IslandPriority
import com.novaisland.pro.data.IslandQueue
import com.novaisland.pro.data.EventDurations
import com.novaisland.pro.data.CapsulePaint
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.data.IslandWidget
import com.novaisland.pro.data.IslandWidgets
import com.novaisland.pro.data.PixelGeometry
import com.novaisland.pro.data.LockScreenBridge
import com.novaisland.pro.data.MediaSessionBridge
import com.novaisland.pro.data.NotificationLog
import com.novaisland.pro.data.NotificationProgressPoint
import com.novaisland.pro.data.NotificationProgressSegment
import com.novaisland.pro.data.MediaSnapshot
import com.novaisland.pro.ui.Metrics
import com.novaisland.pro.ui.NovaTheme
import com.novaisland.pro.ui.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max

class MyLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store
    fun onCreate() { savedStateRegistryController.performRestore(null); lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE) }
    fun onStart() { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START) }
    fun onResume() { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME) }
    fun onDestroy() { lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY) }
}

enum class IslandMode { IDLE, GLOW, EVENT_COMPACT, EVENT_EXPANDED }

data class IslandEvent(
    val type: String = "MSG",
    val title: String = "",
    val text: String = "",
    val icon: String = "💬",
    val colorStr: String = "#FFFFFF",
    val pendingIntent: PendingIntent? = null,
    val appLabel: String = "Notification",
    val appIcon: Bitmap? = null,
    val progress: Int? = null,
    val progressMax: Int? = null,
    val progressSegments: List<NotificationProgressSegment> = emptyList(),
    val progressPoints: List<NotificationProgressPoint> = emptyList(),
    val progressIndeterminate: Boolean = false,
    val timerEnd: Long? = null,
    val callStart: Long? = null,
    val actions: List<IslandAction> = emptyList(),
    val isCall: Boolean = false,
    val notificationKey: String? = null,
    val packageName: String? = null,
    val replyAction: PendingIntent? = null,
    val replyInputs: Array<RemoteInput>? = null,
    val replyResultKey: String? = null
) {
    val priority: Int
        get() = IslandPriority.rank(type, isTimer = timerEnd != null, hasProgress = progress != null || progressIndeterminate)

    val color: Color
        get() = try {
            Color(android.graphics.Color.parseColor(colorStr))
        } catch (e: Exception) {
            Color.White
        }
}

data class IslandAction(val title: String, val intent: PendingIntent)

private val ClockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

private fun formatRemaining(millis: Long): String {
    val total = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}

/** Compact capsule dimensions per preset; AUTO hugs the camera cutout of the device. */
private fun capsuleWidth(style: String, cutoutDp: Int, customDp: Int): Dp = when (style) {
    // AUTO hugs the punch hole: a thin pill that covers the camera and nothing more.
    CapsuleStyle.AUTO -> max(cutoutDp + 14, 30).dp
    CapsuleStyle.COMPACT -> 84.dp
    CapsuleStyle.IPHONE -> 126.dp
    CapsuleStyle.LARGE -> 158.dp
    CapsuleStyle.CUSTOM -> customDp.coerceIn(24, 320).dp
    else -> max(cutoutDp + 14, 30).dp
}

private fun capsuleHeight(style: String, cutoutDp: Int, customDp: Int): Dp = when (style) {
    CapsuleStyle.AUTO -> max(cutoutDp + 8, 20).dp
    CapsuleStyle.COMPACT -> 26.dp
    CapsuleStyle.IPHONE -> 37.dp
    CapsuleStyle.LARGE -> 40.dp
    CapsuleStyle.CUSTOM -> customDp.coerceIn(18, 120).dp
    else -> max(cutoutDp + 8, 20).dp
}

/** Bars that mimic the iOS waveform shown while audio plays. */
@Composable
fun AudioVisualizer(color: Color, barHeight: Dp = 14.dp, barWidth: Dp = 2.5.dp) {
    val transition = rememberInfiniteTransition(label = "audio")
    val a1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(320, easing = LinearEasing), RepeatMode.Reverse), label = "a1")
    val a2 by transition.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(260, easing = LinearEasing), RepeatMode.Reverse), label = "a2")
    val a3 by transition.animateFloat(0.4f, 0.95f, infiniteRepeatable(tween(410, easing = LinearEasing), RepeatMode.Reverse), label = "a3")
    val a4 by transition.animateFloat(0.7f, 0.3f, infiniteRepeatable(tween(350, easing = LinearEasing), RepeatMode.Reverse), label = "a4")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(barHeight)
    ) {
        listOf(a1, a2, a3, a4).forEach { value ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .fillMaxHeight(value)
                    .background(color, CircleShape)
            )
        }
    }
}

/** A privacy dot: the sensor that is currently in use, with no value. */
@Composable
private fun WidgetBadge(icon: String) {
    Text(icon, fontSize = 9.sp)
}

/** One idle widget: a small emoji and its value, only drawn when there is something to say. */
@Composable
private fun WidgetBadge(widget: IslandWidget, value: String) {
    if (value.isBlank()) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(widget.icon, fontSize = 9.sp)
        Spacer(Modifier.width(2.dp))
        Text(
            value,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun IslandAppIcon(event: IslandEvent, size: Dp, radius: Dp) {
    val icon = event.appIcon
    if (icon != null) {
        Image(
            bitmap = icon.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.size(size).clip(RoundedCornerShape(radius))
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(radius))
                .background(event.color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(event.icon, fontSize = (size.value * 0.55f).sp)
        }
    }
}

/** Progress track for classic downloads and Android 16+ segmented ProgressStyle activities. */
@Composable
private fun IslandProgress(
    progress: Int,
    accent: Color,
    progressMax: Int,
    segments: List<NotificationProgressSegment>,
    points: List<NotificationProgressPoint>,
    indeterminate: Boolean
) {
    val safeMax = progressMax.coerceAtLeast(1)
    val progressFraction = progress.coerceIn(0, 100) / 100f
    val transition = rememberInfiniteTransition(label = "islandProgress")
    val indeterminatePosition by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "indeterminateProgress"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        if (segments.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                segments.forEach { segment ->
                    val segmentColor = if (segment.color == 0) {
                        accent.copy(alpha = 0.58f)
                    } else {
                        Color(segment.color)
                    }
                    Box(
                        modifier = Modifier
                            .weight(segment.length.coerceAtLeast(1).toFloat())
                            .fillMaxHeight()
                            .background(segmentColor)
                    )
                }
            }
        }

        if (indeterminate) {
            val indicatorWidth = maxWidth * 0.28f
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (maxWidth - indicatorWidth) * indeterminatePosition)
                    .width(indicatorWidth)
                    .fillMaxHeight()
                    .background(accent, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(progressFraction)
                    .background(Color.White.copy(alpha = 0.22f))
            )
            points.filter { it.position in 1 until safeMax }.take(4).forEach { point ->
                val pointColor = if (point.color == 0) accent else Color(point.color)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = maxWidth * (point.position.toFloat() / safeMax) - 2.dp)
                        .size(4.dp)
                        .background(pointColor, CircleShape)
                        .border(0.5.dp, Color.Black.copy(alpha = 0.45f), CircleShape)
                )
            }
        }
    }
}

/**
 * The island itself.
 *
 * States mirror iOS: an idle capsule that hugs the camera cutout, a discreet glow when a
 * notification lands, the split compact pill and the expanded card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovaIslandContent(
    mode: IslandMode,
    event: IslandEvent,
    settings: IslandSettings,
    accent: Color,
    cutoutDp: Int = 0,
    secondary: IslandEvent? = null,
    onDismiss: () -> Unit,
    onExpand: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onNextActivity: () -> Unit = {},
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    onCollapse: () -> Unit = {},
    onReply: () -> Unit = {},
    activityCount: Int = 1,
    suggestions: List<Pair<String, String>> = emptyList(),
    onOpenPackage: (String) -> Unit = {},
    onIdleShortcut: () -> Unit = {},
    widgetValues: Map<IslandWidget, String> = emptyMap(),
    privacy: PrivacyState = PrivacyState()
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    // Keep a 24dp visual safety margin on each side, matching the user's expansion guides.
    val maxWidth = PixelGeometry.maxContentWidthDp(configuration.screenWidthDp).dp

    val tinyWidth = capsuleWidth(settings.capsuleStyle, cutoutDp, settings.widthDp).coerceAtMost(maxWidth)
    val tinyHeight = capsuleHeight(settings.capsuleStyle, cutoutDp, settings.heightDp)
    val barWidthDp = CapsuleSlotMetrics.barWidthDp(
        style = settings.capsuleStyle,
        customWidthDp = settings.widthDp,
        screenWidthDp = configuration.screenWidthDp,
        cutoutWidthDp = cutoutDp
    )
    val barWidth = barWidthDp.dp
    val slots = CapsuleSlotMetrics.slots(barWidthDp, cutoutDp)
    val barHeight = maxOf(tinyHeight, 30.dp)
    val compactWidth = tinyWidth
    val compactHeight = tinyHeight
    val idleWidgets = if (mode == IslandMode.IDLE || mode == IslandMode.GLOW) {
        IslandWidgets.enabled(settings)
    } else {
        emptyList()
    }
    val idleWidgetsWidth = ((idleWidgets.size + if (privacy.active) 1 else 0) * 34).dp
    val idleContentWidth = (compactWidth + idleWidgetsWidth).coerceAtMost(maxWidth)
    val expandedWidth = minOf(Metrics.cardWidth, maxWidth)

    val expanded = mode == IslandMode.EVENT_EXPANDED && !isLandscape
    // idle/glow = thin capsule on the camera hole, compact = wide notification bar, expanded = card
    // Respect the system "remove animations" accessibility setting.
    val localContext = LocalContext.current
    val animationsEnabled = remember(localContext) {
        android.provider.Settings.Global.getFloat(
            localContext.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }

    // 0 = bar, 1 = card. Driven by the drag so the island follows the finger, then springs.
    val expand = remember { Animatable(if (expanded) 1f else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(expanded) {
        val target = if (expanded) 1f else 0f
        if (animationsEnabled) {
            expand.animateTo(target, spring(dampingRatio = 0.82f, stiffness = 420f))
        } else {
            expand.snapTo(target)
        }
    }

    val baseWidth by animateDpAsState(
        when {
            mode == IslandMode.EVENT_COMPACT -> barWidth
            idleWidgets.isNotEmpty() || privacy.active -> idleContentWidth
            else -> compactWidth
        },
        spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "baseWidth"
    )
    val baseHeight by animateDpAsState(
        if (mode == IslandMode.EVENT_COMPACT) barHeight else compactHeight,
        spring(dampingRatio = 0.8f, stiffness = 400f),
        label = "baseHeight"
    )
    val barRadius = minOf(baseHeight / 2, settings.cornerDp.dp)
    val animatedWidth = baseWidth + (expandedWidth - baseWidth) * expand.value
    val animatedHeight = baseHeight + (Metrics.cardHeight - baseHeight) * expand.value
    val cornerRadius = barRadius + (Metrics.cardRadius - barRadius) * expand.value
    val visible by animateFloatAsState(1f, tween(200), label = "alpha")

    val view = LocalView.current
    LaunchedEffect(mode) {
        when (mode) {
            IslandMode.EVENT_EXPANDED -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            IslandMode.EVENT_COMPACT, IslandMode.GLOW -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            else -> Unit
        }
    }

    val glow = remember { Animatable(0f) }
    LaunchedEffect(mode, event.title, animationsEnabled) {
        if (mode == IslandMode.GLOW && settings.glowEnabled && animationsEnabled) {
            repeat(3) {
                glow.animateTo(1f, tween(380))
                glow.animateTo(0.15f, tween(380))
            }
            glow.animateTo(0f, tween(400))
        } else {
            glow.snapTo(0f)
        }
    }

    val title = if (settings.privacyMode) event.appLabel else event.title.ifBlank { event.appLabel }
    val body = if (settings.privacyMode) tr("Contenu masqué") else event.text

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(event.timerEnd, event.callStart) {
        while (event.timerEnd != null || event.callStart != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = event.timerEnd?.let { (it - now).coerceAtLeast(0) }

    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(animatedWidth, animatedHeight)
                .alpha(visible)
                .then(
                    if (settings.shadow) {
                        Modifier.shadow(
                            CapsulePaint.shadowElevationDp(true).dp,
                            RoundedCornerShape(cornerRadius)
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (settings.gradient) {
                            listOf(
                                Color.Black.copy(alpha = settings.opacity.coerceIn(0.35f, 1f)),
                                event.color.copy(
                                    alpha = CapsulePaint.gradientEndAlpha(
                                        settings.opacity.coerceIn(0.35f, 1f)
                                    )
                                )
                            )
                        } else {
                            val base = Color.Black.copy(alpha = settings.opacity.coerceIn(0.35f, 1f))
                            listOf(base, base)
                        }
                    )
                )
                .border(
                    width = CapsulePaint.outlineWidthDp(settings.outline).dp,
                    color = when {
                        glow.value > 0.02f -> event.color.copy(alpha = glow.value * settings.glowIntensity)
                        settings.outline -> event.color.copy(alpha = 0.7f)
                        else -> Color.White.copy(alpha = 0.06f)
                    },
                    shape = RoundedCornerShape(cornerRadius)
                )
                .pointerInput(mode, settings) {
                    var dragY = 0f
                    var dragX = 0f
                    var startExpand = 0f
                    detectDragGestures(
                        onDragStart = { dragY = 0f; dragX = 0f; startExpand = expand.value },
                        onDragEnd = {
                            when {
                                // Swipe up collapses an open card, or dismisses a closed one.
                                dragY <= -48f && expand.value > 0.5f -> onCollapse()
                                dragY <= -48f && settings.swipeUpToDismiss -> onDismiss()
                                dragX <= -48f -> onSwipeLeft()
                                dragX >= 48f -> onSwipeRight()
                                expand.value > 0.45f -> onExpand()
                                else -> {
                                    // A partial drag must always settle back to the current state.
                                    // Otherwise the island can remain stranded between capsule and card.
                                    val target = if (expanded) 1f else 0f
                                    scope.launch {
                                        if (animationsEnabled) {
                                            expand.animateTo(
                                                target,
                                                spring(dampingRatio = 0.82f, stiffness = 420f)
                                            )
                                        } else {
                                            expand.snapTo(target)
                                        }
                                    }
                                }
                            }
                            dragY = 0f
                            dragX = 0f
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        dragY += dragAmount.y
                        dragX += dragAmount.x
                        if (settings.swipeDownToExpand && abs(dragY) > abs(dragX)) {
                            val next = (startExpand + dragY / 190f).coerceIn(0f, 1f)
                            scope.launch { expand.snapTo(next) }
                        }
                    }
                }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        when (mode) {
                            IslandMode.IDLE ->
                                if (settings.idleTapLocks) onIdleShortcut() else onExpand()
                            IslandMode.GLOW, IslandMode.EVENT_COMPACT -> onExpand()
                            IslandMode.EVENT_EXPANDED -> onOpenApp()
                        }
                    },
                    onLongClick = onOpenSettings
                )
        ) {
            CapsuleBody(
                mode = mode,
                event = event,
                settings = settings,
                accent = accent,
                compactHeight = compactHeight,
                title = title,
                body = body,
                remaining = remaining,
                expanded = expanded,
                expand = expand.value,
                onDismiss = onDismiss,
                onOpenApp = onOpenApp,
                onReply = onReply,
                activityCount = activityCount,
                suggestions = suggestions,
                onOpenPackage = onOpenPackage,
                cutoutWidth = cutoutDp.dp,
                slots = slots,
                widgetValues = widgetValues,
                privacy = privacy
            )

        }

        // Second activity, the detached minimal dot iOS shows next to the island.
        if (
            secondary != null &&
            settings.showSecondActivity &&
            !expanded &&
            // Do not render a duplicate detached bubble for another notification from the same app/type.
            (secondary.packageName != event.packageName || secondary.type != event.type) &&
            secondary.notificationKey != event.notificationKey
        ) {
            Box(
                modifier = Modifier
                    .size(compactHeight)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = settings.opacity.coerceIn(0.35f, 1f)))
                    .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onNextActivity
                    ),
                contentAlignment = Alignment.Center
            ) {
                IslandAppIcon(secondary, size = compactHeight - 12.dp, radius = 12.dp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CapsuleBody(
    mode: IslandMode,
    event: IslandEvent,
    settings: IslandSettings,
    accent: Color,
    compactHeight: Dp,
    title: String,
    body: String,
    remaining: Long?,
    expanded: Boolean,
    expand: Float,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onReply: () -> Unit,
    activityCount: Int,
    suggestions: List<Pair<String, String>>,
    onOpenPackage: (String) -> Unit,
    cutoutWidth: Dp = 0.dp,
    slots: CapsuleSlots,
    widgetValues: Map<IslandWidget, String> = emptyMap(),
    privacy: PrivacyState = PrivacyState()
) {
    val idleWidgets = if (mode == IslandMode.IDLE || mode == IslandMode.GLOW) {
        IslandWidgets.enabled(settings)
    } else {
        emptyList()
    }
    var callNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(event.callStart) {
        while (event.callStart != null) {
            callNow = System.currentTimeMillis()
            delay(1000)
        }
    }
    val callElapsed = event.callStart?.let { (callNow - it).coerceAtLeast(0L) }

    val media = MediaSessionBridge.snapshot
    val isMedia = event.type == "MUSIC" && media != null
    val headerTitle = if (isMedia) media!!.title else title
    val headerSubtitle = when {
        event.isCall -> tr("En cours") + " — " + formatRemaining(callElapsed ?: 0L)
        isMedia -> media!!.artist.ifBlank { media.packageName }
        event.progressIndeterminate -> "Téléchargement — " + tr("En cours")
        event.progress != null -> "Téléchargement — ${event.progress}%"
        event.timerEnd != null -> formatRemaining(remaining ?: 0L)
        else -> event.appLabel
    }

    Box(modifier = Modifier.fillMaxSize()) {
            // Idle / glow: only the app icon, no text.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (mode == IslandMode.IDLE || mode == IslandMode.GLOW) 1f else 0f),
                contentAlignment = Alignment.Center
            ) {
                if (idleWidgets.isEmpty() && !privacy.active) {
                    if (event.title.isNotBlank() || mode == IslandMode.GLOW) {
                        IslandAppIcon(
                            event,
                            size = (compactHeight - 12.dp).coerceAtMost(18.dp),
                            radius = 6.dp
                        )
                    }
                } else {
                    // Widgets sit on both sides of the camera hole, which stays free in the middle.
                    val half = (idleWidgets.size + 1) / 2
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (privacy.camera) WidgetBadge("📷")
                            if (privacy.microphone) WidgetBadge("🎤")
                            idleWidgets.take(half).forEach { WidgetBadge(it, widgetValues[it].orEmpty()) }
                        }
                        Spacer(Modifier.width(cutoutWidth))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            idleWidgets.drop(half).forEach { WidgetBadge(it, widgetValues[it].orEmpty()) }
                        }
                    }
                }
            }

            // Compact: measured leading/trailing slots keep the camera hole clear.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (mode == IslandMode.EVENT_COMPACT) (1f - expand).coerceIn(0f, 1f) else 0f),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.width(slots.leadingWidthDp.dp).fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showAppIcon && slots.leading != SlotContent.NONE) {
                            IslandAppIcon(
                                event,
                                size = compactHeight - 12.dp,
                                radius = (compactHeight - 12.dp) / 2.6f
                            )
                            if (slots.leading == SlotContent.ICON_AND_TITLE) Spacer(Modifier.width(7.dp))
                        }
                        if (slots.leading == SlotContent.ICON_AND_TITLE) Text(
                            text = title,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.1).sp,
                            fontFamily = FontFamily.SansSerif,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    Spacer(Modifier.width(cutoutWidth))
                    if (slots.trailing == SlotContent.VALUE && slots.trailingWidthDp > 0) {
                        Box(
                            modifier = Modifier.width(slots.trailingWidthDp.dp).fillMaxHeight(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            when {
                                event.progress != null || event.progressIndeterminate -> Text(
                                    if (event.progressIndeterminate) "…" else "${event.progress}%",
                                    color = event.color,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                event.timerEnd != null -> Text(
                                    formatRemaining(remaining ?: 0L),
                                    color = event.color,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                event.isCall -> Text(
                                    formatRemaining(callElapsed ?: 0L),
                                    color = event.color,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                event.type == "NAV" -> Text(
                                    text = event.text,
                                    color = event.color,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                event.type == "MUSIC" -> AudioVisualizer(color = event.color, barHeight = 11.dp)
                                event.type == "BATTERY" -> Text(
                                    text = event.text,
                                    color = event.color,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                else -> Text(
                                    text = event.text,
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Expanded card
            Box(modifier = Modifier.fillMaxSize().alpha(expand.coerceIn(0f, 1f))) {
                Column(modifier = Modifier.fillMaxSize().padding(Metrics.l)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IslandAppIcon(event, size = Metrics.iconLarge, radius = 10.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                color = Color.White,
                                fontSize = Metrics.titleSize,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = headerSubtitle,
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .combinedClickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onDismiss
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    when {
                        event.progress != null || event.progressIndeterminate -> {
                            Text(
                                text = body,
                                color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(8.dp))
                            IslandProgress(
                                progress = event.progress ?: 0,
                                accent = accent,
                                progressMax = event.progressMax ?: 100,
                                segments = event.progressSegments,
                                points = event.progressPoints,
                                indeterminate = event.progressIndeterminate
                            )
                        }
                        event.timerEnd != null -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatRemaining(remaining ?: 0L),
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Light,
                                    letterSpacing = (-0.5).sp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = body,
                                    color = Color.White.copy(alpha = Metrics.SECONDARY_ALPHA),
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        event.type == "MUSIC" -> {
                            if (media != null) {
                                MediaExpanded(media, accent)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AudioVisualizer(color = event.color, barHeight = 18.dp, barWidth = 3.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = body,
                                        color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        else -> Text(
                            text = body,
                            color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (suggestions.isNotEmpty() && expanded) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            tr("Applications récentes"),
                            color = Color.White.copy(alpha = Metrics.TERTIARY_ALPHA),
                            fontSize = 10.5.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            suggestions.take(3).forEach { (pkg, label) ->
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { onOpenPackage(pkg) }
                                        )
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (settings.enableReply && event.replyInputs != null) {
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accent.copy(alpha = 0.18f))
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onReply
                                    )
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    tr("Répondre"),
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                            event.actions.take(2).forEach { action ->
                                Box(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(accent.copy(alpha = 0.18f))
                                        .combinedClickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = { runCatching { action.intent.send() } }
                                        )
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        action.title,
                                        color = accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(accent.copy(alpha = 0.18f))
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onOpenApp
                                    )
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.OpenInNew, null, tint = accent, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Ouvrir"), color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        Spacer(Modifier.weight(1f))
                        if (activityCount > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                repeat(activityCount.coerceAtMost(3)) { index ->
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Color.White.copy(alpha = if (index == 0) 0.85f else 0.3f)
                                            )
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = ClockFormat.format(Date()),
                            color = Color.White.copy(alpha = Metrics.TERTIARY_ALPHA),
                            fontSize = 11.sp
                        )
                    }
                }
            }    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaIconButton(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}

/** Album art, live progress and transport controls driven by the real MediaSession. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaExpanded(media: MediaSnapshot, accent: Color) {
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(media.title, media.playing) {
        while (true) {
            tick = System.currentTimeMillis()
            delay(500)
        }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        val art = media.albumArt
        if (art != null) {
            Image(
                bitmap = art.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MusicNote, null, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            val played = formatRemaining(media.currentPosition())
            val total = formatRemaining(media.durationMs)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(media.progressFraction())
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent)
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "$played / $total",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp
            )
        }
    }

    Spacer(Modifier.height(8.dp))

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MediaIconButton(Icons.Rounded.SkipPrevious, 34.dp) { MediaSessionBridge.previous() }
        MediaIconButton(
            if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            42.dp
        ) { MediaSessionBridge.togglePlayPause() }
        MediaIconButton(Icons.Rounded.SkipNext, 34.dp) { MediaSessionBridge.next() }
    }
}

class NovaIslandService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private lateinit var composeView: ComposeView
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var prefs: SharedPreferences
    private val lifecycleOwner = MyLifecycleOwner()

    private val settingsState = mutableStateOf(IslandSettings())
    private val islandModeState = mutableStateOf(IslandMode.IDLE)
    private val eventsState = mutableStateOf<List<IslandEvent>>(emptyList())
    private val currentIndexState = mutableStateOf(0)
    private val cutoutDpState = mutableStateOf(0)
    private val suggestionsState = mutableStateOf<List<Pair<String, String>>>(emptyList())
    private var screenOn = true
    private var systemEventMonitor: SystemEventMonitor? = null
    private val privacyState = mutableStateOf(PrivacyState())
    private val privacyTicker = object : Runnable {
        override fun run() {
            privacyState.value = if (settingsState.value.privacyDots && ShizukuBridge.hasPermission()) {
                PrivacyMonitor.read()
            } else {
                PrivacyState()
            }
            handler.postDelayed(this, 5_000L)
        }
    }
    private val widgetValuesState = mutableStateOf<Map<IslandWidget, String>>(emptyMap())
    private val widgetTicker = object : Runnable {
        override fun run() {
            widgetValuesState.value = IslandWidgets.values(this@NovaIslandService, prefs)
            handler.postDelayed(this, 30_000L)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val busEvent: (IslandEvent) -> Unit = { showEvent(it) }
    private val busClear: () -> Unit = { clearIsland() }
    private val busDismissed: (String) -> Unit = { key -> dismissEvent(key) }
    private val suggestionsExecutor = Executors.newSingleThreadExecutor()
    @Volatile private var suggestionsRefreshPending = false

    private val currentEvent: IslandEvent
        get() = eventsState.value.getOrNull(currentIndexState.value) ?: IslandEvent()

    private val secondaryEvent: IslandEvent?
        get() = eventsState.value.getOrNull(currentIndexState.value + 1)

    private val collapseRunnable = Runnable {
        if (islandModeState.value == IslandMode.EVENT_COMPACT) setMode(IslandMode.IDLE)
    }

    private val glowRunnable = Runnable {
        if (islandModeState.value == IslandMode.GLOW) setMode(IslandMode.IDLE)
    }

    // Download progress is never simulated: NotificationListenerService supplies each real
    // progress update. Faking increments here made downloads appear to advance when they had not.
    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.novaisland.pro.EVENT" -> {
                    val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("contentIntent", PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra<PendingIntent>("contentIntent")
                    }
                    val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("appIcon", Bitmap::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra<Bitmap>("appIcon")
                    }
                    val actionTitles = intent.getStringArrayListExtra("actionTitles") ?: arrayListOf()
                    val actionIntents = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayListExtra("actionIntents", PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableArrayListExtra<PendingIntent>("actionIntents")
                    }
                    val actions = actionTitles.zip(actionIntents ?: arrayListOf())
                        .map { IslandAction(it.first, it.second) }
                    val replyActionIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra("replyActionIntent", PendingIntent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra<PendingIntent>("replyActionIntent")
                    }
                    val replyInputs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableArrayExtra("replyInputs", RemoteInput::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableArrayExtra("replyInputs") as? Array<RemoteInput>
                    }
                    val progress = intent.getIntExtra("progress", -1).takeIf { it >= 0 }
                    val timerSeconds = intent.getIntExtra("timerSeconds", -1)
                        .takeIf { it > 0 }

                    // A malformed extra must not take the overlay down with it.
                    runCatching {
                        showEvent(
                            IslandEvent(
                                type = intent.getStringExtra("type") ?: "MSG",
                                title = intent.getStringExtra("title") ?: "",
                                text = intent.getStringExtra("text") ?: "",
                                icon = intent.getStringExtra("icon") ?: "💬",
                                colorStr = intent.getStringExtra("color") ?: "#FFFFFF",
                                pendingIntent = pendingIntent,
                                appLabel = intent.getStringExtra("appLabel") ?: "Notification",
                                appIcon = icon,
                                progress = progress,
                                timerEnd = timerSeconds?.let { System.currentTimeMillis() + it * 1000L },
                                actions = actions,
                                isCall = intent.getStringExtra("type") == "CALL" || intent.getBooleanExtra("isCall", false),
                                callStart = if (intent.getStringExtra("type") == "CALL") System.currentTimeMillis() else null,
                                notificationKey = intent.getStringExtra("notificationKey"),
                                packageName = intent.getStringExtra("packageName"),
                                replyAction = replyActionIntent,
                                replyInputs = replyInputs,
                                replyResultKey = intent.getStringExtra("replyResultKey")
                            )
                        )
                    }
                }
                "com.novaisland.pro.REFRESH" -> applyVisibility()
                "com.novaisland.pro.CLEAR" -> clearIsland()
            }
        }
    }

    private fun showEvent(event: IslandEvent) {
        IslandSettingsStore.diagnostics(this).edit {
            putLong(IslandSettings.KEY_LAST_EVENT_TS, System.currentTimeMillis())
            putString(IslandSettings.KEY_LAST_EVENT_TYPE, event.type)
            putString(IslandSettings.KEY_LAST_EVENT_APP, event.appLabel)
        }
        eventsState.value = IslandQueue.merge(eventsState.value, event)
        currentIndexState.value = 0
        val settings = settingsState.value
        setMode(when {
            event.isCall -> IslandMode.EVENT_EXPANDED
            settings.discreteMode && event.priority >= IslandPriority.IMPORTANT -> IslandMode.GLOW
            settings.autoExpand -> IslandMode.EVENT_EXPANDED
            else -> IslandMode.EVENT_COMPACT
        })
        refreshSuggestions(event.packageName)
        applyVisibility()
        handler.removeCallbacks(collapseRunnable)
        handler.removeCallbacks(glowRunnable)
        when (islandModeState.value) {
            IslandMode.GLOW -> handler.postDelayed(glowRunnable, 4200L)
            IslandMode.EVENT_COMPACT -> handler.postDelayed(collapseRunnable, collapseDelayMs())
            IslandMode.EVENT_EXPANDED -> handler.postDelayed(collapseRunnable, collapseDelayMs())
            else -> Unit
        }
        if (settings.lockActivity) {
            LockScreenBridge.show(
                this,
                event.title.ifBlank { event.appLabel },
                event.text,
                event.appLabel,
                event.appIcon,
                event.progress
            )
        }
    }

    /** Opens the app that posted the notification, falling back to its launch intent. */
    private fun openOwnerApp(context: Context, event: IslandEvent) {
        val pending = event.pendingIntent
        if (pending != null) {
            val sent = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    // The overlay is not focused, so ask the system to allow the launch anyway.
                    val options = android.app.ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(
                            android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    }
                    pending.send(context, 0, null, null, null, null, options.toBundle())
                } else {
                    pending.send()
                }
            }.isSuccess
            if (sent) return
        }
        val pkg = event.packageName ?: return
        runCatching {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
                ?: packageManager.getLeanbackLaunchIntentForPackage(pkg)
                ?: return@runCatching
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launch)
        }
    }

    /** Swiping the island away can also clear the notification it represents. */
    private fun dismissCurrent(context: Context, settings: IslandSettings) {
        val event = currentEvent
        if (settings.dismissCancelsNotification && event.notificationKey != null) {
            IslandBus.cancel(event.notificationKey)
        }
        setMode(IslandMode.IDLE)
        handler.removeCallbacks(collapseRunnable)
        handler.removeCallbacks(glowRunnable)
        LockScreenBridge.clear(this)
    }

    /**
     * Recent background apps offered as suggestions inside the card. Parsing the stored log is
     * moved off the main thread and repeated calls collapse into a single refresh, so a burst of
     * notifications cannot stall the island.
     */
    private fun refreshSuggestions(excludePackage: String? = null) {
        if (suggestionsRefreshPending) return
        suggestionsRefreshPending = true
        val prefs = IslandSettingsStore.prefs(this)
        suggestionsExecutor.execute {
            val list = runCatching {
                NotificationLog.read(prefs)
                    .filter { it.packageName.isNotBlank() && it.packageName != excludePackage }
                    .distinctBy { it.packageName }
                    .take(3)
                    .map { it.packageName to it.appLabel }
            }.getOrDefault(emptyList())
            handler.post {
                suggestionsRefreshPending = false
                suggestionsState.value = list
            }
        }
    }

    /** Per-event duration when the user tuned it, otherwise the global one. */
    private fun collapseDelayMs(event: IslandEvent = currentEvent): Long =
        EventDurations.secondsFor(settingsState.value, event) * 1000L

    private fun dismissEvent(key: String) {
        val remaining = eventsState.value.filterNot { it.notificationKey == key }
        if (remaining.size == eventsState.value.size) return
        eventsState.value = remaining
        currentIndexState.value = 0
        if (remaining.isEmpty()) setMode(IslandMode.IDLE)
    }

    private fun clearIsland() {
        eventsState.value = emptyList()
        setMode(IslandMode.IDLE)
        handler.removeCallbacks(collapseRunnable)
        handler.removeCallbacks(glowRunnable)
        LockScreenBridge.clear(this)
    }

    private fun setMode(mode: IslandMode) {
        islandModeState.value = mode
        applyBlurBehind(settingsState.value.blurBehind && mode == IslandMode.EVENT_EXPANDED)
    }

    /**
     * Blur-behind only while the card is expanded and the user asked for it. Leaving
     * FLAG_BLUR_BEHIND on a wrapping overlay that resizes on every animation frame makes the
     * compositor blur the whole screen continuously, which freezes the device.
     */
    private fun applyBlurBehind(active: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        if (!::composeView.isInitialized || !::params.isInitialized) return
        val enable = active && windowManager.isCrossWindowBlurEnabled
        val applied = params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND != 0
        if (enable == applied) return
        params.flags = if (enable) {
            params.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
        } else {
            params.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
        }
        runCatching {
            params.setBlurBehindRadius(if (enable) 24 else 0)
            windowManager.updateViewLayout(composeView, params)
        }
    }

    private fun openPackage(context: Context, pkg: String) {
        runCatching {
            val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return@runCatching
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            context.startActivity(launch)
        }
    }

    private fun previousActivity() {
        if (eventsState.value.size < 2) return
        currentIndexState.value =
            (currentIndexState.value - 1 + eventsState.value.size) % eventsState.value.size
        setMode(IslandMode.EVENT_COMPACT)
        handler.removeCallbacks(collapseRunnable)
        handler.postDelayed(collapseRunnable, collapseDelayMs())
    }

    private fun nextActivity() {
        if (eventsState.value.size < 2) return
        currentIndexState.value = (currentIndexState.value + 1) % eventsState.value.size
        setMode(IslandMode.EVENT_COMPACT)
        handler.removeCallbacks(collapseRunnable)
        handler.postDelayed(collapseRunnable, collapseDelayMs())
    }

    private val connectivityCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = postSystemEvent(
            title = tr("Connecté"),
            text = networkLabel(network),
            icon = "📶",
            color = "#34C759"
        )

        override fun onLost(network: Network) = postSystemEvent(
            title = tr("Hors ligne"),
            text = "",
            icon = "📵",
            color = "#FF453A"
        )

        private fun postSystemEvent(title: String, text: String, icon: String, color: String) {
            if (!settingsState.value.systemIndicators) return
            handler.post {
                showEvent(
                    IslandEvent(
                        title = title,
                        text = text,
                        icon = icon,
                        colorStr = color,
                        appLabel = tr("Réseau")
                    )
                )
            }
        }

        private fun networkLabel(network: Network): String {
            val manager = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = manager?.getNetworkCapabilities(network) ?: return ""
            return when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> tr("Données mobiles")
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                else -> ""
            }
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            screenOn = intent?.action == Intent.ACTION_SCREEN_ON
            applyVisibility()
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, _ ->
        settingsState.value = IslandSettingsStore.load(sharedPreferences)
        applyPosition()
        applyVisibility()
    }


    private fun applyPosition() {
        if (!::params.isInitialized) return
        val settings = settingsState.value
        val density = resources.displayMetrics.density
        val rect = readCutoutRect()
        if (rect != null) {
            // Once attached, prefer the exact insets-derived cutout width for Compose sizing too.
            val liveCutoutWidthDp = (rect.width() / density).toInt()
            if (cutoutDpState.value != liveCutoutWidthDp) {
                cutoutDpState.value = liveCutoutWidthDp
            }
        }
        if (settings.autoAlign && rect != null) {
            val cutoutWidthDp = (rect.width() / density).toInt()
            val capsuleHeightDp = capsuleHeight(
                settings.capsuleStyle,
                cutoutWidthDp,
                settings.heightDp
            ).value
            val geometry = PixelGeometry.fromCutout(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                screenWidthPx = resources.displayMetrics.widthPixels,
                density = density,
                capsuleHeightDp = capsuleHeightDp
            )
            params.x = (geometry.xDp * density).toInt()
            params.y = (geometry.yDp * density).toInt()
        } else {
            params.x = (settings.posXDp * density).toInt()
            params.y = (settings.posYDp * density).toInt()
        }
        if (::composeView.isInitialized) windowManager.updateViewLayout(composeView, params)
    }

    private fun applyVisibility() {
        if (!::composeView.isInitialized || !::params.isInitialized) return
        val settings = settingsState.value
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        composeView.visibility = if (
            !settings.enabled ||
            (settings.hideInLandscape && landscape) ||
            (settings.hideOnLockScreen && !screenOn)
        ) {
            android.view.View.GONE
        } else {
            android.view.View.VISIBLE
        }
        applyBlurBehind(
            composeView.visibility == android.view.View.VISIBLE &&
                settings.blurBehind &&
                islandModeState.value == IslandMode.EVENT_EXPANDED
        )
    }

    /** Read the live cutout from the attached overlay first, then use the display fallback. */
    private fun readCutoutRect(): Rect? = runCatching {
        val attachedCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            ::composeView.isInitialized
        ) {
            composeView.rootWindowInsets?.displayCutout?.boundingRects?.firstOrNull()
        } else {
            null
        }
        if (attachedCutout != null) {
            Rect(attachedCutout)
        } else {
            @Suppress("DEPRECATION")
            val displayCutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                windowManager.defaultDisplay.cutout
            } else {
                null
            }
            displayCutout?.boundingRects?.firstOrNull()?.let(::Rect)
        }
    }.getOrNull()

    private fun readCutoutWidthDp(): Int {
        val rect = readCutoutRect() ?: return 0
        return (rect.width() / resources.displayMetrics.density).toInt()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = getSharedPreferences(IslandSettings.FILE, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        settingsState.value = IslandSettingsStore.load(prefs)

        lifecycleOwner.onCreate()
        lifecycleOwner.onStart()
        lifecycleOwner.onResume()

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        cutoutDpState.value = readCutoutWidthDp()

        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        val filter = IntentFilter().apply {
            addAction("com.novaisland.pro.EVENT")
            addAction("com.novaisland.pro.CLEAR")
            addAction("com.novaisland.pro.REFRESH")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Only this app sends these events; exporting them let any installed app
            // inject island content or clear it.
            registerReceiver(eventReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(eventReceiver, filter)
        }
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenReceiver, screenFilter)
        runCatching {
            (getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
                ?.registerDefaultNetworkCallback(connectivityCallback)
        }

        val settings = settingsState.value
        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                // Keep the overlay inside the physical display bounds; cutout access is
                // still explicitly allowed by LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES.
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (settings.posXDp * resources.displayMetrics.density).toInt()
            y = (settings.posYDp * resources.displayMetrics.density).toInt()
        }

        composeView.setContent {
            val context = LocalContext.current
            val currentSettings = settingsState.value
            NovaTheme(dynamicColor = currentSettings.dynamicColor) {
                NovaIslandContent(
                    mode = islandModeState.value,
                    event = currentEvent,
                    settings = currentSettings,
                    accent = MaterialTheme.colorScheme.primary,
                    cutoutDp = cutoutDpState.value,
                    secondary = secondaryEvent,
                    onDismiss = {
                        dismissCurrent(context, currentSettings)
                    },
                    onExpand = {
                        if (currentEvent.title.isBlank()) {
                            eventsState.value = listOf(
                                IslandEvent(
                                    title = tr("NOVA Island"),
                                    text = tr("Aucune nouvelle notification"),
                                    icon = "📫",
                                    appLabel = "NOVA Island"
                                )
                            )
                            currentIndexState.value = 0
                        }
                        setMode(IslandMode.EVENT_EXPANDED)
                        handler.removeCallbacks(collapseRunnable)
                        handler.postDelayed(collapseRunnable, collapseDelayMs())
                    },
                    onOpenApp = {
                        openOwnerApp(context, currentEvent)
                        setMode(IslandMode.IDLE)
                        handler.removeCallbacks(collapseRunnable)
                    },
                    onOpenSettings = {
                        setMode(IslandMode.IDLE)
                        handler.removeCallbacks(collapseRunnable)
                        val intent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        context.startActivity(intent)
                    },
                    onIdleShortcut = { performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) },
                    widgetValues = widgetValuesState.value,
                    privacy = privacyState.value,
                    onNextActivity = { nextActivity() },
                    onCollapse = {
                        setMode(IslandMode.EVENT_COMPACT)
                        handler.removeCallbacks(collapseRunnable)
                        handler.postDelayed(collapseRunnable, collapseDelayMs())
                    },
                    onSwipeLeft = {
                        if (eventsState.value.size > 1) {
                            nextActivity()
                        } else {
                            setMode(IslandMode.IDLE)
                            handler.removeCallbacks(collapseRunnable)
                        }
                    },
                    onSwipeRight = {
                        if (eventsState.value.size > 1) {
                            previousActivity()
                        } else if (eventsState.value.isNotEmpty()) {
                            setMode(IslandMode.EVENT_COMPACT)
                            handler.removeCallbacks(collapseRunnable)
                            handler.postDelayed(
                                collapseRunnable,
                                collapseDelayMs()
                            )
                        }
                    },
                    activityCount = eventsState.value.size,
                    suggestions = suggestionsState.value,
                    onOpenPackage = { pkg -> openPackage(context, pkg) },
                    onReply = {
                        val event = currentEvent
                        val actionIntent = event.replyAction
                        val inputs = event.replyInputs
                        val key = event.replyResultKey
                        if (actionIntent != null && inputs != null && key != null) {
                            context.startActivity(replyIntent(context, actionIntent, inputs, key, event.appLabel))
                        }
                    }
                )
            }
        }
        windowManager.addView(composeView, params)
        // Resolve the live display cutout after the overlay window exists.
        applyPosition()
        systemEventMonitor = SystemEventMonitor(
            context = this,
            enabled = { settingsState.value.systemIndicators },
            styles = { settingsState.value.eventStyles },
            emit = { showEvent(it) }
        ).also { it.start() }
        handler.removeCallbacks(widgetTicker)
        widgetTicker.run()
        handler.removeCallbacks(privacyTicker)
        privacyTicker.run()
        IslandBus.onEvent(busEvent)
        IslandBus.onClear(busClear)
        IslandBus.onDismissed(busDismissed)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        cutoutDpState.value = readCutoutWidthDp()
        // Display size, density and cutout coordinates can change with configuration.
        applyPosition()
        applyVisibility()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(eventReceiver) }
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching {
            (getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager)
                ?.unregisterNetworkCallback(connectivityCallback)
        }
        if (::prefs.isInitialized) prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        handler.removeCallbacks(widgetTicker)
        handler.removeCallbacks(privacyTicker)
        systemEventMonitor?.stop()
        systemEventMonitor = null
        IslandBus.offEvent(busEvent)
        IslandBus.offClear(busClear)
        IslandBus.offDismissed(busDismissed)
        handler.removeCallbacksAndMessages(null)
        suggestionsExecutor.shutdown()
        lifecycleOwner.onDestroy()
        if (::composeView.isInitialized) windowManager.removeView(composeView)
    }
}
