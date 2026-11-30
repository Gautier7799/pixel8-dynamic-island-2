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
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.Slider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    val mediaToken: MediaSession.Token? = null,
    val id: String = "",
    val persistent: Boolean = false,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val artwork: Bitmap? = null,
    val primaryActionIntent: PendingIntent? = null,
    val primaryActionLabel: String = "",
    val secondaryActionIntent: PendingIntent? = null,
    val secondaryActionLabel: String = ""
) {
    val color: Color get() = try { Color(android.graphics.Color.parseColor(colorStr)) } catch(e:Exception){ Color.White }
}

@Composable
fun AudioVisualizer(color: Color) {
    val transition = rememberInfiniteTransition(label = "audio")
    val anim1 by transition.animateFloat(initialValue = 0.3f, targetValue = 1f, animationSpec = infiniteRepeatable(animation = tween(300, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "a1")
    val anim2 by transition.animateFloat(initialValue = 0.9f, targetValue = 0.2f, animationSpec = infiniteRepeatable(animation = tween(250, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "a2")
    val anim3 by transition.animateFloat(initialValue = 0.4f, targetValue = 0.9f, animationSpec = infiniteRepeatable(animation = tween(400, easing = LinearEasing), repeatMode = RepeatMode.Reverse), label = "a3")

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(14.dp)) {
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(anim1).background(color, CircleShape))
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(anim2).background(color, CircleShape))
        Box(modifier = Modifier.width(3.dp).fillMaxHeight(anim3).background(color, CircleShape))
    }
}

class NovaIslandService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private lateinit var composeView: ComposeView
    private lateinit var params: WindowManager.LayoutParams
    private lateinit var prefs: SharedPreferences
    private val lifecycleOwner = MyLifecycleOwner()
    private var eventReceiverRegistered = false
    private var batteryReceiverRegistered = false
    private var overlayAdded = false

    private val islandModeState = mutableStateOf(IslandMode.IDLE)
    private val currentEventState = mutableStateOf(IslandEvent())
    // Keep up to three current activities and let the user move between them.
    private val activeEventsState = mutableStateOf<List<IslandEvent>>(emptyList())
    private val selectedEventIndexState = mutableStateOf(0)

    private fun upsertEvent(event: IslandEvent) {
        val maxActivities = if (::prefs.isInitialized) prefs.getInt("max_live_activities", 3).coerceIn(1, 3) else 3
        val updated = (listOf(event) + activeEventsState.value.filterNot { it.id == event.id }).take(maxActivities)
        activeEventsState.value = updated
        val boundToken = activeMediaController?.sessionToken
        if (boundToken != null && updated.none { it.mediaToken == boundToken }) {
            val fallbackMedia = updated.firstOrNull { it.type == "MUSIC" && it.mediaToken != null }
            if (fallbackMedia?.mediaToken != null) bindMediaController(fallbackMedia.mediaToken)
            else clearMediaController()
        }
        selectedEventIndexState.value = 0
        currentEventState.value = event
    }

    private fun removeEvent(eventId: String) {
        if (eventId.isBlank()) return
        val removedEvent = activeEventsState.value.firstOrNull { it.id == eventId }
        val currentEventId = currentEventState.value.id
        val wasSelected = currentEventId == eventId
        val updated = activeEventsState.value.filterNot { it.id == eventId }
        activeEventsState.value = updated
        if (removedEvent?.type == "MUSIC") {
            val nextMedia = updated.firstOrNull { it.type == "MUSIC" && it.mediaToken != null }
            if (nextMedia != null) bindMediaController(nextMedia.mediaToken!!)
            else clearMediaController()
        }
        if (updated.isEmpty()) {
            selectedEventIndexState.value = 0
            currentEventState.value = IslandEvent()
            islandModeState.value = IslandMode.IDLE
            handler.removeCallbacks(collapseRunnable)
            handler.removeCallbacks(expandedCollapseRunnable)
        } else {
            val retainedIndex = updated.indexOfFirst { it.id == currentEventId }
            val nextIndex = if (retainedIndex >= 0) retainedIndex else 0
            selectedEventIndexState.value = nextIndex
            currentEventState.value = updated[nextIndex]
            if (wasSelected) {
                islandModeState.value = IslandMode.EVENT_COMPACT
                if (updated[nextIndex].persistent) handler.removeCallbacks(collapseRunnable)
                else scheduleCollapse(prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15) * 1000L)
            }
        }
    }

    private fun selectEvent(direction: Int) {
        val events = activeEventsState.value
        if (events.size < 2) return
        val next = (selectedEventIndexState.value + direction + events.size) % events.size
        selectedEventIndexState.value = next
        currentEventState.value = events[next]
        val selected = events[next]
        if (selected.type == "MUSIC" && selected.mediaToken != null &&
            activeMediaController?.sessionToken != selected.mediaToken
        ) {
            bindMediaController(selected.mediaToken)
        }
    }
    private val islandWidthState = mutableStateOf(77.dp)
    private val islandHeightState = mutableStateOf(28.dp)
    private val islandBackgroundColorState = mutableStateOf(Color.Black)
    private val islandBackgroundOpacityState = mutableStateOf(1f)
    private val notificationGlowVisibleState = mutableStateOf(false)
    private val notificationGlowColorState = mutableStateOf(Color.White)
    private val gestureNavigationState = mutableStateOf(true)
    private val longPressEnabledState = mutableStateOf(true)
    private val swipeCollapseEnabledState = mutableStateOf(true)
    private val showMediaArtworkState = mutableStateOf(true)
    private val showMediaTimelineState = mutableStateOf(true)
    private val showCallActionsState = mutableStateOf(true)
    private val glassEffectState = mutableStateOf(true)
    private val adaptiveColorsState = mutableStateOf(true)

    private val handler = Handler(Looper.getMainLooper())
    private val notificationGlowRunnable = Runnable { notificationGlowVisibleState.value = false }
    private var activeMediaController: MediaController? = null

    private val mediaProgressRunnable = object : Runnable {
        override fun run() {
            val controller = activeMediaController ?: return
            updateMediaSnapshot(controller)
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                handler.postDelayed(this, 1000L)
            }
        }
    }

    private val mediaControllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateMediaSnapshot()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateMediaSnapshot()
            handler.removeCallbacks(mediaProgressRunnable)
            if (state?.state == PlaybackState.STATE_PLAYING) {
                handler.postDelayed(mediaProgressRunnable, 1000L)
            }
        }
    }

    private fun bindMediaController(token: MediaSession.Token) {
        runCatching {
            activeMediaController?.unregisterCallback(mediaControllerCallback)
            handler.removeCallbacks(mediaProgressRunnable)
            val controller = MediaController(this, token)
            activeMediaController = controller
            controller.registerCallback(mediaControllerCallback, handler)
            updateMediaSnapshot(controller)
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                handler.postDelayed(mediaProgressRunnable, 1000L)
            }
        }
    }

    private fun clearMediaController() {
        handler.removeCallbacks(mediaProgressRunnable)
        runCatching { activeMediaController?.unregisterCallback(mediaControllerCallback) }
        activeMediaController = null
    }

    private fun updateMediaSnapshot(controller: MediaController? = activeMediaController) {
        controller ?: return
        val event = activeEventsState.value.firstOrNull {
            it.type == "MUSIC" && it.mediaToken == controller.sessionToken
        } ?: currentEventState.value.takeIf {
            it.type == "MUSIC" && it.mediaToken == controller.sessionToken
        } ?: return
        val metadata = controller.metadata
        val playback = controller.playbackState
        val updated = event.copy(
            title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: event.title,
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: event.artist,
            album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() } ?: event.album,
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: event.durationMs,
            positionMs = playback?.position?.coerceAtLeast(0L) ?: event.positionMs,
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: event.artwork
        )
        activeEventsState.value = activeEventsState.value.map { if (it.id == event.id) updated else it }
        if (currentEventState.value.id == event.id) currentEventState.value = updated
    }
    // Compact-event timeout and expanded-view timeout are separate: expanded
    // activities return to compact mode instead of disappearing abruptly.
    private val collapseRunnable = Runnable {
        if (currentEventState.value.persistent) return@Runnable
        if (islandModeState.value != IslandMode.IDLE) islandModeState.value = IslandMode.IDLE
    }

    private val expandedCollapseRunnable = Runnable {
        if (activeEventsState.value.isNotEmpty()) {
            islandModeState.value = IslandMode.EVENT_COMPACT
            scheduleCollapse(prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15) * 1000L)
        } else {
            islandModeState.value = IslandMode.IDLE
        }
    }

    private fun scheduleCollapse(delayMs: Long) {
        handler.removeCallbacks(collapseRunnable)
        if (currentEventState.value.persistent) return
        if (!::prefs.isInitialized || prefs.getBoolean("auto_dismiss", true)) {
            handler.postDelayed(collapseRunnable, delayMs)
        }
    }

    private fun scheduleExpandedCollapse(delayMs: Long) {
        handler.removeCallbacks(expandedCollapseRunnable)
        handler.postDelayed(expandedCollapseRunnable, delayMs)
    }

    private fun expandCurrentEvent() {
        if (currentEventState.value.type == "BATTERY") return
        handler.removeCallbacks(collapseRunnable)
        islandModeState.value = IslandMode.EVENT_EXPANDED
        scheduleExpandedCollapse(10000L)
    }

    private fun collapseToCompact() {
        handler.removeCallbacks(expandedCollapseRunnable)
        if (activeEventsState.value.isEmpty()) {
            islandModeState.value = IslandMode.IDLE
        } else {
            islandModeState.value = IslandMode.EVENT_COMPACT
            scheduleCollapse(prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15) * 1000L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_CONNECTED ||
                intent?.action == Intent.ACTION_POWER_DISCONNECTED) {
                val batteryStatus = context?.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale.toFloat()).toInt() else -1
                val isCharging = intent?.action == Intent.ACTION_POWER_CONNECTED
                val title = if (isCharging) "Charging" else "On battery"
                val detail = if (batteryPct >= 0) "$batteryPct%" else ""
                val color = if (isCharging) "#00E676" else "#FFFFFF"

                upsertEvent(IslandEvent(
                    type = "BATTERY", title = title, text = detail, icon = "⚡",
                    colorStr = color, id = "system:battery", persistent = false
                ))
                islandModeState.value = IslandMode.EVENT_COMPACT
                val durationMs = prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15) * 1000L
                scheduleCollapse(durationMs)
            }
        }
    }

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "com.novaisland.pro.EVENT") {
                val type = intent.getStringExtra("type") ?: "MSG"
                val title = intent.getStringExtra("title") ?: ""
                val text = intent.getStringExtra("text") ?: ""
                val icon = intent.getStringExtra("icon") ?: "💬"
                val color = intent.getStringExtra("color") ?: "#FFFFFF"
                
                val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("contentIntent", PendingIntent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<PendingIntent>("contentIntent")
                }

                val mediaToken = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("mediaSessionToken", MediaSession.Token::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<MediaSession.Token>("mediaSessionToken")
                }
                val primaryActionIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("primaryActionIntent", PendingIntent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<PendingIntent>("primaryActionIntent")
                }
                val secondaryActionIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra("secondaryActionIntent", PendingIntent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra<PendingIntent>("secondaryActionIntent")
                }
                val eventKey = intent.getStringExtra("eventKey") ?: "adhoc:$type:$title"
                val event = IslandEvent(
                    type = type, title = title, text = text, icon = icon, colorStr = color,
                    pendingIntent = pendingIntent, mediaToken = mediaToken, id = eventKey,
                    persistent = intent.getBooleanExtra("persistent", false),
                    progress = intent.getIntExtra("progress", 0),
                    progressMax = intent.getIntExtra("progressMax", 0),
                    primaryActionIntent = primaryActionIntent,
                    primaryActionLabel = intent.getStringExtra("primaryActionLabel").orEmpty(),
                    secondaryActionIntent = secondaryActionIntent,
                    secondaryActionLabel = intent.getStringExtra("secondaryActionLabel").orEmpty()
                )
                handler.removeCallbacks(expandedCollapseRunnable)
                if (type != "MUSIC" && type != "BATTERY" &&
                    prefs.getBoolean("notification_edge_glow", true)
                ) {
                    notificationGlowColorState.value = event.color
                    notificationGlowVisibleState.value = true
                    handler.removeCallbacks(notificationGlowRunnable)
                    handler.postDelayed(notificationGlowRunnable, 1500L)
                }
                upsertEvent(event)
                if (type == "MUSIC") {
                    if (mediaToken != null) bindMediaController(mediaToken)
                    else {
                        val fallbackMedia = activeEventsState.value.firstOrNull { it.type == "MUSIC" && it.mediaToken != null }
                        if (fallbackMedia?.mediaToken != null) bindMediaController(fallbackMedia.mediaToken)
                        else clearMediaController()
                    }
                }
                islandModeState.value = IslandMode.EVENT_COMPACT
                if (event.persistent) handler.removeCallbacks(collapseRunnable)
                else {
                    val durationMs = prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15) * 1000L
                    scheduleCollapse(durationMs)
                }
            }
            else if (intent?.action == "com.novaisland.pro.REMOVE") {
                removeEvent(intent.getStringExtra("eventKey").orEmpty())
            }
            else if (intent?.action == "com.novaisland.pro.CLEAR") {
                activeEventsState.value = emptyList()
                clearMediaController()
                selectedEventIndexState.value = 0
                currentEventState.value = IslandEvent()
                islandModeState.value = IslandMode.IDLE
                handler.removeCallbacks(collapseRunnable)
                handler.removeCallbacks(expandedCollapseRunnable)
            }
        }
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { sharedPreferences, key ->
        when (key) {
            "width" -> islandWidthState.value = sharedPreferences.getInt("width", 77).dp
            "height" -> islandHeightState.value = sharedPreferences.getInt("height", 28).dp
            "island_color" -> islandBackgroundColorState.value = runCatching { Color(android.graphics.Color.parseColor(sharedPreferences.getString("island_color", "#000000") ?: "#000000")) }.getOrDefault(Color.Black)
            "island_opacity" -> islandBackgroundOpacityState.value = (sharedPreferences.getInt("island_opacity", 100).coerceIn(20, 100) / 100f)
            "gesture_navigation" -> gestureNavigationState.value = sharedPreferences.getBoolean("gesture_navigation", true)
            "long_press_gesture" -> longPressEnabledState.value = sharedPreferences.getBoolean("long_press_gesture", true)
            "swipe_collapse_gesture" -> swipeCollapseEnabledState.value = sharedPreferences.getBoolean("swipe_collapse_gesture", true)
            "show_media_artwork" -> showMediaArtworkState.value = sharedPreferences.getBoolean("show_media_artwork", true)
            "show_media_timeline" -> showMediaTimelineState.value = sharedPreferences.getBoolean("show_media_timeline", true)
            "show_call_actions" -> showCallActionsState.value = sharedPreferences.getBoolean("show_call_actions", true)
            "glass_effect" -> glassEffectState.value = sharedPreferences.getBoolean("glass_effect", true)
            "adaptive_colors" -> adaptiveColorsState.value = sharedPreferences.getBoolean("adaptive_colors", true)
            "notification_edge_glow" -> if (!sharedPreferences.getBoolean("notification_edge_glow", true)) {
                handler.removeCallbacks(notificationGlowRunnable)
                notificationGlowVisibleState.value = false
            }
            "max_live_activities" -> {
                val updated = activeEventsState.value.take(sharedPreferences.getInt("max_live_activities", 3).coerceIn(1, 3))
                activeEventsState.value = updated
                val boundToken = activeMediaController?.sessionToken
                if (boundToken != null && updated.none { it.mediaToken == boundToken }) {
                    val fallbackMedia = updated.firstOrNull { it.type == "MUSIC" && it.mediaToken != null }
                    if (fallbackMedia?.mediaToken != null) bindMediaController(fallbackMedia.mediaToken)
                    else clearMediaController()
                }
                if (updated.none { it.id == currentEventState.value.id }) {
                    selectedEventIndexState.value = 0
                    currentEventState.value = updated.firstOrNull() ?: IslandEvent()
                    islandModeState.value = if (updated.isEmpty()) IslandMode.IDLE else IslandMode.EVENT_COMPACT
                }
            }
            "auto_dismiss" -> if (!sharedPreferences.getBoolean("auto_dismiss", true)) handler.removeCallbacks(collapseRunnable)
            "pos_x" -> {
                if (::params.isInitialized && ::composeView.isInitialized && overlayAdded) {
                    params.x = sharedPreferences.getInt("pos_x", 0)
                    runCatching { windowManager.updateViewLayout(composeView, params) }
                }
            }
            "pos_y" -> {
                if (::params.isInitialized && ::composeView.isInitialized && overlayAdded) {
                    params.y = sharedPreferences.getInt("pos_y", 28)
                    runCatching { windowManager.updateViewLayout(composeView, params) }
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (overlayAdded) return
        prefs = getSharedPreferences("nova_prefs", Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        
        lifecycleOwner.onCreate()
        lifecycleOwner.onStart()
        lifecycleOwner.onResume()

        islandWidthState.value = prefs.getInt("width", 77).dp
        islandHeightState.value = prefs.getInt("height", 28).dp
        islandBackgroundColorState.value = runCatching { Color(android.graphics.Color.parseColor(prefs.getString("island_color", "#000000") ?: "#000000")) }.getOrDefault(Color.Black)
        islandBackgroundOpacityState.value = prefs.getInt("island_opacity", 100).coerceIn(20, 100) / 100f
        gestureNavigationState.value = prefs.getBoolean("gesture_navigation", true)
        longPressEnabledState.value = prefs.getBoolean("long_press_gesture", true)
        swipeCollapseEnabledState.value = prefs.getBoolean("swipe_collapse_gesture", true)
        showMediaArtworkState.value = prefs.getBoolean("show_media_artwork", true)
        showMediaTimelineState.value = prefs.getBoolean("show_media_timeline", true)
        showCallActionsState.value = prefs.getBoolean("show_call_actions", true)
        glassEffectState.value = prefs.getBoolean("glass_effect", true)
        adaptiveColorsState.value = prefs.getBoolean("adaptive_colors", true)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        val filter = IntentFilter().apply { 
            addAction("com.novaisland.pro.EVENT")
            addAction("com.novaisland.pro.REMOVE")
            addAction("com.novaisland.pro.CLEAR")
        }
        // These events are sent only by this app's notification listener and UI.
        // Keep the dynamic receiver private to the app to prevent forged island events.
        androidx.core.content.ContextCompat.registerReceiver(
            this,
            eventReceiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        eventReceiverRegistered = true
        registerReceiver(batteryReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        })
        batteryReceiverRegistered = true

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
            x = prefs.getInt("pos_x", 0)
            y = prefs.getInt("pos_y", 28)
        }

        composeView.setContent {
            val context = LocalContext.current
            val handleIdleClick = {
                if (currentEventState.value.title.isEmpty() || currentEventState.value.text.isEmpty()) {
                    currentEventState.value = IslandEvent("MSG", "NOVA System", "Aucune nouvelle notification", "📫", "#FFFFFF", null)
                }
                islandModeState.value = IslandMode.EVENT_EXPANDED
                scheduleExpandedCollapse(7000L)
            }
            NovaIslandContent(
                mode = islandModeState.value, 
                event = currentEventState.value,
                eventCount = activeEventsState.value.size,
                selectedEventIndex = selectedEventIndexState.value,
                onNextEvent = { selectEvent(1) },
                onPreviousEvent = { selectEvent(-1) },
                baseWidth = islandWidthState.value, 
                baseHeight = islandHeightState.value,
                backgroundColor = islandBackgroundColorState.value,
                backgroundOpacity = islandBackgroundOpacityState.value,
                gestureNavigationEnabled = gestureNavigationState.value,
                longPressEnabled = longPressEnabledState.value,
                swipeCollapseEnabled = swipeCollapseEnabledState.value,
                showMediaArtwork = showMediaArtworkState.value,
                showMediaTimeline = showMediaTimelineState.value,
                showCallActions = showCallActionsState.value,
                glassEffect = glassEffectState.value,
                adaptiveColors = adaptiveColorsState.value,
                notificationGlowVisible = notificationGlowVisibleState.value,
                notificationGlowColor = notificationGlowColorState.value,
                onIdleClick = handleIdleClick,
                onExpandClick = { expandCurrentEvent() },
                onLongPress = {
                    if (islandModeState.value == IslandMode.EVENT_EXPANDED) collapseToCompact()
                    else if (islandModeState.value == IslandMode.EVENT_COMPACT) expandCurrentEvent()
                    else handleIdleClick()
                },
                onSwipeDown = { collapseToCompact() },
                onOpenAppClick = {
                    try { 
                        currentEventState.value.pendingIntent?.send()
                    } catch (e: Exception) {}
                    islandModeState.value = IslandMode.IDLE
                    handler.removeCallbacks(collapseRunnable)
                    handler.removeCallbacks(expandedCollapseRunnable)
                },
                onMediaAction = { action ->
                    val controller = activeMediaController
                    if (controller != null) runCatching {
                        when (action) {
                            "previous" -> controller.transportControls.skipToPrevious()
                            "next" -> controller.transportControls.skipToNext()
                            "toggle" -> {
                                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                                    controller.transportControls.pause()
                                } else {
                                    controller.transportControls.play()
                                }
                            }
                        }
                    }
                },
                onMediaSeek = { positionMs ->
                    runCatching { activeMediaController?.transportControls?.seekTo(positionMs) }
                },
                onNotificationAction = { actionIntent ->
                    runCatching { actionIntent.send() }
                    scheduleExpandedCollapse(1800L)
                },
                onSettingsClick = {
                    islandModeState.value = IslandMode.IDLE
                    handler.removeCallbacks(collapseRunnable)
                    handler.removeCallbacks(expandedCollapseRunnable)
                    val intent = Intent(context, MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP) }
                    context.startActivity(intent)
                }
            )
        }
        windowManager.addView(composeView, params)
        overlayAdded = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (eventReceiverRegistered) {
            runCatching { unregisterReceiver(eventReceiver) }
            eventReceiverRegistered = false
        }
        if (batteryReceiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            batteryReceiverRegistered = false
        }
        if (::prefs.isInitialized) {
            prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        }
        clearMediaController()
        if (::composeView.isInitialized && overlayAdded && ::windowManager.isInitialized) {
            runCatching { windowManager.removeView(composeView) }
            overlayAdded = false
        }
        lifecycleOwner.onDestroy()
        super.onDestroy()
    }
}

private fun formatMediaTime(timeMs: Long): String {
    val totalSeconds = (timeMs.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

@Composable
fun NovaIslandContent(
    mode: IslandMode, 
    event: IslandEvent,
    eventCount: Int,
    selectedEventIndex: Int,
    onNextEvent: () -> Unit,
    onPreviousEvent: () -> Unit,
    baseWidth: Dp, 
    baseHeight: Dp,
    backgroundColor: Color,
    backgroundOpacity: Float,
    gestureNavigationEnabled: Boolean,
    longPressEnabled: Boolean,
    swipeCollapseEnabled: Boolean,
    showMediaArtwork: Boolean,
    showMediaTimeline: Boolean,
    showCallActions: Boolean,
    glassEffect: Boolean,
    adaptiveColors: Boolean,
    notificationGlowVisible: Boolean,
    notificationGlowColor: Color,
    onIdleClick: () -> Unit,
    onExpandClick: () -> Unit,
    onLongPress: () -> Unit,
    onSwipeDown: () -> Unit,
    onOpenAppClick: () -> Unit,
    onMediaAction: (String) -> Unit,
    onMediaSeek: (Long) -> Unit,
    onNotificationAction: (PendingIntent) -> Unit,
    onSettingsClick: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    
    // Keep the island available in both orientations. In narrow split-screen
    // layouts, cap event widths to the available display width.
    val availableWidth = (configuration.screenWidthDp - 24).coerceAtLeast(180).dp
    val expandedWidth = when (event.type) {
        "MUSIC" -> 330.dp
        "CALL", "NAVIGATION" -> 316.dp
        else -> if (event.progressMax > 0) 324.dp else 300.dp
    }
    val expandedHeight = when {
        event.type == "MUSIC" -> 184.dp
        event.progressMax > 0 -> 172.dp
        event.type == "CALL" -> 168.dp
        else -> 156.dp
    }
    val targetWidth = when (mode) {
        IslandMode.IDLE -> baseWidth
        IslandMode.EVENT_COMPACT -> minOf(if (event.type == "BATTERY") 180.dp else 280.dp, availableWidth)
        IslandMode.EVENT_EXPANDED -> minOf(if (isLandscape) 300.dp else expandedWidth, availableWidth)
    }
    val targetHeight = when (mode) {
        IslandMode.IDLE -> baseHeight
        IslandMode.EVENT_COMPACT -> baseHeight
        IslandMode.EVENT_EXPANDED -> if (isLandscape) minOf(expandedHeight, 148.dp) else expandedHeight
    }

    val animatedWidth by animateDpAsState(targetValue = targetWidth, animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f), label = "island-width")
    val animatedHeight by animateDpAsState(targetValue = targetHeight, animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f), label = "island-height")
    val cornerRadius by animateDpAsState(targetValue = if (mode == IslandMode.EVENT_EXPANDED) 28.dp else (baseHeight / 2f), animationSpec = spring(dampingRatio = 0.82f, stiffness = 500f), label = "island-corners")
    val alpha by animateFloatAsState(targetValue = 1f, animationSpec = tween(220), label = "island-alpha")
    val islandShape = RoundedCornerShape(cornerRadius)
    val secondaryTextColor = if (backgroundColor.luminance() > 0.52f) Color.DarkGray else Color.LightGray
    val adaptiveEventColor = if (adaptiveColors && backgroundColor.luminance() > 0.52f && event.color.luminance() > 0.62f) {
        Color(0xFF1565C0)
    } else event.color
    val glassGradient = Brush.verticalGradient(
        listOf(
            backgroundColor.copy(alpha = backgroundOpacity),
            backgroundColor.copy(alpha = (backgroundOpacity * 0.86f).coerceIn(0.2f, 1f))
        )
    )
    val accentBorder = Brush.linearGradient(
        listOf(
            adaptiveEventColor.copy(alpha = 0.62f),
            Color.White.copy(alpha = 0.12f),
            adaptiveEventColor.copy(alpha = 0.24f)
        )
    )

    Box(
        modifier = Modifier
            .size(animatedWidth, animatedHeight) 
            .alpha(alpha)
            .pointerInput(eventCount, selectedEventIndex, gestureNavigationEnabled) {
                if (gestureNavigationEnabled) {
                    var dragDistance = 0f
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            dragDistance += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (dragDistance <= -48f) onNextEvent()
                            else if (dragDistance >= 48f) onPreviousEvent()
                        }
                    )
                }
            }
            .pointerInput(mode, swipeCollapseEnabled) {
                if (swipeCollapseEnabled) {
                    var dragDistance = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            dragDistance += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            if (dragDistance >= 48f && mode == IslandMode.EVENT_EXPANDED) onSwipeDown()
                        }
                    )
                }
            }
            .pointerInput(mode, longPressEnabled) {
                detectTapGestures(
                    onTap = {
                        when (mode) {
                            IslandMode.IDLE -> onIdleClick()
                            IslandMode.EVENT_COMPACT -> onExpandClick()
                            IslandMode.EVENT_EXPANDED -> onOpenAppClick()
                        }
                    },
                    onLongPress = { if (longPressEnabled) onLongPress() }
                )
            }
            .then(
                if (glassEffect) {
                    Modifier.shadow(16.dp, islandShape, clip = false)
                        .background(glassGradient, islandShape)
                        .border(1.dp, accentBorder, islandShape)
                } else {
                    Modifier.background(backgroundColor.copy(alpha = backgroundOpacity), islandShape)
                }
            )
    ) {
        // COMPACT MODE
        androidx.compose.animation.AnimatedVisibility(
            visible = mode == IslandMode.EVENT_COMPACT, 
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(200)), exit = fadeOut(tween(200))
        ) {
            Row(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    if (event.type == "MUSIC" && showMediaArtwork && event.artwork != null) {
                        Image(
                            bitmap = event.artwork.asImageBitmap(),
                            contentDescription = "Album artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Text(event.icon, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = event.title, color = adaptiveEventColor, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                if(event.type == "MUSIC") AudioVisualizer(color = event.color)
                else if (event.type == "BATTERY") Text(text = event.text, color = event.color, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                else Text(text = event.text, color = secondaryTextColor, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                if (eventCount > 1) {
                    Text(
                        text = "${selectedEventIndex + 1}/$eventCount",
                        color = Color.Gray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }

        // EXPANDED MODE
        androidx.compose.animation.AnimatedVisibility(
            visible = mode == IslandMode.EVENT_EXPANDED, 
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(300, delayMillis = 150)), exit = fadeOut(tween(150))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.weight(1f)) {
                        if (showMediaArtwork && event.type == "MUSIC" && event.artwork != null) {
                            Image(
                                bitmap = event.artwork.asImageBitmap(),
                                contentDescription = "Album artwork",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Text(event.icon, fontSize = 28.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = event.title, color = adaptiveEventColor, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Spacer(modifier = Modifier.height(4.dp))
                            val detailText = if (event.type == "MUSIC") {
                                listOf(event.artist, event.album).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { event.text }
                            } else event.text
                            Text(text = detailText, color = secondaryTextColor, fontSize = 14.sp, maxLines = 2, lineHeight = 18.sp)
                        }
                    }
                    IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp).background(Color.DarkGray.copy(alpha = 0.4f), CircleShape)) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                
                if (event.progressMax > 0) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = (event.progress.toFloat() / event.progressMax.toFloat()).coerceIn(0f, 1f),
                        modifier = Modifier.fillMaxWidth(),
                        color = adaptiveEventColor
                    )
                }

                if(event.type == "MUSIC") {
                    val hasMediaSession = event.mediaToken != null
                    if (showMediaTimeline && event.durationMs > 0L) {
                        var seekValue by remember(event.id) {
                            mutableStateOf((event.positionMs.toFloat() / event.durationMs.toFloat()).coerceIn(0f, 1f))
                        }
                        var isSeeking by remember(event.id) { mutableStateOf(false) }
                        var pendingSeekPosition by remember(event.id) { mutableStateOf<Long?>(null) }
                        LaunchedEffect(event.positionMs, event.durationMs, isSeeking) {
                            val pending = pendingSeekPosition
                            if (!isSeeking && (pending == null || kotlin.math.abs(event.positionMs - pending) < 2500L)) {
                                pendingSeekPosition = null
                                seekValue = (event.positionMs.toFloat() / event.durationMs.toFloat()).coerceIn(0f, 1f)
                            }
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = seekValue,
                                onValueChange = { seekValue = it; isSeeking = true },
                                onValueChangeFinished = {
                                    val targetPosition = (seekValue * event.durationMs).toLong()
                                    pendingSeekPosition = targetPosition
                                    onMediaSeek(targetPosition)
                                    isSeeking = false
                                },
                                enabled = hasMediaSession,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatMediaTime(event.positionMs), color = Color.Gray, fontSize = 10.sp)
                                Text(formatMediaTime(event.durationMs), color = Color.Gray, fontSize = 10.sp)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onMediaAction("previous") }, enabled = hasMediaSession) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = if (hasMediaSession) Color.White else Color.Gray, modifier = Modifier.size(32.dp))
                        }
                        IconButton(onClick = { onMediaAction("toggle") }, enabled = hasMediaSession) {
                            Icon(
                                if (event.isPlaying) Icons.Rounded.PauseCircleFilled else Icons.Rounded.PlayCircleFilled,
                                contentDescription = if (event.isPlaying) "Pause playback" else "Resume playback",
                                tint = if (hasMediaSession) adaptiveEventColor else Color.Gray,
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        IconButton(onClick = { onMediaAction("next") }, enabled = hasMediaSession) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = if (hasMediaSession) Color.White else Color.Gray, modifier = Modifier.size(32.dp))
                        }
                    }
                } else if (showCallActions && event.type == "CALL" &&
                    (event.primaryActionIntent != null || event.secondaryActionIntent != null)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        event.secondaryActionIntent?.let { action ->
                            Button(
                                onClick = { onNotificationAction(action) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
                            ) {
                                Text(event.secondaryActionLabel.ifBlank { "Decline" }, color = Color.White, maxLines = 1)
                            }
                        }
                        event.primaryActionIntent?.let { action ->
                            Button(
                                onClick = { onNotificationAction(action) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                            ) {
                                Text(event.primaryActionLabel.ifBlank { "Answer" }, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                } else if (showCallActions && event.type == "NAVIGATION" && event.primaryActionIntent != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = { onNotificationAction(event.primaryActionIntent) },
                            colors = ButtonDefaults.buttonColors(containerColor = event.color)
                        ) {
                            Text(event.primaryActionLabel.ifBlank { "Navigation action" }, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.weight(1f))
                        Button(onClick = onOpenAppClick, colors = ButtonDefaults.buttonColors(containerColor = event.color)) {
                            Text("Ouvrir", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        androidx.compose.animation.AnimatedVisibility(
            visible = notificationGlowVisible,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp),
            enter = fadeIn(tween(140)) + expandHorizontally(tween(180)),
            exit = fadeOut(tween(500)) + shrinkHorizontally(tween(420))
        ) {
            Box(
                modifier = Modifier
                    .width(animatedWidth * 0.42f)
                    .height(3.dp)
                    .shadow(10.dp, CircleShape)
                    .background(notificationGlowColor, CircleShape)
            )
        }
    }
}
