package com.novaisland.pro

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.novaisland.pro.BuildConfig
import com.novaisland.pro.data.AppFilter
import com.novaisland.pro.data.CapsuleStyle
import com.novaisland.pro.data.IslandSettings
import com.novaisland.pro.ui.ProDynamicIslandLogo
import com.novaisland.pro.data.IslandSettingsStore
import com.novaisland.pro.data.EventStyles
import com.novaisland.pro.data.IslandWidget
import com.novaisland.pro.data.EventDurations
import com.novaisland.pro.data.SystemEvent
import com.novaisland.pro.notifications.TestNotifier
import com.novaisland.pro.data.LoggedNotification
import com.novaisland.pro.data.NotificationLog
import com.novaisland.pro.ui.IslandGreen
import com.novaisland.pro.ui.NovaTheme
import com.novaisland.pro.ui.tr
import com.novaisland.pro.ui.supportsDynamicColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val prefs = IslandSettingsStore.prefs(this)

        setContent {
            val settings = remember { mutableStateOf(IslandSettingsStore.load(prefs)) }
            NovaTheme(dynamicColor = settings.value.dynamicColor) {
                MainScreen(prefs = prefs, settings = settings.value, onSettingsChanged = { updated ->
                    IslandSettingsStore.save(prefs, updated)
                    settings.value = updated
                })
            }
        }
    }
}

fun isAccessibilityServiceEnabled(context: Context, service: Class<*>): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val colonSplitter = TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServices)
    while (colonSplitter.hasNext()) {
        if (colonSplitter.next().equals(ComponentName(context, service).flattenToString(), ignoreCase = true)) {
            return true
        }
    }
    return false
}

private fun hasNotificationAccess(context: Context): Boolean =
    Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?.contains(context.packageName) == true

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

/** Small bitmap of our own launcher icon, used by the simulation lab. */
private fun appIconBitmap(context: Context): Bitmap {
    val drawable = context.applicationInfo.loadIcon(context.packageManager)
    val size = (context.resources.displayMetrics.density * 48).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    return bitmap
}

enum class SubScreen { NONE, APPEARANCE, BEHAVIORS, HISTORY, APPS, ABOUT, SEARCH }

@Composable
fun MainScreen(
    prefs: SharedPreferences,
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }

    var accessibilityOn by remember { mutableStateOf(isAccessibilityServiceEnabled(context, NovaIslandService::class.java)) }
    var notificationsOn by remember { mutableStateOf(hasNotificationAccess(context)) }
    var batteryOk by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    LaunchedEffect(subScreen, selectedTab) {
        accessibilityOn = isAccessibilityServiceEnabled(context, NovaIslandService::class.java)
        notificationsOn = hasNotificationAccess(context)
        batteryOk = isIgnoringBatteryOptimizations(context)
    }

    BackHandler(enabled = subScreen != SubScreen.NONE) { subScreen = SubScreen.NONE }

    val running = accessibilityOn && notificationsOn

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (subScreen == SubScreen.NONE) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.FlashOn, null) },
                        label = { Text(tr("Studio")) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Tune, null) },
                        label = { Text(tr("Forme")) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.Settings, null) },
                        label = { Text(tr("Réglages")) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            when (subScreen) {
                SubScreen.NONE -> {
                    Header(running = running)
                    Box(modifier = Modifier.weight(1f)) {
                        when (selectedTab) {
                            0 -> StudioScreen(accessibilityOn, notificationsOn, batteryOk, settings)
                            1 -> LayoutScreen(settings, onSettingsChanged)
                            else -> SettingsScreen(
                                accessibilityOn = accessibilityOn,
                                notificationsOn = notificationsOn,
                                batteryOk = batteryOk,
                                settings = settings,
                                onSettingsChanged = onSettingsChanged,
                                onOpen = { subScreen = it }
                            )
                        }
                    }
                }
                SubScreen.APPEARANCE -> SubHeader("Apparence", { subScreen = SubScreen.NONE }) {
                    AppearanceScreen(settings, onSettingsChanged)
                }
                SubScreen.BEHAVIORS -> SubHeader("Comportement", { subScreen = SubScreen.NONE }) {
                    BehaviorsScreen(settings, onSettingsChanged)
                }
                SubScreen.HISTORY -> SubHeader("Historique", { subScreen = SubScreen.NONE }) {
                    HistoryScreen(prefs)
                }
                SubScreen.APPS -> SubHeader("Applications", { subScreen = SubScreen.NONE }) {
                    AppsScreen(prefs)
                }
                SubScreen.ABOUT -> SubHeader("À propos", { subScreen = SubScreen.NONE }) {
                    AboutScreen()
                }
                SubScreen.SEARCH -> SubHeader("Recherche", { subScreen = SubScreen.NONE }) {
                    SearchScreen { subScreen = it }
                }
            }
        }
    }
}

@Composable
private fun Header(running: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(46.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(26.dp).background(Color.Black, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(modifier = Modifier.size(3.5.dp).background(Color.White, CircleShape))
                    Box(modifier = Modifier.size(3.5.dp).background(IslandGreen, CircleShape))
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(tr("NOVA ISLAND"), fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            Text(
                if (running) "Island actif" else "Configuration requise",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = if (running) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(7.dp).background(
                        if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        CircleShape
                    )
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (running) "En marche" else "À configurer",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (running) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun SubHeader(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour") }
        Text(tr(title), fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        content()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun StudioScreen(
    accessibilityOn: Boolean,
    notificationsOn: Boolean,
    batteryOk: Boolean,
    settings: IslandSettings
) {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Toast.makeText(context, tr("Autorisez les notifications pour lancer le test"), Toast.LENGTH_SHORT).show()
        }
    }

    /** Real notifications need both the listener access and, on 13+, the runtime permission. */
    fun runNotificationTest(send: (Context) -> Unit) {
        if (!notificationsOn) {
            Toast.makeText(context, tr("Activez l'accès aux notifications d'abord"), Toast.LENGTH_SHORT).show()
            return
        }
        val missingPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (missingPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        send(context)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FlashOn, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Smart Island"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (accessibilityOn && notificationsOn) "Toutes les permissions sont accordées"
                            else "Accordez les permissions pour démarrer",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = accessibilityOn && notificationsOn,
                        onCheckedChange = {
                            if (!accessibilityOn) {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            } else if (!notificationsOn) {
                                context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                            }
                        }
                    )
                }
                if (!accessibilityOn || !notificationsOn) {
                    Spacer(Modifier.height(14.dp))
                    PermissionRow("Service d'accessibilité", accessibilityOn) {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                    Spacer(Modifier.height(8.dp))
                    PermissionRow("Accès aux notifications", notificationsOn) {
                        context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(tr("Laboratoire de simulation"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(tr("Testez chaque mode de l'île en un geste"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = if (accessibilityOn) 14.dp else 4.dp)
        )
        if (!accessibilityOn) {
            Text(
                tr("Service d'accessibilité inactif : les tests ne s'afficheront pas"),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        } else if (!settings.enabled) {
            Text(
                tr("L'île est désactivée dans les réglages : activez-la pour voir les tests"),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        val icon = remember { appIconBitmap(context) }
        val simItems = listOf(
            SimItem("Musique", Icons.Rounded.MusicNote, "MUSIC", "Starboy", "The Weeknd", "🎵", "#FF4081"),
            SimItem("Appel", Icons.Rounded.Call, "CALL", "Appel entrant", "Maman", "📞", "#34C759"),
            SimItem("Message", Icons.Rounded.Notifications, "MSG", "Nouveau message", "Salut, tu es disponible ?", "💬", "#2196F3"),
            SimItem("Batterie", Icons.Rounded.BatteryChargingFull, "BATTERY", "En charge", "85%", "⚡", "#00E676"),
            SimItem("Navigation", Icons.Rounded.Explore, "NAV", "Navigation", "Tournez à droite dans 500 m", "🧭", "#0A84FF"),
            SimItem("Téléchargement", Icons.Rounded.Download, "MSG", "Téléchargement", "Fichier.zip — 45 %", "⬇️", "#00BCD4"),
            SimItem("Partage", Icons.Rounded.WifiTethering, "MSG", "Point d'accès", "1 appareil connecté", "🔗", "#FF9800"),
            SimItem("Activité", Icons.Rounded.Navigation, "MSG", "Livraison", "Arrivée dans 2 minutes", "🚗", "#9C27B0"),
            SimItem("Progression", Icons.Rounded.Download, "MSG", "Téléchargement", "archive.zip", "⬇️", "#4DD0E1", progress = 8),
            SimItem("Minuteur", Icons.Rounded.Timer, "MSG", "Minuteur", "Pâtes", "⏱️", "#FFB74D", timerSeconds = 300)
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            simItems.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        SimButton(item, icon, modifier = Modifier.weight(1f))
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(tr("Notifications réelles"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(tr("Une vraie notification système : le service la lit, l'île l'affiche"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LabButton(tr("Notification simple"), Modifier.fillMaxWidth()) {
                runNotificationTest { TestNotifier.sendPlain(it) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LabButton(tr("Boutons + réponse"), Modifier.weight(1f)) {
                    runNotificationTest { TestNotifier.sendWithActions(it) }
                }
                LabButton(tr("Progression"), Modifier.weight(1f)) {
                    runNotificationTest { TestNotifier.sendProgress(it) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LabButton(tr("Deux à la suite"), Modifier.weight(1f)) {
                    runNotificationTest { TestNotifier.sendPair(it) }
                }
                LabButton(tr("Appel en cours"), Modifier.weight(1f)) {
                    runNotificationTest { TestNotifier.sendOngoingCall(it) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LabButton(tr("Appel entrant"), Modifier.weight(1f)) {
                    runNotificationTest { TestNotifier.sendIncomingCall(it) }
                }
                LabButton(tr("Tout effacer"), Modifier.weight(1f)) {
                    TestNotifier.cancelAll(context)
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(tr("Événements système"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(tr("Aperçu de chaque état de l'appareil"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemEvent.values().toList().chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { event ->
                        LabButton("${event.icon}  ${event.label}", Modifier.weight(1f)) {
                            if (!IslandBus.isConnected) {
                                Toast.makeText(context, tr("Activez le service d'accessibilité pour voir l'île"), Toast.LENGTH_SHORT).show()
                            } else {
                                IslandBus.post(event.toEvent("85 %"))
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        OutlinedButton(
            onClick = { IslandBus.clear() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
        ) {
            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("Effacer l'île"), fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(28.dp))
        Text(tr("Diagnostic système"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(tr("Santé des permissions et de l'arrière-plan"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DiagChip("Accessibilité", accessibilityOn, Modifier.weight(1f))
            DiagChip("Notifications", notificationsOn, Modifier.weight(1f))
            DiagChip(
                "Batterie",
                batteryOk,
                Modifier.weight(1f),
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                        )
                    }
                }
            )
        }
        val diagnostics = IslandSettingsStore.diagnostics(context)
        val lastTs = diagnostics.getLong(IslandSettings.KEY_LAST_EVENT_TS, 0L)
        val lastType = diagnostics.getString(IslandSettings.KEY_LAST_EVENT_TYPE, null)
        val lastApp = diagnostics.getString(IslandSettings.KEY_LAST_EVENT_APP, null)
        Spacer(Modifier.height(12.dp))
        Text(
            if (lastTs == 0L) tr("Aucun événement reçu par l'île")
            else tr("Dernier événement reçu") + " : " +
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(lastTs)) +
                (lastType?.let { " • $it" } ?: "") +
                (lastApp?.let { " • $it" } ?: ""),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val lastReply = diagnostics.getString(IslandSettings.KEY_LAST_TEST_REPLY, null)
        if (lastReply != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                tr("Réponse reçue du test") + " : " + lastReply,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun LabButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Text(label, fontSize = 12.5.sp, maxLines = 1)
    }
}

data class SimItem(
    val label: String,
    val icon: ImageVector,
    val type: String,
    val title: String,
    val text: String,
    val emoji: String,
    val color: String,
    val progress: Int? = null,
    val timerSeconds: Int? = null
)

@Composable
fun SimButton(item: SimItem, appIcon: Bitmap, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Card(
        modifier = modifier.height(62.dp).clickable {
            if (!IslandBus.isConnected) {
                Toast.makeText(context, tr("Activez le service d'accessibilité pour voir l'île"), Toast.LENGTH_SHORT).show()
                return@clickable
            }
            IslandBus.post(
                IslandEvent(
                    type = item.type,
                    title = item.title,
                    text = item.text,
                    icon = item.emoji,
                    colorStr = item.color,
                    appLabel = item.label,
                    appIcon = appIcon,
                    progress = item.progress,
                    timerEnd = item.timerSeconds?.let { System.currentTimeMillis() + it * 1000L },
                    isCall = item.type == "CALL",
                    callStart = if (item.type == "CALL") System.currentTimeMillis() else null
                )
            )
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(34.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(item.icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Text(tr(item.label), fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 2)
        }
    }
}

@Composable
fun DiagChip(title: String, active: Boolean, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val container = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
    val onContainer = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
    Surface(
        color = container,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.height(62.dp).then(
            if (onClick != null) Modifier.clickable { onClick() } else Modifier
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(tr(title), color = onContainer, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(if (active) "OK" else "Requis", color = onContainer.copy(alpha = 0.8f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().clickable(enabled = !granted) { onClick() }
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (granted) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(tr(label), fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(
                if (granted) "Accordé" else "Ouvrir",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
fun LayoutScreen(settings: IslandSettings, onSettingsChanged: (IslandSettings) -> Unit) {
    var previewIndex by remember { mutableStateOf(0) }
    val previewEvents = remember {
        listOf(
            IslandEvent(
                type = "MSG", title = "Aperçu de l'île", text = tr("Message"),
                icon = "💬", colorStr = "#2196F3", appLabel = "NOVA"
            ),
            IslandEvent(
                type = "MEDIA", title = tr("Musique"), text = "Artiste",
                icon = "🎵", colorStr = "#9C27B0", appLabel = "Musique"
            ),
            IslandEvent(
                type = "CALL", title = tr("Appel entrant"), text = "Maman",
                icon = "📞", colorStr = "#4CAF50", appLabel = "Téléphone", isCall = true
            ),
            IslandEvent(
                type = "TIMER", title = tr("Minuteur"), text = tr("Minuteur"),
                icon = "⏱", colorStr = "#FF9800", appLabel = "Horloge",
                timerEnd = System.currentTimeMillis() + 192_000L
            )
        )
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(tr("Aperçu en direct"), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(tr("Le rendu exact de l'île sur votre écran"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Message", "Musique", "Appel", "Minuteur").forEachIndexed { index, label ->
                val selected = previewIndex == index
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.clickable { previewIndex = index }
                ) {
                    Text(
                        tr(label),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(190.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(modifier = Modifier.padding(top = 16.dp)) {
                NovaIslandContent(
                    mode = IslandMode.EVENT_COMPACT,
                    event = previewEvents[previewIndex],
                    settings = settings,
                    accent = MaterialTheme.colorScheme.primary,
                    cutoutDp = 12,
                    onDismiss = {},
                    onExpand = {},
                    onOpenApp = {},
                    onOpenSettings = {}
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(tr("Capsule"), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(tr("« iPhone » reproduit l'île de référence : 126 × 37, du cadran jusqu'à la LTE"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            CapsuleStyle.all.forEach { style ->
                FilterChip(
                    selected = settings.capsuleStyle == style,
                    onClick = { onSettingsChanged(settings.copy(capsuleStyle = style)) },
                    label = { Text(tr(CapsuleStyle.label(style)), fontSize = 11.5.sp, maxLines = 1) }
                )
            }
            FilterChip(
                selected = settings.capsuleStyle == CapsuleStyle.AUTO && settings.autoAlign,
                onClick = {
                    onSettingsChanged(
                        settings.copy(
                            capsuleStyle = CapsuleStyle.AUTO,
                            autoAlign = true,
                            posXDp = 0,
                            posYDp = 2
                        )
                    )
                },
                label = { Text("Pixel 8", fontSize = 11.5.sp, maxLines = 1) }
            )
        }

        Spacer(Modifier.height(24.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                SliderRow("Largeur", settings.widthDp.toFloat(), 60f, 300f) {
                    onSettingsChanged(
                        settings.copy(widthDp = it.toInt(), capsuleStyle = CapsuleStyle.CUSTOM)
                    )
                }
                SliderRow("Hauteur", settings.heightDp.toFloat(), 18f, 80f) {
                    onSettingsChanged(
                        settings.copy(heightDp = it.toInt(), capsuleStyle = CapsuleStyle.CUSTOM)
                    )
                }
                SliderRow("Rayon des coins", settings.cornerDp.toFloat(), 8f, 30f) {
                    onSettingsChanged(settings.copy(cornerDp = it.toInt()))
                }
                ToggleRow(
                    tr("Aligner sur le poinçon"),
                    tr("Pixel 8 : la capsule se centre sur le trou photo, au niveau de la barre d'état"),
                    settings.autoAlign
                ) { onSettingsChanged(settings.copy(autoAlign = it)) }
                if (!settings.autoAlign) {
                    SliderRow("Position X", settings.posXDp.toFloat(), -200f, 200f) {
                        onSettingsChanged(settings.copy(posXDp = it.toInt()))
                    }
                    SliderRow("Position Y", settings.posYDp.toFloat(), 0f, 160f) {
                        onSettingsChanged(settings.copy(posYDp = it.toInt()))
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun PresetChip(label: String, settings: IslandSettings, apply: (IslandSettings) -> Unit) {
    FilterChip(
        selected = false,
        onClick = { apply(settings) },
        label = { Text(tr(label), fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    )
}

@Composable
fun SettingsScreen(
    accessibilityOn: Boolean,
    notificationsOn: Boolean,
    batteryOk: Boolean,
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    onOpen: (SubScreen) -> Unit
) {
    val context = LocalContext.current
    val granted = listOf(accessibilityOn, notificationsOn, batteryOk).count { it }
    val active = accessibilityOn && notificationsOn

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProDynamicIslandLogo(modifier = Modifier.size(44.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(tr("Réglages"), fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                Text(
                    tr("Tout est stocké sur votre appareil"),
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        SearchBar(onClick = { onOpen(SubScreen.SEARCH) })

        Spacer(Modifier.height(20.dp))
        // The three permissions are rows here, not a single door into a system screen: a missing one
        // shows what it blocks and opens its own page.
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                CircleShape
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr(if (active) "L'île est active" else "L'île est en pause"),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "$granted / 3",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        tr(if (granted == 3) "Tout est accordé" else "Action requise"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (granted == 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
                GroupDivider(startDp = 18)
                PermissionItem(
                    Icons.Rounded.Accessibility,
                    "Service d'accessibilité",
                    "Lit l'état du système et dessine la capsule",
                    accessibilityOn
                ) { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                GroupDivider(startDp = 52)
                PermissionItem(
                    Icons.Rounded.NotificationsActive,
                    "Accès aux notifications",
                    "Nécessaire pour afficher un événement dans l'île",
                    notificationsOn
                ) {
                    context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                }
                GroupDivider(startDp = 52)
                PermissionItem(
                    Icons.Rounded.BatteryChargingFull,
                    "Optimisation de la batterie",
                    "Sans elle, Android peut arrêter la capsule",
                    batteryOk
                ) {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            }
        }

        // The iOS model in one card: a live activity is either allowed, shown on the lock screen,
        // allowed to leave a second bubble, or allowed to open itself.
        SettingsSection("Activités en direct") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ToggleRow(
                    "Activités en direct",
                    "Afficher les notifications en cours dans l'île",
                    settings.enabled
                ) { onSettingsChanged(settings.copy(enabled = it)) }
                GroupDivider(startDp = 0)
                ToggleRow(
                    "Afficher sur l'écran verrouillé",
                    "L'activité reste visible quand le téléphone est verrouillé",
                    !settings.hideOnLockScreen
                ) { onSettingsChanged(settings.copy(hideOnLockScreen = !it)) }
                GroupDivider(startDp = 0)
                ToggleRow(
                    "Deuxième activité",
                    "Une bulle séparée pour la deuxième notification",
                    settings.showSecondActivity
                ) { onSettingsChanged(settings.copy(showSecondActivity = it)) }
                GroupDivider(startDp = 0)
                ToggleRow(
                    "Ouverture automatique",
                    "L'île s'ouvre seule quand une activité démarre",
                    settings.autoExpand
                ) { onSettingsChanged(settings.copy(autoExpand = it)) }
            }
        }

        SettingsSection("Apparence") {
            SettingRow(Icons.Rounded.Palette, "Couleurs, opacité et forme", "Material You et palette de l'île") {
                onOpen(SubScreen.APPEARANCE)
            }
            GroupDivider(startDp = 68)
            SettingRow(Icons.Rounded.Notifications, "Historique des notifications", "Conservé localement, jamais envoyé") {
                onOpen(SubScreen.HISTORY)
            }
            GroupDivider(startDp = 68)
            SettingRow(
                Icons.Rounded.Apps,
                "Applications autorisées",
                "Choisissez ce qui a le droit d'apparaître dans la capsule"
            ) {
                onOpen(SubScreen.APPS)
            }
        }

        SettingsSection("Comportement") {
            SettingRow(Icons.Rounded.Swipe, "Gestes et temporisation", "Balayages, expansion automatique") {
                onOpen(SubScreen.BEHAVIORS)
            }
            GroupDivider(startDp = 68)
            SettingRow(Icons.Rounded.Security, "Confidentialité", "Masquage des contenus sensibles") {
                onOpen(SubScreen.APPEARANCE)
            }
        }

        SettingsSection("À propos") {
            SettingRow(Icons.Rounded.Info, "NOVA ISLAND Pro", "Build ${BuildConfig.VERSION_NAME} · ${BuildConfig.GIT_SHA}") {
                onOpen(SubScreen.ABOUT)
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        text = tr(title).uppercase(Locale.getDefault()),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = 26.dp, bottom = 8.dp)
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(vertical = 4.dp), content = content)
    }
}

@Composable
private fun GroupDivider(startDp: Int) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startDp.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    )
}

@Composable
private fun PermissionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(title), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                tr(subtitle),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        Spacer(Modifier.width(10.dp))
        val accent = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        Surface(color = accent.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
            Text(
                tr(if (granted) "Accordé" else "Requis"),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(title), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                tr(subtitle),
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        Icon(
            Icons.Rounded.ChevronRight,
            null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun AppearanceScreen(settings: IslandSettings, onSettingsChanged: (IslandSettings) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            AccentSwatches(settings, onSettingsChanged)
            Spacer(Modifier.height(10.dp))
            SliderRow("Opacité", settings.opacity * 100f, 35f, 100f) {
                onSettingsChanged(settings.copy(opacity = it / 100f))
            }
            ToggleRow(
                "Material You",
                if (supportsDynamicColor()) "Couleurs extraites du fond d'écran"
                else "Non pris en charge sur Android ${Build.VERSION.RELEASE}",
                settings.dynamicColor
            ) { onSettingsChanged(settings.copy(dynamicColor = it)) }
            ToggleRow("Masquer le contenu", "Affiche seulement le nom de l'application", settings.privacyMode) {
                onSettingsChanged(settings.copy(privacyMode = it))
            }
            ToggleRow("Icône de l'application", "Affiche l'icône réelle à gauche de l'île", settings.showAppIcon) {
                onSettingsChanged(settings.copy(showAppIcon = it))
            }
            ToggleRow(
                "Flou derrière l'île",
                "Flou d'arrière-plan, seulement quand la carte est dépliée",
                settings.blurBehind
            ) { onSettingsChanged(settings.copy(blurBehind = it)) }
            ToggleRow(
                "Dégradé",
                "La couleur de l'activité teinte le bas de l'île",
                settings.gradient
            ) { onSettingsChanged(settings.copy(gradient = it)) }
            ToggleRow(
                "Contour",
                "Un liseré aux couleurs de l'activité",
                settings.outline
            ) { onSettingsChanged(settings.copy(outline = it)) }
            ToggleRow(
                "Ombre",
                "Une ombre portée sous l'île",
                settings.shadow
            ) { onSettingsChanged(settings.copy(shadow = it)) }
        }
    }
}

private val styleIcons = listOf("⚡", "🔋", "🎧", "🔗", "🔒", "🔔", "📶", "💡")
private val styleColors = listOf(
    "#34C759", "#0A84FF", "#FF9F0A", "#FF453A", "#5E5CE6", "#FFD60A", "#64D2FF", "#8E8E93"
)

/** Icon and colour for one system event, saved as `ICON|#COLOR`. */
@Composable
private fun EventStyleRow(
    event: SystemEvent,
    styles: Map<String, String>,
    onChange: (Map<String, String>) -> Unit
) {
    val icon = EventStyles.icon(styles, event.name, event.icon)
    val color = EventStyles.color(styles, event.name, event.color)
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Text(event.label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
            styleIcons.forEach { choice ->
                Text(
                    choice,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (choice == icon) Color.White.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .clickable { onChange(styles + (event.name to "$choice|$color")) }
                        .padding(5.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
            styleColors.forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(android.graphics.Color.parseColor(swatch)))
                        .border(
                            width = if (swatch == color) 2.dp else 0.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .clickable { onChange(styles + (event.name to "$icon|$swatch")) }
                )
            }
        }
    }
}

private val durationRows = listOf(
    "MSG" to "Message",
    "MUSIC" to "Musique",
    "CALL" to "Appel",
    "NAV" to "Navigation",
    "TIMER" to "Minuteur",
    "SYSTEM" to "Système",
    "BATTERY" to "Batterie"
)

@Composable
fun BehaviorsScreen(settings: IslandSettings, onSettingsChanged: (IslandSettings) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            ToggleRow("Déplier automatiquement", "Ouvre la carte complète à chaque notification", settings.autoExpand) {
                onSettingsChanged(settings.copy(autoExpand = it))
            }
            ToggleRow("Masquer l'écran verrouillé", "L'île disparaît quand l'écran est éteint", settings.hideOnLockScreen) {
                onSettingsChanged(settings.copy(hideOnLockScreen = it))
            }
            ToggleRow("Balayer vers le haut", "Ferme l'île", settings.swipeUpToDismiss) {
                onSettingsChanged(settings.copy(swipeUpToDismiss = it))
            }
            ToggleRow("Balayer vers le bas", "Déplie l'île", settings.swipeDownToExpand) {
                onSettingsChanged(settings.copy(swipeDownToExpand = it))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            ToggleRow(
                "Activer l'île",
                "Désactivez pour masquer complètement la capsule",
                settings.enabled
            ) { onSettingsChanged(settings.copy(enabled = it)) }
            ToggleRow(
                "Activité sur l'écran de verrouillage",
                "Afficher l'activité en cours sur l'écran de verrouillage",
                settings.lockActivity
            ) { onSettingsChanged(settings.copy(lockActivity = it)) }
            ToggleRow(
                "Ne pas répéter l'notification",
                "Efface l'notification d'origine une fois affichée dans l'île",
                settings.silenceNotifications
            ) { onSettingsChanged(settings.copy(silenceNotifications = it)) }
            ToggleRow(
                "Masquer en mode paysage",
                "La capsule disparaît pendant une vidéo ou un jeu",
                settings.hideInLandscape
            ) { onSettingsChanged(settings.copy(hideInLandscape = it)) }
            ToggleRow(
                "Indicateurs système",
                "Chargement, réseau et état de l'appareil",
                settings.systemIndicators
            ) { onSettingsChanged(settings.copy(systemIndicators = it)) }
            ToggleRow(
                "Appui sur l'île au repos",
                "Verrouille l'écran au lieu de déplier l'île",
                settings.idleTapLocks
            ) { onSettingsChanged(settings.copy(idleTapLocks = it)) }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            ToggleRow(
                "Mode discret",
                "La capsule s'illumine au lieu de s'ouvrir",
                settings.discreteMode
            ) { onSettingsChanged(settings.copy(discreteMode = it)) }
            ToggleRow(
                "Halo de notification",
                "Anneau lumineux à l'arrivée d'un message",
                settings.glowEnabled
            ) { onSettingsChanged(settings.copy(glowEnabled = it)) }
            SliderRow("Intensité du halo", settings.glowIntensity * 100f, 20f, 100f) {
                onSettingsChanged(settings.copy(glowIntensity = it / 100f))
            }
            ToggleRow(
                "Appui = ouvrir l'application",
                "Sinon l'appui déplie la carte",
                settings.tapOpensApp
            ) { onSettingsChanged(settings.copy(tapOpensApp = it)) }
            ToggleRow(
                "Répondre depuis l'île",
                "Champ de réponse directe quand l'application le permet",
                settings.enableReply
            ) { onSettingsChanged(settings.copy(enableReply = it)) }
            ToggleRow(
                "Rejeter annule la notification",
                "Balayer l'île efface aussi la notification système",
                settings.dismissCancelsNotification
            ) { onSettingsChanged(settings.copy(dismissCancelsNotification = it)) }
            ToggleRow(
                "Deuxième activité",
                "Pastille détachée quand deux activités sont actives",
                settings.showSecondActivity
            ) { onSettingsChanged(settings.copy(showSecondActivity = it)) }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            SliderRow("Repli automatique", settings.collapseSeconds.toFloat(), 2f, 15f) {
                onSettingsChanged(settings.copy(collapseSeconds = it.toInt()))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(tr("Widgets de l'île"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                tr("Petites informations affichées de part et d'autre de la caméra quand l'île est au repos"),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            IslandWidget.values().forEach { widget ->
                ToggleRow(
                    widget.label,
                    widget.hint,
                    settings.widgets.contains(widget.key)
                ) {
                    onSettingsChanged(
                        settings.copy(
                            widgets = if (it) settings.widgets + widget.key
                            else settings.widgets - widget.key
                        )
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(tr("Durée par activité"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                tr("Chaque type suit le repli automatique tant que vous ne le réglez pas"),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            durationRows.forEach { (key, label) ->
                val value = settings.durations[key] ?: EventDurations.GLOBAL
                SliderRow(
                    "$label — " + if (value == 0) {
                        tr("auto") + " (${settings.collapseSeconds} s)"
                    } else {
                        "$value s"
                    },
                    value.toFloat(),
                    0f,
                    15f
                ) {
                    onSettingsChanged(
                        settings.copy(durations = settings.durations + (key to it.toInt()))
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(tr("Style des événements système"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(
                tr("Icône et couleur de chaque événement, appliquées dans l'île et dans le labo"),
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            SystemEvent.values().forEach { event ->
                EventStyleRow(event, settings.eventStyles) {
                    onSettingsChanged(settings.copy(eventStyles = it))
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(tr("Confidentialité et barre d'état"), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            var shizuku by remember { mutableStateOf(ShizukuBridge.isInstalled() to ShizukuBridge.hasPermission()) }
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(1500)
                    shizuku = ShizukuBridge.isInstalled() to ShizukuBridge.hasPermission()
                }
            }
            Text(
                when {
                    !shizuku.first -> tr("Shizuku n'est pas installé : ces deux options restent inactives")
                    !shizuku.second -> tr("Accès Shizuku non accordé")
                    else -> tr("Shizuku prêt")
                },
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            if (shizuku.first && !shizuku.second) {
                OutlinedButton(
                    onClick = { ShizukuBridge.requestPermission(101) },
                    modifier = Modifier.padding(bottom = 6.dp)
                ) { Text(tr("Accorder l'accès")) }
            }
            ToggleRow(
                tr("Points de confidentialité"),
                tr("Affiche un point quand la caméra ou le micro est utilisé"),
                settings.privacyDots
            ) { onSettingsChanged(settings.copy(privacyDots = it)) }
            Text(
                tr("La barre d'état n'est jamais modifiée : sur Pixel 8 elle garde son heure et son indicateur réseau"),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(tr("L'île se replie après ${settings.collapseSeconds} secondes"),
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


@Composable
fun AppsScreen(prefs: SharedPreferences) {
    var allowAll by remember { mutableStateOf(AppFilter.allowsAll(prefs)) }
    var allowed by remember { mutableStateOf(AppFilter.allowed(prefs)) }
    val apps = remember {
        NotificationLog.read(prefs)
            .map { it.packageName to it.appLabel }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase(Locale.getDefault()) }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            ToggleRow(
                "Toutes les applications",
                "Chaque notification peut apparaître dans la capsule",
                allowAll
            ) {
                allowAll = it
                AppFilter.setAllowsAll(prefs, it)
            }
            if (!allowAll) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Text(tr("Applications détectées"),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                if (apps.isEmpty()) {
                    Text(tr("Aucune notification reçue pour l'instant. Revenez après en avoir reçu une."),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    apps.forEach { (pkg, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr(label), fontWeight = FontWeight.Medium, fontSize = 13.5.sp, maxLines = 1)
                                Text(
                                    pkg,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = allowed.contains(pkg),
                                onCheckedChange = { checked ->
                                    AppFilter.setAllowed(prefs, pkg, checked)
                                    allowed = AppFilter.allowed(prefs)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(prefs: SharedPreferences) {
    var entries by remember { mutableStateOf(NotificationLog.read(prefs)) }
    val formatter = remember { SimpleDateFormat("dd/MM • HH:mm", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (entries.isEmpty()) {
            Text(tr("Aucune notification enregistrée pour le moment."),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(tr("${entries.size} entrées"), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = {
                        NotificationLog.clear(prefs)
                        entries = emptyList()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) { Text(tr("Effacer"), fontSize = 12.sp) }
            }
            Spacer(Modifier.height(8.dp))
        }

        entries.forEach { entry ->
            HistoryRow(entry, formatter.format(Date(entry.timestamp)))
        }
    }
}

@Composable
private fun HistoryRow(entry: LoggedNotification, time: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.appLabel, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                Text(time, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(entry.title, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
            if (entry.text.isNotBlank()) {
                Text(
                    entry.text,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun AboutScreen() {
    val context = LocalContext.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(tr("NOVA ISLAND Pro"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "Build ${BuildConfig.VERSION_NAME} · ${BuildConfig.GIT_SHA}\nIsland dynamique fidèle à iOS, 100 % hors ligne.",
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Gautier7799/pixel8-dynamic-island-2")))
                    }
                },
                shape = RoundedCornerShape(16.dp)
            ) { Text(tr("Voir sur GitHub")) }
        }
    }
}

@Composable
private fun SearchBar(onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Search,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                tr("Rechercher un réglage"),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class SearchEntry(val label: String, val section: String, val screen: SubScreen)

private val SEARCH_ENTRIES = listOf(
    SearchEntry("Couleurs, opacité et forme", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Material You", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Contour", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Dégradé", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Ombre", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Flou derrière l'île", "Apparence", SubScreen.APPEARANCE),
    SearchEntry("Gestes et temporisation", "Comportement", SubScreen.BEHAVIORS),
    SearchEntry("Historique des notifications", "Apparence", SubScreen.HISTORY),
    SearchEntry("Applications autorisées", "Apparence", SubScreen.APPS),
    SearchEntry("Confidentialité", "Comportement", SubScreen.APPEARANCE),
    SearchEntry("NOVA ISLAND Pro", "À propos", SubScreen.ABOUT)
)

@Composable
private fun SearchScreen(onOpen: (SubScreen) -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = if (query.isBlank()) {
        SEARCH_ENTRIES
    } else {
        SEARCH_ENTRIES.filter {
            it.label.contains(query, ignoreCase = true) || it.section.contains(query, ignoreCase = true)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(tr("Nom ou fonction"), fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null) }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(14.dp))
        if (results.isEmpty()) {
            Text(
                tr("Aucun résultat"),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            results.forEach { entry ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clickable { onOpen(entry.screen) }
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Search,
                                null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr(entry.label), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                tr(entry.section),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Rounded.ChevronRight,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private val ACCENT_SWATCHES = listOf(
    0xFFFFFFFF.toInt(), 0xFFC6C3F7.toInt(), 0xFF7C8CF8.toInt(), 0xFF2196F3.toInt(),
    0xFF00BCD4.toInt(), 0xFF4CAF50.toInt(), 0xFFFFC107.toInt(), 0xFFFF9800.toInt(),
    0xFFF44336.toInt(), 0xFFE91E63.toInt(), 0xFF9C27B0.toInt()
)

@Composable
private fun AccentSwatches(settings: IslandSettings, onSettingsChanged: (IslandSettings) -> Unit) {
    Column {
        Text(tr("Couleur d'accent"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        Text(
            tr("Material You suit le fond d'écran, une couleur fige l'île"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0xFF7C8CF8), Color(0xFF4CAF50), Color(0xFFFFC107),
                                Color(0xFFF44336), Color(0xFF7C8CF8)
                            )
                        )
                    )
                    .clickable { onSettingsChanged(settings.copy(accentColor = 0)) },
                contentAlignment = Alignment.Center
            ) {
                if (settings.accentColor == 0) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            ACCENT_SWATCHES.forEach { argb ->
                val swatch = Color(argb)
                val selected = settings.accentColor == argb
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            CircleShape
                        )
                        .clickable { onSettingsChanged(settings.copy(accentColor = argb)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            null,
                            tint = if (swatch.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tr(title), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(tr(subtitle), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SliderRow(label: String, value: Float, min: Float, max: Float, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr(label), fontWeight = FontWeight.Medium, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(
                value.toInt().toString(),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(value = value.coerceIn(min, max), onValueChange = onValueChange, valueRange = min..max)
    }
}
