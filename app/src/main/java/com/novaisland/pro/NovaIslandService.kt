package com.novaisland.pro

import android.accessibilityservice.AccessibilityService
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.ui.NovaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

enum class IslandMode { IDLE, EVENT_COMPACT, EVENT_EXPANDED }

data class IslandEvent(
    val type: String = "MSG",
    val title: String = "",
    val text: String = "",
    val icon: String = "💬",
    val colorStr: String = "#FFFFFF",
    val pendingIntent: PendingIntent? = null,
    val appLabel: String = "Notification",
    val appIcon: Bitmap? = null
) {
    val color: Color
        get() = try {
            Color(android.graphics.Color.parseColor(colorStr))
        } catch (e: Exception) {
            Color.White
        }
}

private val NowFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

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

/** Leading app icon, or a tinted placeholder when the notification carried no icon. */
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NovaIslandContent(
    mode: IslandMode,
    event: IslandEvent,
    settings: IslandSettings,
    accent: Color,
    onDismiss: () -> Unit,
    onExpand: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val maxWidth = configuration.screenWidthDp.dp - 24.dp

    val compactWidth = settings.widthDp.dp.coerceAtMost(maxWidth)
    val compactHeight = settings.heightDp.dp
    val expandedWidth = minOf(371.dp, maxWidth)

    val targetWidth = when (mode) {
        IslandMode.EVENT_EXPANDED -> expandedWidth
        else -> compactWidth
    }
    val targetHeight = when (mode) {
        IslandMode.EVENT_EXPANDED -> 156.dp
        else -> compactHeight
    }
    val targetRadius = when (mode) {
        IslandMode.EVENT_EXPANDED -> 40.dp
        else -> minOf(settings.cornerDp.dp, compactHeight / 2)
    }

    val animatedWidth by animateDpAsState(targetWidth, spring(dampingRatio = 0.78f, stiffness = 420f), label = "width")
    val animatedHeight by animateDpAsState(targetHeight, spring(dampingRatio = 0.78f, stiffness = 420f), label = "height")
    val cornerRadius by animateDpAsState(targetRadius, spring(dampingRatio = 0.78f, stiffness = 420f), label = "radius")
    val visible by animateFloatAsState(if (isLandscape) 0f else 1f, tween(220), label = "alpha")

    val title = if (settings.privacyMode) event.appLabel else event.title.ifBlank { event.appLabel }
    val body = if (settings.privacyMode) "Contenu masqué" else event.text

    Box(
        modifier = Modifier
            .size(animatedWidth, animatedHeight)
            .alpha(visible)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.Black.copy(alpha = settings.opacity.coerceIn(0.35f, 1f)))
            .border(0.5.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(cornerRadius))
            .pointerInput(mode, settings) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    when {
                        dragAmount.y < -12f && settings.swipeUpToDismiss -> onDismiss()
                        dragAmount.y > 12f && settings.swipeDownToExpand && mode == IslandMode.EVENT_COMPACT -> onExpand()
                    }
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isLandscape,
                onClick = {
                    when (mode) {
                        IslandMode.IDLE -> onExpand()
                        IslandMode.EVENT_COMPACT -> onExpand()
                        IslandMode.EVENT_EXPANDED -> onOpenApp()
                    }
                },
                onLongClick = onOpenSettings
            )
    ) {
        AnimatedVisibility(
            visible = mode != IslandMode.EVENT_EXPANDED,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.94f),
            exit = fadeOut(tween(90))
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (settings.showAppIcon) {
                    IslandAppIcon(event, size = compactHeight - 12.dp, radius = (compactHeight - 12.dp) / 2.6f)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.1).sp,
                    fontFamily = FontFamily.SansSerif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.weight(1f))
                when {
                    event.type == "MUSIC" -> AudioVisualizer(color = event.color, barHeight = 12.dp)
                    event.type == "BATTERY" -> Text(
                        text = event.text,
                        color = event.color,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    else -> Text(
                        text = NowFormat.format(Date()),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = mode == IslandMode.EVENT_EXPANDED,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(240, delayMillis = 90)) + scaleIn(tween(240, delayMillis = 90), initialScale = 0.96f),
            exit = fadeOut(tween(110))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IslandAppIcon(event, size = 30.dp, radius = 9.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (event.type == "MUSIC") "Lecture en cours" else event.appLabel,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 11.sp,
                            maxLines = 1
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
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (event.type == "MUSIC") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AudioVisualizer(color = event.color, barHeight = 18.dp, barWidth = 3.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = body,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.weight(1f))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenApp
                            )
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.OpenInNew, null, tint = accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ouvrir", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = NowFormat.format(Date()),
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }
            }
        }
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
    private val currentEventState = mutableStateOf(IslandEvent())
    private var screenOn = true

    private val handler = Handler(Looper.getMainLooper())
    private val collapseRunnable = Runnable {
        if (islandModeState.value == IslandMode.EVENT_COMPACT) islandModeState.value = IslandMode.IDLE
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_CONNECTED) {
                val batteryStatus = context?.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val batteryPct = if (level != -1 && scale != -1) (level * 100 / scale.toFloat()).toInt() else 100

                currentEventState.value = IslandEvent(
                    type = "BATTERY",
                    title = "En charge",
                    text = "$batteryPct%",
                    icon = "⚡",
                    colorStr = "#00E676",
                    appLabel = "Batterie"
                )
                islandModeState.value = IslandMode.EVENT_COMPACT
                handler.removeCallbacks(collapseRunnable)
                handler.postDelayed(collapseRunnable, settingsState.value.collapseSeconds * 1000L)
            }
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

                    currentEventState.value = IslandEvent(
                        type = intent.getStringExtra("type") ?: "MSG",
                        title = intent.getStringExtra("title") ?: "",
                        text = intent.getStringExtra("text") ?: "",
                        icon = intent.getStringExtra("icon") ?: "💬",
                        colorStr = intent.getStringExtra("color") ?: "#FFFFFF",
                        pendingIntent = pendingIntent,
                        appLabel = intent.getStringExtra("appLabel") ?: "Notification",
                        appIcon = icon
                    )
                    val settings = settingsState.value
                    islandModeState.value = if (settings.autoExpand) IslandMode.EVENT_EXPANDED else IslandMode.EVENT_COMPACT
                    handler.removeCallbacks(collapseRunnable)
                    handler.postDelayed(collapseRunnable, settings.collapseSeconds * 1000L)
                }
                "com.novaisland.pro.CLEAR" -> {
                    islandModeState.value = IslandMode.IDLE
                    handler.removeCallbacks(collapseRunnable)
                }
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
        params.x = settings.posXDp
        params.y = settings.posYDp
        if (::composeView.isInitialized) windowManager.updateViewLayout(composeView, params)
    }

    private fun applyVisibility() {
        if (!::composeView.isInitialized) return
        val settings = settingsState.value
        composeView.visibility = if (settings.hideOnLockScreen && !screenOn) {
            android.view.View.GONE
        } else {
            android.view.View.VISIBLE
        }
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
        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        val filter = IntentFilter().apply {
            addAction("com.novaisland.pro.EVENT")
            addAction("com.novaisland.pro.CLEAR")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(eventReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(eventReceiver, filter)
        }
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_POWER_CONNECTED))
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(screenReceiver, screenFilter)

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
            x = settings.posXDp
            y = settings.posYDp
        }

        composeView.setContent {
            val context = LocalContext.current
            val currentSettings = settingsState.value
            NovaTheme(dynamicColor = currentSettings.dynamicColor) {
                NovaIslandContent(
                    mode = islandModeState.value,
                    event = currentEventState.value,
                    settings = currentSettings,
                    accent = MaterialTheme.colorScheme.primary,
                    onDismiss = {
                        islandModeState.value = IslandMode.IDLE
                        handler.removeCallbacks(collapseRunnable)
                    },
                    onExpand = {
                        if (currentEventState.value.title.isBlank()) {
                            currentEventState.value = IslandEvent(
                                title = "NOVA Island",
                                text = "Aucune nouvelle notification",
                                icon = "📫",
                                appLabel = "NOVA Island"
                            )
                        }
                        islandModeState.value = IslandMode.EVENT_EXPANDED
                        handler.removeCallbacks(collapseRunnable)
                        handler.postDelayed(collapseRunnable, currentSettings.collapseSeconds * 1000L)
                    },
                    onOpenApp = {
                        runCatching { currentEventState.value.pendingIntent?.send() }
                        islandModeState.value = IslandMode.IDLE
                        handler.removeCallbacks(collapseRunnable)
                    },
                    onOpenSettings = {
                        islandModeState.value = IslandMode.IDLE
                        handler.removeCallbacks(collapseRunnable)
                        val intent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        context.startActivity(intent)
                    }
                )
            }
        }
        windowManager.addView(composeView, params)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        super.onDestroy()
        runCatching { unregisterReceiver(eventReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(screenReceiver) }
        if (::prefs.isInitialized) prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        lifecycleOwner.onDestroy()
        if (::composeView.isInitialized) windowManager.removeView(composeView)
    }
}
