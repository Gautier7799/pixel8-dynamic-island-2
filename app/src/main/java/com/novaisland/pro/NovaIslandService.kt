package com.novaisland.pro

import android.accessibilityservice.AccessibilityService
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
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
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.data.CapsuleMoment
import com.novaisland.pro.data.CapsuleSlots
import com.novaisland.pro.data.CapsuleSpecMapper
import com.novaisland.pro.data.SlotContent
import com.novaisland.pro.data.DismissalPolicy
import com.novaisland.pro.data.IslandExpiry
import com.novaisland.pro.data.IslandPriority
import com.novaisland.pro.data.IslandQueue
import com.novaisland.pro.data.IslandSnapshot
import com.novaisland.pro.data.EventDurations
import com.novaisland.pro.data.CapsulePaint
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.data.IslandWidget
import com.novaisland.pro.data.IslandWidgets
import com.novaisland.pro.data.PixelGeometry
import com.novaisland.pro.data.LockScreenBridge
import com.novaisland.pro.data.MediaSessionBridge
import com.novaisland.pro.data.NotificationLog
import com.novaisland.pro.data.MediaSnapshot
import com.novaisland.pro.ui.Metrics
import com.novaisland.pro.ui.NovaTheme
import com.novaisland.pro.ui.tr
import kotlin.math.roundToInt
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
    val timerEnd: Long? = null,
    val callStart: Long? = null,
    val actions: List<IslandAction> = emptyList(),
    val isCall: Boolean = false,
    val notificationKey: String? = null,
    val packageName: String? = null,
    val replyAction: PendingIntent? = null,
    val replyInputs: Array<RemoteInput>? = null,
    val replyResultKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** When the data becomes outdated: the capsule dims but stays. */
    val staleAt: Long? = null,
    /** When the activity must leave the capsule, whatever its eight-hour cap. */
    val endsAt: Long? = null,
    val dismissal: DismissalPolicy = DismissalPolicy.DEFAULT,
    /** Tie-breaker between activities of the same rank. */
    val relevance: Float = 0f
) {
    val priority: Int
        get() = IslandPriority.rank(type, isTimer = timerEnd != null, hasProgress = progress != null)

    val color: Color
        get() = try {
            Color(android.graphics.Color.parseColor(colorStr))
        } catch (e: Exception) {
            Color.White
        }
}

data class IslandAction(val title: String, val intent: PendingIntent)

private const val KEY_QUEUE_SNAPSHOT = "island_queue_snapshot"
private const val KEYLINE_ALPHA = 0.28f
private const val BUBBLE_SCALE = 1.5f
/** How far the island flinches when the bubble detaches, in dp. */
private const val SHAKE_DP = 15f
private const val META_BALL_BLUR_DP = 14f

/** Keeps every pixel above the cutoff fully opaque and drops the rest: the gooey neck. */
private const val META_BALL_AGSL = """
uniform shader composable;
uniform float cutoff;

half4 main(float2 fragCoord) {
    half4 color = composable.eval(fragCoord);
    return half4(color.r, color.g, color.b, color.a > cutoff ? 1.0 : 0.0);
}
"""
// Dot (30 dp) plus the gap and the slack that keeps it clear of the clock.
private const val SECOND_ACTIVITY_DP = 44

private val ClockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

private fun formatRemaining(millis: Long): String {
    val total = (millis / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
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

/** Thin progress track used for downloads and other long-running tasks. */
@Composable
private fun IslandProgress(progress: Int, accent: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth((progress.coerceIn(0, 100)) / 100f)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(accent)
        )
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
    val maxWidth = configuration.screenWidthDp.dp - 24.dp

    val localContext = LocalContext.current
    // The bar is sized against the real status bar, so it never covers the clock or the LTE icons.
    val statusBarDp = remember(localContext) {
        val id = localContext.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (id > 0) {
            (localContext.resources.getDimensionPixelSize(id) / localContext.resources.displayMetrics.density).toInt()
        } else {
            CapsuleSpecMapper.DEFAULT_STATUS_BAR_DP
        }
    }
    // Every dimension comes from CapsuleSpecMapper: presets, bar, card and the rule that a bar too
    // narrow to split around the hole falls back to the minimal presentation.
    val capsuleMetrics = remember(
        settings.capsuleStyle,
        settings.widthDp,
        settings.heightDp,
        cutoutDp,
        configuration.screenWidthDp,
        statusBarDp
    ) {
        CapsuleSpecMapper.metrics(
            style = settings.capsuleStyle,
            cutoutDp = cutoutDp,
            customWidthDp = settings.widthDp,
            customHeightDp = settings.heightDp,
            screenWidthDp = configuration.screenWidthDp,
            statusBarHeightDp = statusBarDp
        )
    }
    val idleSpec = CapsuleSpecMapper.spec(CapsuleMoment.IDLE, capsuleMetrics)
    val compactSpec = CapsuleSpecMapper.spec(CapsuleMoment.COMPACT, capsuleMetrics)
    val expandedSpec = CapsuleSpecMapper.spec(CapsuleMoment.EXPANDED, capsuleMetrics)
    val minimalOnly = compactSpec.minimalOnly

    val expanded = mode == IslandMode.EVENT_EXPANDED && !isLandscape
    val secondActivityShown = secondary != null && settings.showSecondActivity && !expanded

    val tinyWidth = idleSpec.widthDp.dp.coerceAtMost(maxWidth)
    val tinyHeight = idleSpec.heightDp.dp
    // The detached dot sits inside the same clock-to-LTE span as the bar, so the two never push the
    // bar over the status bar icons.
    val barWidth = (compactSpec.widthDp - if (secondActivityShown) SECOND_ACTIVITY_DP else 0).dp
    val barHeight = compactSpec.heightDp.dp
    val compactWidth = tinyWidth
    val compactHeight = tinyHeight
    val idleWidgets = if (mode == IslandMode.IDLE || mode == IslandMode.GLOW) {
        IslandWidgets.enabled(settings)
    } else {
        emptyList()
    }
    val idleWidgetsWidth = ((idleWidgets.size + if (privacy.active) 1 else 0) * 34).dp
    val expandedWidth = expandedSpec.widthDp.dp
    val expandedHeight = expandedSpec.heightDp.dp

    // idle/glow = thin capsule on the camera hole, compact = wide notification bar, expanded = card
    // Respect the system "remove animations" accessibility setting.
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
            expand.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 300f))
        } else {
            expand.snapTo(target)
        }
    }

    val baseWidth by animateDpAsState(
        when {
            mode == IslandMode.EVENT_COMPACT -> barWidth
            idleWidgets.isNotEmpty() || privacy.active -> compactWidth + idleWidgetsWidth
            else -> compactWidth
        },
        spring(dampingRatio = 0.62f, stiffness = 200f),
        label = "baseWidth"
    )
    val baseHeight by animateDpAsState(
        if (mode == IslandMode.EVENT_COMPACT) barHeight else compactHeight,
        spring(dampingRatio = 0.62f, stiffness = 200f),
        label = "baseHeight"
    )
    // A capsule, never a rounded rectangle: the radius follows the height.
    val barRadius = baseHeight / 2
    val animatedWidth = baseWidth + (expandedWidth - baseWidth) * expand.value
    val animatedHeight = baseHeight + (expandedHeight - baseHeight) * expand.value
    val cornerRadius = barRadius + (Metrics.cardRadius - barRadius) * expand.value
    val visible by animateFloatAsState(1f, tween(200), label = "alpha")
    // The shape grows first, the words follow: the delay is what makes the transition read as one
    // gesture instead of a resize with text glued on.
    val compactAlpha by animateFloatAsState(
        targetValue = if (mode == IslandMode.EVENT_COMPACT) 1f else 0f,
        animationSpec = tween(
            durationMillis = 300,
            delayMillis = if (mode == IslandMode.EVENT_COMPACT) 240 else 0
        ),
        label = "compactAlpha"
    )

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
    LaunchedEffect(event.timerEnd, event.callStart, event.staleAt) {
        while (event.timerEnd != null || event.callStart != null || event.staleAt != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = event.timerEnd?.let { (it - now).coerceAtLeast(0) }
    val stale = event.staleAt?.let { now >= it } ?: false
    val staleAlpha by animateFloatAsState(if (stale) 0.55f else 1f, tween(400), label = "stale")

    // Second activity, the detached minimal dot iOS shows next to the island.
    val bubbleEvent = secondary?.takeIf { secondActivityShown }
    // The island flinches when the bubble leaves it, the same 15 dp the reference uses.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(bubbleEvent != null) {
        if (bubbleEvent != null && animationsEnabled) {
            shake.animateTo(SHAKE_DP, tween(90))
            shake.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 200f))
        } else {
            shake.snapTo(0f)
        }
    }
    Box(Modifier.offset { IntOffset(shake.value.roundToInt(), 0) }) {
        // A black goo layer behind the two shapes: blurred, then thresholded by an AGSL shader, so
        // the bubble grows out of the pill instead of appearing next to it.
        if (bubbleEvent != null && animationsEnabled) {
            MetaBallGoo(
                bubbleSize = compactHeight,
                gap = 8.dp,
                pillWidth = animatedWidth,
                pillHeight = animatedHeight,
                cornerRadius = cornerRadius
            )
        }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnimatedVisibility(
            visible = bubbleEvent != null,
            enter = fadeIn(animationSpec = tween(if (animationsEnabled) 140 else 0)) +
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(if (animationsEnabled) 180 else 0)
                ) +
                scaleIn(
                    initialScale = if (animationsEnabled) BUBBLE_SCALE else 1f,
                    animationSpec = spring(dampingRatio = 0.38f, stiffness = 300f)
                ),
            exit = fadeOut(animationSpec = tween(if (animationsEnabled) 120 else 0))
        ) {
            if (bubbleEvent != null) {
                Box(
                    modifier = Modifier
                        .size(compactHeight)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = settings.opacity.coerceIn(0.35f, 1f)))
                        .border(0.5.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onNextActivity
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IslandAppIcon(bubbleEvent, size = compactHeight - 12.dp, radius = 12.dp)
                }
            }
        }
        Box(
            modifier = Modifier
                .size(animatedWidth, animatedHeight)
                .alpha(visible * staleAlpha)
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
                        // Keyline tint: a call, a timer and a download are told apart by the outline
                        // before any word is read.
                        mode != IslandMode.IDLE -> event.color.copy(alpha = KEYLINE_ALPHA)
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
                cutoutWidth = compactWidth,
                minimalOnly = minimalOnly,
                slots = CapsuleSpecMapper.slots(capsuleMetrics),
                compactAlpha = compactAlpha,
                widgetValues = widgetValues,
                privacy = privacy
            )
            // Glass: a soft highlight along the top edge, the way the reference capsule catches light.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.10f),
                            0.38f to Color.Transparent
                        )
                    )
            )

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
    minimalOnly: Boolean = false,
    slots: CapsuleSlots = CapsuleSlots(0, 0, SlotContent.ICON_AND_TITLE, SlotContent.VALUE),
    compactAlpha: Float = 1f,
    widgetValues: Map<IslandWidget, String> = emptyMap(),
    privacy: PrivacyState = PrivacyState()
) {
    val idleMargins = CapsuleSpecMapper.margins(CapsuleMoment.IDLE).horizontalDp
    val compactMargins = CapsuleSpecMapper.margins(CapsuleMoment.COMPACT).horizontalDp
    val cardMargins = CapsuleSpecMapper.margins(CapsuleMoment.EXPANDED).horizontalDp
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
                        modifier = Modifier.fillMaxSize().padding(horizontal = idleMargins.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (privacy.camera) WidgetBadge("📷")
                            if (privacy.microphone) WidgetBadge("🎤")
                            idleWidgets.take(half).forEach { WidgetBadge(it, widgetValues[it].orEmpty()) }
                        }
                        Spacer(Modifier.width(cutoutWidth))
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            idleWidgets.drop(half).forEach { WidgetBadge(it, widgetValues[it].orEmpty()) }
                        }
                    }
                }
            }

            // Compact: leading slot (icon + title) and trailing slot (value), iOS split style.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(compactAlpha * (1f - expand).coerceIn(0f, 1f)),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = compactMargins.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Two halves that never meet: the camera hole keeps the middle of the bar.
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (settings.showAppIcon && slots.leading != SlotContent.NONE) {
                            IslandAppIcon(event, size = compactHeight - 12.dp, radius = (compactHeight - 12.dp) / 2.6f)
                            Spacer(Modifier.width(7.dp))
                        }
                        // The title only takes the slot when the slot is wide enough to hold it.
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
                    if (!minimalOnly && slots.trailing == SlotContent.VALUE) Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        when {
                            event.progress != null -> Text(
                                "${event.progress}%",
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

            // Expanded card
            Box(modifier = Modifier.fillMaxSize().alpha(expand.coerceIn(0f, 1f))) {
                Column(modifier = Modifier.fillMaxSize().padding(cardMargins.dp)) {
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
                    // The body scrolls: a long notification must never push the buttons out of the card.
                    Column(
                        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    ) {

                        when {
                            event.progress != null -> {
                                Text(
                                    text = body,
                                    color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                IslandProgress(event.progress ?: 0, accent)
                            }
                            event.timerEnd != null -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatRemaining(remaining ?: 0L),
                                        color = Color.White,
                                        fontSize = 34.sp,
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
                                    ChipButton(label) { onOpenPackage(pkg) }
                                }
                            }
                        }

                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // A reply plus two actions no longer fit in 339 dp: scroll instead of clipping.
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (settings.enableReply && event.replyInputs != null) {
                                PillButton(tr("Répondre"), accent, onClick = onReply)
                                Spacer(Modifier.width(4.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                                event.actions.take(2).forEach { action ->
                                    PillButton(action.title, accent) { runCatching { action.intent.send() } }
                                    Spacer(Modifier.width(4.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                PillButton(tr("Ouvrir"), accent, icon = Icons.Rounded.OpenInNew, onClick = onOpenApp)
                        }
                        Spacer(Modifier.width(8.dp))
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

/**
 * Blurs the pill and the bubble into one silhouette, then thresholds the alpha with an AGSL shader
 * (Android 13+). The two shapes therefore pull a black neck between them instead of standing apart.
 * Below 13 there is no RuntimeShader, so the caller keeps the plain slide-and-scale bubble.
 */
@Composable
private fun MetaBallGoo(
    bubbleSize: Dp,
    gap: Dp,
    pillWidth: Dp,
    pillHeight: Dp,
    cornerRadius: Dp
) {
    if (Build.VERSION.SDK_INT < 33) return
    val shader = remember { RuntimeShader(META_BALL_AGSL) }
    val effect = remember(shader) {
        RenderEffect.createRuntimeShaderEffect(shader, "composable").asComposeRenderEffect()
    }
    Box(
        modifier = Modifier.graphicsLayer {
            shader.setFloatUniform("cutoff", 0.42f)
            renderEffect = effect
        }
    ) {
        Box(
            modifier = Modifier
                .size(bubbleSize)
                .blur(META_BALL_BLUR_DP.dp)
                .background(Color.Black, CircleShape)
        )
        Box(
            modifier = Modifier
                .offset(x = bubbleSize + gap)
                .size(pillWidth, pillHeight)
                .blur(META_BALL_BLUR_DP.dp)
                .background(Color.Black, RoundedCornerShape(cornerRadius))
        )
    }
}

/**
 * One press model for every control in the card: a 44 dp touch target around a smaller visual, a
 * quick scale-down and a brighter fill while the finger is down, and a light haptic tick on release.
 * A bare combinedClickable with no indication reads as "the tap was ignored".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (pressed: Boolean) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "press"
    )
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .widthIn(min = 44.dp)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
            content(pressed)
        }
    }
}

/** The rounded accent pill used for reply, notification actions and Ouvrir. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PillButton(
    label: String,
    accent: Color,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Pressable(onClick = onClick) { pressed ->
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(accent.copy(alpha = if (pressed) 0.34f else 0.18f))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** A neutral chip, used for the recent-app suggestions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChipButton(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) { pressed ->
        Box(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color.White.copy(alpha = if (pressed) 0.22f else 0.10f))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = Color.White.copy(alpha = Metrics.BODY_ALPHA),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MediaIconButton(icon: ImageVector, size: Dp, onClick: () -> Unit) {
    Pressable(onClick = onClick) { pressed ->
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (pressed) 0.24f else 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.52f))
        }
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

    /**
     * Retires activities that reached their end or the eight-hour cap. Without this, a download or
     * a navigation that never sends a final update stays in the capsule forever.
     */
    private val expiryTicker = object : Runnable {
        override fun run() {
            val pruned = IslandExpiry.prune(System.currentTimeMillis(), eventsState.value)
            if (pruned.size != eventsState.value.size) {
                eventsState.value = pruned
                currentIndexState.value = 0
                persistQueue()
                if (pruned.isEmpty()) setMode(IslandMode.IDLE)
            }
            handler.postDelayed(this, 15_000L)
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

    /** Drives download progress and keeps timers alive while the island is on screen. */
    private val tickRunnable = object : Runnable {
        override fun run() {
            val list = eventsState.value
            val updated = list.map { event ->
                when {
                    event.progress != null && event.progress < 100 ->
                        event.copy(progress = (event.progress + 4).coerceAtMost(100))
                    else -> event
                }
            }
            if (updated != list) eventsState.value = updated
            val running = updated.any { it.progress != null && it.progress < 100 }
            if (running && islandModeState.value != IslandMode.IDLE) handler.postDelayed(this, 900L)
        }
    }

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

    /**
     * ActivityKit's AlertConfiguration: a short tap when a new activity takes the capsule. Updates to
     * an activity already on screen stay silent, like an update without an alert configuration.
     */
    private fun alertForNewActivity() {
        val hapticsOn = android.provider.Settings.System.getInt(
            contentResolver,
            android.provider.Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1
        ) == 1
        if (!hapticsOn) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        } ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            vibrator.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun showEvent(event: IslandEvent) {
        IslandSettingsStore.diagnostics(this).edit {
            putLong(IslandSettings.KEY_LAST_EVENT_TS, System.currentTimeMillis())
            putString(IslandSettings.KEY_LAST_EVENT_TYPE, event.type)
            putString(IslandSettings.KEY_LAST_EVENT_APP, event.appLabel)
        }
        val isNewActivity = eventsState.value.none { IslandQueue.identity(it) == IslandQueue.identity(event) }
        eventsState.value = IslandExpiry.prune(
            System.currentTimeMillis(),
            IslandQueue.merge(eventsState.value, event)
        )
        if (isNewActivity) alertForNewActivity()
        currentIndexState.value = 0
        persistQueue()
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
        if (event.progress != null) {
            handler.removeCallbacks(tickRunnable)
            handler.post(tickRunnable)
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
        val remaining = IslandQueue.end(eventsState.value, key, System.currentTimeMillis())
        if (remaining.size == eventsState.value.size) return
        eventsState.value = remaining
        currentIndexState.value = 0
        persistQueue()
        if (remaining.isEmpty()) setMode(IslandMode.IDLE)
    }

    /** The queue survives a process death, like a Live Activity survives a relaunch. */
    private fun persistQueue() {
        if (!::prefs.isInitialized) return
        prefs.edit()
            .putString(KEY_QUEUE_SNAPSHOT, IslandSnapshot.encode(eventsState.value))
            .apply()
    }

    private fun clearIsland() {
        eventsState.value = emptyList()
        persistQueue()
        setMode(IslandMode.IDLE)
        handler.removeCallbacks(collapseRunnable)
        handler.removeCallbacks(glowRunnable)
        handler.removeCallbacks(tickRunnable)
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
        if (settings.autoAlign && rect != null) {
            val metrics = CapsuleSpecMapper.metrics(
                style = settings.capsuleStyle,
                cutoutDp = cutoutDpState.value,
                customWidthDp = settings.widthDp,
                customHeightDp = settings.heightDp,
                screenWidthDp = (resources.displayMetrics.widthPixels / density).toInt(),
                statusBarHeightDp = readStatusBarHeightDp()
            )
            val geometry = PixelGeometry.fromCutout(
                left = rect.left,
                top = rect.top,
                right = rect.right,
                bottom = rect.bottom,
                screenWidthPx = resources.displayMetrics.widthPixels,
                density = density,
                capsuleHeightDp = metrics.idleHeightDp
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

    /** Width of the camera hole in dp, so the AUTO capsule can hug it on devices like the Pixel 8. */
    /** The punch hole, in screen pixels, so the capsule can be placed on it instead of guessed. */
    private fun readCutoutRect(): Rect? = runCatching {
        @Suppress("DEPRECATION")
        val cutout = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            windowManager.defaultDisplay.cutout
        } else {
            null
        }
        cutout?.boundingRects?.firstOrNull()
    }.getOrNull()

    private fun readStatusBarHeightDp(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        if (id <= 0) return CapsuleSpecMapper.DEFAULT_STATUS_BAR_DP
        val px = resources.getDimensionPixelSize(id)
        return if (px > 0) (px / resources.displayMetrics.density).toInt() else CapsuleSpecMapper.DEFAULT_STATUS_BAR_DP
    }

    private fun readCutoutWidthDp(): Int {
        val rect = readCutoutRect() ?: return 0
        return (rect.width() / resources.displayMetrics.density).toInt()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = getSharedPreferences(IslandSettings.FILE, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        settingsState.value = IslandSettingsStore.load(prefs)
        eventsState.value = IslandQueue.restore(
            IslandSnapshot.decode(prefs.getString(KEY_QUEUE_SNAPSHOT, null)),
            System.currentTimeMillis()
        )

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
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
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
                    accent = if (currentSettings.accentColor != 0) {
                        Color(currentSettings.accentColor)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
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
        handler.removeCallbacks(expiryTicker)
        expiryTicker.run()
        if (eventsState.value.isNotEmpty()) setMode(IslandMode.EVENT_COMPACT)
        IslandBus.onEvent(busEvent)
        IslandBus.onClear(busClear)
        IslandBus.onDismissed(busDismissed)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyVisibility()
        cutoutDpState.value = readCutoutWidthDp()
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
