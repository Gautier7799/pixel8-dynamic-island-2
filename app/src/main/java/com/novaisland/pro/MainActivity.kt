package com.novaisland.pro

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.PowerManager
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = getSharedPreferences("nova_prefs", Context.MODE_PRIVATE)
        
        setContent { 
            MaterialTheme(
                colorScheme = lightColorScheme(
                    background = Color(0xFFF7F8FA),
                    surface = Color.White,
                    primary = Color(0xFF2196F3),
                    onBackground = Color(0xFF1E1E1E)
                )
            ) { 
                MainScreen(prefs) 
            }
        }
    }
}

fun isAccessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
    val enabledServices = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    val colonSplitter = TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServices)
    while (colonSplitter.hasNext()) {
        val componentName = colonSplitter.next()
        if (componentName.equals(ComponentName(context, service).flattenToString(), ignoreCase = true)) return true
    }
    return false
}

@Composable
fun MainScreen(prefs: SharedPreferences) {
    var selectedTab by remember { mutableStateOf(0) }
    val context = LocalContext.current
    
    val isEnabled = remember { mutableStateOf(isAccessibilityServiceEnabled(context, NovaIslandService::class.java)) }
    val isNotificationEnabled = remember { mutableStateOf(Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true) }
    
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isEnabled.value = isAccessibilityServiceEnabled(context, NovaIslandService::class.java)
                isNotificationEnabled.value = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                )?.split(':')?.any { component ->
                    component.equals(
                        ComponentName(context, NovaNotificationListener::class.java).flattenToString(),
                        ignoreCase = true
                    )
                } == true
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val isBatterySaverOn = powerManager.isPowerSaveMode

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Rounded.FlashOn, null) }, label = { Text("Studio") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary, unselectedIconColor = Color.Gray, indicatorColor = Color.Transparent))
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Rounded.Tune, null) }, label = { Text("Notch & Layout") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary, unselectedIconColor = Color.Gray, indicatorColor = Color.Transparent))
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Rounded.Settings, null) }, label = { Text("Settings") }, colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary, unselectedIconColor = Color.Gray, indicatorColor = Color.Transparent))
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // Top Header
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp).padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).background(Color(0xFFE8EAF6), CircleShape), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.size(30.dp).background(Color.Black, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(modifier = Modifier.size(4.dp).background(Color.White, CircleShape))
                            Box(modifier = Modifier.size(4.dp).background(Color(0xFF4CAF50), CircleShape))
                        }
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("NOVA ISLAND", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Floating Dynamic Overlay", fontSize = 13.sp, color = Color.Gray)
                }
                Surface(color = if(isEnabled.value && isNotificationEnabled.value) Color(0xFFE8F5E9) else Color(0xFFFFF3E0), shape = RoundedCornerShape(16.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).background(if(isEnabled.value && isNotificationEnabled.value) Color(0xFF4CAF50) else Color(0xFFFF9800), CircleShape))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if(isEnabled.value && isNotificationEnabled.value) "Running" else "Setup Needed", color = if(isEnabled.value && isNotificationEnabled.value) Color(0xFF2E7D32) else Color(0xFFEF6C00), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> StudioScreen(isEnabled.value, isNotificationEnabled.value, isBatterySaverOn)
                    1 -> LayoutScreen(prefs)
                    2 -> SettingsScreen(prefs, isEnabled.value, isNotificationEnabled.value)
                }
            }
        }
    }
}

@Composable
fun StudioScreen(isEnabled: Boolean, isNotificationEnabled: Boolean, isBatterySaverOn: Boolean) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        
        // Master Switch Card
        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(48.dp).background(Color(0xFFE3F2FD), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.FlashOn, null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Smart Island", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Master Switch", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        Text(if(isEnabled && isNotificationEnabled) "Running perfectly" else "Required permissions missing", fontSize = 13.sp, color = Color.Gray, lineHeight = 16.sp)
                    }
                    Switch(checked = isEnabled && isNotificationEnabled, onCheckedChange = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary))
                }
                if(!isEnabled || !isNotificationEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(color = Color(0xFFFFF3E0), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.WarningAmber, null, tint = Color(0xFFEF6C00), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grant required permissions to enable ->", color = Color(0xFFEF6C00), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Dynamic Simulation Lab
        Text("Dynamic Simulation Lab", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
        Text("1-Tap test and simulate any dynamic island mode", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 16.dp))
        
        val simItems = listOf(
            Triple("Music Player", Icons.Rounded.MusicNote, Color(0xFFF48FB1)),
            Triple("Incoming Call", Icons.Rounded.Call, Color(0xFF81C784)),
            Triple("Notification", Icons.Rounded.Notifications, Color(0xFF64B5F6)),
            Triple("Battery Charge", Icons.Rounded.BatteryChargingFull, Color(0xFF81C784)),
            Triple("Live Activity", Icons.Rounded.Navigation, Color(0xFFBA68C8)),
            Triple("Turn Navigation", Icons.Rounded.Explore, Color(0xFF4DB6AC)),
            Triple("File Transfer", Icons.Rounded.Download, Color(0xFF4DD0E1)),
            Triple("Hotspot Share", Icons.Rounded.WifiTethering, Color(0xFFFFB74D))
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in simItems.indices step 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    SimButton(simItems[i], modifier = Modifier.weight(1f))
                    if(i+1 < simItems.size) SimButton(simItems[i+1], modifier = Modifier.weight(1f)) else Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = { context.sendBroadcast(Intent("com.novaisland.pro.CLEAR").setPackage(context.packageName)) }, 
            modifier = Modifier.fillMaxWidth().height(52.dp), 
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)), 
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFCDD2)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(20.dp)); Spacer(modifier = Modifier.width(8.dp))
            Text("Clear All Test Notifications", fontWeight = FontWeight.Bold)
        }

        // System Diagnostics
        Spacer(modifier = Modifier.height(32.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).background(Color(0xFFE3F2FD), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary) }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("System Diagnostics", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text("Hardware permissions & background health", fontSize = 13.sp, color = Color.Gray)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            DiagChip("Accessibility", isEnabled, Modifier.weight(1f))
            DiagChip("Notification", isNotificationEnabled, Modifier.weight(1f))
            DiagChip("Battery Saver", !isBatterySaverOn, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun SimButton(item: Triple<String, ImageVector, Color>, modifier: Modifier) {
    val context = LocalContext.current
    Card(modifier = modifier.height(64.dp).clickable {
        val i = Intent("com.novaisland.pro.EVENT").setPackage(context.packageName)
        when(item.first) {
            "Music Player" -> { i.putExtra("type", "MUSIC"); i.putExtra("title", "Starboy"); i.putExtra("text", "The Weeknd"); i.putExtra("icon", "🎵"); i.putExtra("color", "#FF4081") }
            "Incoming Call" -> { i.putExtra("type", "CALL"); i.putExtra("title", "Incoming Call"); i.putExtra("text", "Mom Calling..."); i.putExtra("icon", "📞"); i.putExtra("color", "#4CAF50") }
            "Battery Charge" -> { i.putExtra("type", "BATTERY"); i.putExtra("title", "Charging"); i.putExtra("text", "85%"); i.putExtra("icon", "⚡"); i.putExtra("color", "#4CAF50") }
            "Live Activity" -> { i.putExtra("type", "LIVE"); i.putExtra("title", "Live Activity"); i.putExtra("text", "Uber arriving in 2 min"); i.putExtra("icon", "🚗"); i.putExtra("color", "#9C27B0") }
            "Turn Navigation" -> { i.putExtra("type", "NAVIGATION"); i.putExtra("title", "Navigation"); i.putExtra("text", "Turn right in 500m"); i.putExtra("icon", "🧭"); i.putExtra("color", "#009688") }
            "File Transfer" -> { i.putExtra("type", "LIVE"); i.putExtra("title", "Downloading..."); i.putExtra("text", "File.zip - 45%"); i.putExtra("icon", "⬇️"); i.putExtra("color", "#00BCD4") }
            "Hotspot Share" -> { i.putExtra("type", "MSG"); i.putExtra("title", "Personal Hotspot"); i.putExtra("text", "1 Device Connected"); i.putExtra("icon", "🔗"); i.putExtra("color", "#FF9800") }
            else -> { i.putExtra("type", "MSG"); i.putExtra("title", "Notification"); i.putExtra("text", "New message received"); i.putExtra("icon", "💬"); i.putExtra("color", "#2196F3") }
        }
        val eventType = i.getStringExtra("type") ?: "MSG"
        i.putExtra("eventKey", "demo:${item.first}")
        i.putExtra("persistent", eventType in listOf("MUSIC", "CALL", "LIVE", "NAVIGATION"))
        context.sendBroadcast(i)
    }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).background(item.third.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) { Icon(item.second, null, tint = item.third, modifier = Modifier.size(20.dp)) }
            Spacer(modifier = Modifier.width(12.dp))
            Text(item.first, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun DiagChip(title: String, active: Boolean, modifier: Modifier) {
    val color = if(active) Color(0xFF4CAF50) else Color(0xFFFF9800)
    Surface(color = color.copy(alpha = 0.1f), shape = RoundedCornerShape(12.dp), border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f)), modifier = modifier.height(64.dp)) {
        Column(modifier = Modifier.padding(8.dp).fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text(title, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).background(color, CircleShape)); Spacer(modifier = Modifier.width(6.dp))
                Text(if(active) "Healthy" else "Needed", color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun LayoutScreen(prefs: SharedPreferences) {
    var width by remember { mutableStateOf(prefs.getInt("width", 77).toFloat()) }
    var height by remember { mutableStateOf(prefs.getInt("height", 28).toFloat()) }
    var posX by remember { mutableStateOf(prefs.getInt("pos_x", 0).toFloat()) }
    var posY by remember { mutableStateOf(prefs.getInt("pos_y", 28).toFloat()) }

    fun applyPreset(w: Float, h: Float, x: Float, y: Float) {
        width = w; height = h; posX = x; posY = y
        prefs.edit().putInt("width", w.toInt()).putInt("height", h.toInt()).putInt("pos_x", x.toInt()).putInt("pos_y", y.toInt()).apply()
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text("Quick Layout Presets", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text("Instant 1-tap positioning calibrated to your device", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 20.dp))

        val presets = listOf(
            Triple("Center Hole", "Centered punch hole camera", Icons.Rounded.CenterFocusWeak) to { applyPreset(80f, 28f, 0f, 28f) },
            Triple("Wide Island", "Spacious expanded layout", Icons.Rounded.SettingsOverscan) to { applyPreset(160f, 32f, 0f, 28f) },
            Triple("Left Corner", "Left-aligned punch hole", Icons.Rounded.AlignHorizontalLeft) to { applyPreset(80f, 28f, -100f, 28f) },
            Triple("Right Corner", "Right-aligned camera hole", Icons.Rounded.AlignHorizontalRight) to { applyPreset(80f, 28f, 100f, 28f) },
            Triple("Compact Pill", "Minimal discreet footprint", Icons.Rounded.Minimize) to { applyPreset(60f, 24f, 0f, 28f) }
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            for (i in presets.indices step 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    PresetCard(presets[i], modifier = Modifier.weight(1f))
                    if(i+1 < presets.size) PresetCard(presets[i+1], modifier = Modifier.weight(1f)) else Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Advanced Tuning Studio", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 16.dp))
        
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                SliderControl("X Position (Left/Right)", posX, -200f, 200f) { posX = it; prefs.edit().putInt("pos_x", it.toInt()).apply() }
                SliderControl("Y Position (Up/Down)", posY, -200f, 200f) { posY = it; prefs.edit().putInt("pos_y", it.toInt()).apply() }
                SliderControl("Island Width", width, 30f, 300f) { width = it; prefs.edit().putInt("width", it.toInt()).apply() }
                SliderControl("Island Height", height, 10f, 100f) { height = it; prefs.edit().putInt("height", it.toInt()).apply() }
            }
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun PresetCard(item: Pair<Triple<String, String, ImageVector>, () -> Unit>, modifier: Modifier) {
    Card(modifier = modifier.height(130.dp).clickable { item.second() }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(modifier = Modifier.size(40.dp).background(Color(0xFFE8EAF6), CircleShape), contentAlignment = Alignment.Center) { Icon(item.first.third, null, tint = Color(0xFF3F51B5)) }
            Spacer(modifier = Modifier.height(12.dp))
            Text(item.first.first, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(item.first.second, fontSize = 12.sp, color = Color.Gray, lineHeight = 14.sp)
        }
    }
}

@Composable
fun SliderControl(label: String, value: Float, min: Float, max: Float, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text(value.toInt().toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
        Slider(value = value, onValueChange = onValueChange, valueRange = min..max, colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary))
    }
}

@Composable
fun SettingsScreen(prefs: SharedPreferences, isEnabled: Boolean, isNotificationEnabled: Boolean) {
    val context = LocalContext.current
    var islandOpacity by remember { mutableStateOf(prefs.getInt("island_opacity", 100).coerceIn(20, 100).toFloat()) }
    var islandColor by remember { mutableStateOf(prefs.getString("island_color", "#000000") ?: "#000000") }
    var autoDismiss by remember { mutableStateOf(prefs.getBoolean("auto_dismiss", true)) }
    var eventDuration by remember { mutableStateOf(prefs.getInt("event_duration_seconds", 5).coerceIn(3, 15).toFloat()) }
    var maxLiveActivities by remember { mutableStateOf(prefs.getInt("max_live_activities", 3).coerceIn(1, 3).toFloat()) }
    var gestureNavigation by remember { mutableStateOf(prefs.getBoolean("gesture_navigation", true)) }
    var longPressGesture by remember { mutableStateOf(prefs.getBoolean("long_press_gesture", true)) }
    var swipeCollapseGesture by remember { mutableStateOf(prefs.getBoolean("swipe_collapse_gesture", true)) }
    var showMediaArtwork by remember { mutableStateOf(prefs.getBoolean("show_media_artwork", true)) }
    var showMediaTimeline by remember { mutableStateOf(prefs.getBoolean("show_media_timeline", true)) }
    var showCallActions by remember { mutableStateOf(prefs.getBoolean("show_call_actions", true)) }
    var glassEffect by remember { mutableStateOf(prefs.getBoolean("glass_effect", true)) }
    var adaptiveColors by remember { mutableStateOf(prefs.getBoolean("adaptive_colors", true)) }
    var notificationEdgeGlow by remember { mutableStateOf(prefs.getBoolean("notification_edge_glow", true)) }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text("Settings & Preferences", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        Text("Configure island behaviors, colors, gesture access", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(bottom = 24.dp))

        Text("Permissions & Access", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        SettingCard(Icons.Rounded.Notifications, Color(0xFF64B5F6), "Notification Access", "Choose which apps can send notifications to NOVA", if (isNotificationEnabled) "Enabled" else "Enable access", !isNotificationEnabled) { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Behavior & Timing", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatically dismiss events", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Hide the island after the selected duration", color = Color.Gray, fontSize = 12.sp)
                    }
                    Switch(checked = autoDismiss, onCheckedChange = { enabled -> autoDismiss = enabled; prefs.edit().putBoolean("auto_dismiss", enabled).apply() })
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Compact event duration", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${eventDuration.toInt()} sec", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Slider(value = eventDuration, onValueChange = { seconds -> eventDuration = seconds; prefs.edit().putInt("event_duration_seconds", seconds.toInt()).apply() }, valueRange = 3f..15f, steps = 11, enabled = autoDismiss)
                Text("Expanded cards keep their longer viewing time. Turn off auto-dismiss to keep events visible until replaced or cleared.", color = Color.Gray, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Interactions & Live Activities", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                SettingToggle("Swipe between activities", "Swipe left or right to switch up to three live events", gestureNavigation) {
                    gestureNavigation = it
                    prefs.edit().putBoolean("gesture_navigation", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Long-press interaction", "Hold the island to expand or collapse it", longPressGesture) {
                    longPressGesture = it
                    prefs.edit().putBoolean("long_press_gesture", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Swipe down to collapse", "Return an expanded activity to compact mode", swipeCollapseGesture) {
                    swipeCollapseGesture = it
                    prefs.edit().putBoolean("swipe_collapse_gesture", it).apply()
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Maximum simultaneous activities", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(maxLiveActivities.toInt().toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = maxLiveActivities,
                    onValueChange = { value ->
                        maxLiveActivities = value
                        prefs.edit().putInt("max_live_activities", value.toInt().coerceIn(1, 3)).apply()
                    },
                    valueRange = 1f..3f,
                    steps = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Appearance & Controls", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(42.dp).background(Color(0xFFF3E5F5), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Palette, null, tint = Color(0xFFBA68C8)) }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Island Appearance", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Customize the island background", fontSize = 12.sp, color = Color.Gray)
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Background opacity", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("${islandOpacity.toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Slider(value = islandOpacity, onValueChange = { value -> islandOpacity = value; prefs.edit().putInt("island_opacity", value.toInt()).apply() }, valueRange = 20f..100f)
                Text("Background color", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
                val islandColors = listOf("#000000", "#171923", "#102A43", "#263238", "#3A1C40")
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    islandColors.forEach { hex ->
                        val swatch = Color(android.graphics.Color.parseColor(hex))
                        Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(swatch).clickable { islandColor = hex; prefs.edit().putString("island_color", hex).apply() }, contentAlignment = Alignment.Center) {
                            if (islandColor.equals(hex, ignoreCase = true)) Icon(Icons.Rounded.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text("Changes apply immediately to the floating island.", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("Dynamic Visual Engine", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                SettingToggle("Liquid Glass-inspired surface", "Enable translucent gradient, soft shadow and accent border", glassEffect) {
                    glassEffect = it
                    prefs.edit().putBoolean("glass_effect", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Adaptive app colors", "Adapt accent contrast to the selected island background", adaptiveColors) {
                    adaptiveColors = it
                    prefs.edit().putBoolean("adaptive_colors", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Notification edge glow", "Briefly illuminate the edge below the island using the sender app icon color", notificationEdgeGlow) {
                    notificationEdgeGlow = it
                    prefs.edit().putBoolean("notification_edge_glow", it).apply()
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Media & Notification Controls", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                SettingToggle("Album artwork", "Show cover art when the media session provides it", showMediaArtwork) {
                    showMediaArtwork = it
                    prefs.edit().putBoolean("show_media_artwork", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Playback timeline", "Show track progress and allow seeking", showMediaTimeline) {
                    showMediaTimeline = it
                    prefs.edit().putBoolean("show_media_timeline", it).apply()
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFECEFF1))
                SettingToggle("Call and navigation actions", "Show supported buttons supplied by notification apps", showCallActions) {
                    showCallActions = it
                    prefs.edit().putBoolean("show_call_actions", it).apply()
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("System & Core Services", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        
        SettingCard(Icons.Rounded.Security, Color(0xFF81C784), "Accessibility Service", "Required to display the floating island", if (isEnabled) "Enabled" else "Enable access", !isEnabled) { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("About & Community", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
        SettingCard(Icons.Rounded.Info, Color(0xFFF06292), "About NOVA ISLAND Pro", "Version 3.1.0 • Development build", "Development", null) { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))) }
        SettingCard(Icons.Rounded.People, Color(0xFFFFB74D), "Support & Feature Requests", "Open the project on GitHub", null, null) { context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Gautier7799/pixel8-dynamic-island-2"))) }

        Spacer(modifier = Modifier.height(32.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text("Made with ", color = Color.Gray, fontSize = 12.sp)
            Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFE53935), modifier = Modifier.size(14.dp))
            Text(" for Nova Island Pro", color = Color.Gray, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(48.dp))
    }
}

@Composable
fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(subtitle, color = Color.Gray, fontSize = 11.sp, lineHeight = 14.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SettingCard(icon: ImageVector, color: Color, title: String, subtitle: String, badgeText: String?, showRedDot: Boolean?, onClick: () -> Unit = {}) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable(enabled = badgeText != "Planned") { onClick() }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(48.dp).background(color.copy(alpha = 0.15f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = color) }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle, fontSize = 13.sp, color = Color.Gray, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
                if(badgeText != null) {
                    Surface(color = if(badgeText == "Action Required") Color(0xFFFFF3E0) else Color(0xFFE3F2FD), shape = RoundedCornerShape(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Text(badgeText, color = if(badgeText == "Action Required") Color(0xFFEF6C00) else MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            if(showRedDot == true) Box(modifier = Modifier.size(8.dp).background(Color(0xFFE53935), CircleShape))
            else if (badgeText != "Planned") Icon(Icons.Rounded.ChevronRight, null, tint = Color.LightGray)
        }
    }
}
