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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.novaisland.pro.data.AppFilter
import com.novaisland.pro.data.CapsuleStyle
import com.novaisland.pro.data.IslandSettings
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

enum class SubScreen { NONE, APPEARANCE, BEHAVIORS, HISTORY, APPS, ABOUT }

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
            Text(
                tr("NOVA ISLAND"),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
                maxLines = 1
            )
            Text(
                if (running) "Island actif" else "Configuration requise",
                fontSize = 11.5.sp,
                maxLines = 1,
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
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(40.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FlashOn, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tr("Smart Island"), fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        Text(
                            if (accessibilityOn && notificationsOn) "Toutes les permissions sont accordées"
                            else "Autorisations nécessaires",
                            fontSize = 11.5.sp,
                            maxLines = 2,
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
                    Spacer(Modifier.height(10.dp))
                    PermissionRow("Service d'accessibilité", accessibilityOn) {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                    Spacer(Modifier.height(6.dp))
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
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(tr("Aperçu en direct"), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Text(tr("Le rendu exact de l'île sur votre écran"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
                    event = IslandEvent(
                        type = "MSG",
                        title = "Aperçu de l'île",
                        text = tr("Message"),
                        icon = "💬",
                        colorStr = "#2196F3",
                        appLabel = "NOVA"
                    ),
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
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Pixel 8 • Dynamic Island", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    tr("Une seule île, centrée automatiquement sur la caméra du Pixel 8. Sa forme évolue selon l'activité, sans presets de capsule supplémentaires."),
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 5.dp)
                )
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
    settings: IslandSettings,
    onSettingsChanged: (IslandSettings) -> Unit,
    onOpen: (SubScreen) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(tr("Centre de contrôle"), fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        Text(
            tr("Personnalisez l'île et contrôlez son fonctionnement"),
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(48.dp).background(
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.09f),
                        RoundedCornerShape(16.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Tune, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (settings.enabled) tr("NOVA ISLAND est activée") else tr("NOVA ISLAND est désactivée"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        if (accessibilityOn && notificationsOn) tr("Les accès essentiels sont prêts")
                        else tr("Terminez la configuration des accès système"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier.padding(top = 3.dp)
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.10f),
                    shape = CircleShape
                ) {
                    Text(
                        if (settings.enabled && accessibilityOn && notificationsOn) "ON" else "SETUP",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        SettingsGroupCard("Accès rapides", "Les réglages les plus utilisés") {
            ToggleRow("Activer l'île", "Afficher ou masquer complètement la capsule", settings.enabled) {
                onSettingsChanged(settings.copy(enabled = it))
            }
            ToggleRow("Déplier automatiquement", "Ouvrir la vue détaillée à l'arrivée d'une activité", settings.autoExpand) {
                onSettingsChanged(settings.copy(autoExpand = it))
            }
            ToggleRow("Mode privé", "Masquer le contenu sensible des notifications", settings.privacyMode) {
                onSettingsChanged(settings.copy(privacyMode = it))
            }
            ToggleRow("Masquer en paysage", "Éviter de recouvrir les vidéos et les jeux", settings.hideInLandscape) {
                onSettingsChanged(settings.copy(hideInLandscape = it))
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionLabel("Personnalisation")
        SettingRow(Icons.Rounded.Palette, "Apparence et couleurs", "Opacité, Material You et finitions visuelles") {
            onOpen(SubScreen.APPEARANCE)
        }
        SettingRow(Icons.Rounded.Swipe, "Comportement et activités", "Gestes, durée, widgets et affichage") {
            onOpen(SubScreen.BEHAVIORS)
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("Gestion")
        SettingRow(Icons.Rounded.Apps, "Applications autorisées", "Choisir les applications qui peuvent apparaître") {
            onOpen(SubScreen.APPS)
        }
        SettingRow(Icons.Rounded.Notifications, "Historique des notifications", "Données conservées uniquement sur cet appareil") {
            onOpen(SubScreen.HISTORY)
        }
        SettingRow(
            Icons.Rounded.Security,
            "Permissions système",
            if (accessibilityOn && notificationsOn) "Accès à l'accessibilité et aux notifications accordé"
            else "Vérifier les accès nécessaires"
        ) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel("Application")
        SettingRow(Icons.Rounded.Info, "À propos de NOVA ISLAND", "Version, informations et dépôt du projet") {
            onOpen(SubScreen.ABOUT)
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(Locale.getDefault()),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { onClick() }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(38.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tr(title), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(tr(subtitle), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    description: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (description != null) {
                Text(
                    description,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp, bottom = 7.dp)
                )
            } else {
                Spacer(Modifier.height(5.dp))
            }
            content()
        }
    }
}

@Composable
private fun SettingsHint(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text,
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun AppearanceScreen(settings: IslandSettings, onSettingsChanged: (IslandSettings) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        SettingsGroupCard("Couleurs et identité", "Définissez l'apparence générale de l'île") {
            ToggleRow(
                "Material You",
                if (supportsDynamicColor()) "Adapter les couleurs à votre fond d'écran"
                else "Couleurs dynamiques non prises en charge sur Android ${Build.VERSION.RELEASE}",
                settings.dynamicColor
            ) { onSettingsChanged(settings.copy(dynamicColor = it)) }
            SliderRow("Opacité", settings.opacity * 100f, 35f, 100f) {
                onSettingsChanged(settings.copy(opacity = it / 100f))
            }
            ToggleRow("Icône de l'application", "Afficher l'icône réelle de l'application émettrice", settings.showAppIcon) {
                onSettingsChanged(settings.copy(showAppIcon = it))
            }
            ToggleRow("Mode privé", "Remplacer le texte des notifications par une information neutre", settings.privacyMode) {
                onSettingsChanged(settings.copy(privacyMode = it))
            }
        }

        SettingsGroupCard("Finitions visuelles", "Effets subtils pour conserver une interface lisible") {
            ToggleRow(
                "Flou derrière l'île",
                "Activer le flou lorsque la carte est développée",
                settings.blurBehind
            ) { onSettingsChanged(settings.copy(blurBehind = it)) }
            ToggleRow(
                "Dégradé dynamique",
                "Nuancer le fond selon la couleur de l'activité",
                settings.gradient
            ) { onSettingsChanged(settings.copy(gradient = it)) }
            ToggleRow(
                "Contour lumineux",
                "Ajouter un liseré discret autour de l'île",
                settings.outline
            ) { onSettingsChanged(settings.copy(outline = it)) }
            ToggleRow(
                "Ombre portée",
                "Renforcer légèrement la séparation avec le contenu",
                settings.shadow
            ) { onSettingsChanged(settings.copy(shadow = it)) }
        }

        SettingsHint("Les effets visuels restent désactivables individuellement. Le flou est désactivé par défaut afin de préserver la fluidité et l'autonomie.")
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
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        SettingsGroupCard("Gestes et interactions", "Choisissez comment l'île réagit à vos actions") {
            ToggleRow("Déplier automatiquement", "Ouvrir la carte complète à chaque nouvelle notification", settings.autoExpand) {
                onSettingsChanged(settings.copy(autoExpand = it))
            }
            ToggleRow("Appui : ouvrir l'application", "Ouvrir l'application source au toucher", settings.tapOpensApp) {
                onSettingsChanged(settings.copy(tapOpensApp = it))
            }
            ToggleRow("Balayer vers le haut", "Fermer l'activité affichée", settings.swipeUpToDismiss) {
                onSettingsChanged(settings.copy(swipeUpToDismiss = it))
            }
            ToggleRow("Balayer vers le bas", "Développer la carte de l'activité", settings.swipeDownToExpand) {
                onSettingsChanged(settings.copy(swipeDownToExpand = it))
            }
            SliderRow("Repli automatique", settings.collapseSeconds.toFloat(), 2f, 15f) {
                onSettingsChanged(settings.copy(collapseSeconds = it.toInt()))
            }
        }

        SettingsGroupCard("Visibilité et activités", "Contrôlez les endroits et les événements affichés") {
            ToggleRow("Activer l'île", "Afficher ou masquer complètement la capsule", settings.enabled) {
                onSettingsChanged(settings.copy(enabled = it))
            }
            ToggleRow("Activité sur l'écran verrouillé", "Autoriser l'affichage lorsque l'écran est verrouillé", settings.lockActivity) {
                onSettingsChanged(settings.copy(lockActivity = it))
            }
            ToggleRow("Masquer lorsque l'écran est éteint", "Ne pas afficher l'île pendant la veille", settings.hideOnLockScreen) {
                onSettingsChanged(settings.copy(hideOnLockScreen = it))
            }
            ToggleRow("Masquer en mode paysage", "Éviter les recouvrements pendant les vidéos et les jeux", settings.hideInLandscape) {
                onSettingsChanged(settings.copy(hideInLandscape = it))
            }
            ToggleRow("Deuxième activité", "Afficher une pastille secondaire lorsqu'une autre activité est active", settings.showSecondActivity) {
                onSettingsChanged(settings.copy(showSecondActivity = it))
            }
            ToggleRow("Indicateurs système", "Afficher les informations système prises en charge", settings.systemIndicators) {
                onSettingsChanged(settings.copy(systemIndicators = it))
            }
            ToggleRow("Appui au repos : verrouiller", "Verrouiller l'écran lorsque l'île est inactive", settings.idleTapLocks) {
                onSettingsChanged(settings.copy(idleTapLocks = it))
            }
        }

        SettingsGroupCard("Notifications et confidentialité", "Gérez les actions et le contenu des notifications") {
            ToggleRow("Réponse rapide", "Autoriser la réponse depuis l'île lorsque l'application le permet", settings.enableReply) {
                onSettingsChanged(settings.copy(enableReply = it))
            }
            ToggleRow("Rejeter annule la notification", "Supprimer aussi la notification système au balayage", settings.dismissCancelsNotification) {
                onSettingsChanged(settings.copy(dismissCancelsNotification = it))
            }
            ToggleRow("Ne pas répéter la notification", "Effacer la notification d'origine après son affichage dans l'île", settings.silenceNotifications) {
                onSettingsChanged(settings.copy(silenceNotifications = it))
            }
            ToggleRow("Mode discret", "Réduire l'ouverture et privilégier un signal visuel", settings.discreteMode) {
                onSettingsChanged(settings.copy(discreteMode = it))
            }
        }

        SettingsGroupCard("Halo et alertes", "Personnalisez le signal lumineux à l'arrivée d'une activité") {
            ToggleRow("Halo de notification", "Afficher un halo coloré lors d'un nouvel événement", settings.glowEnabled) {
                onSettingsChanged(settings.copy(glowEnabled = it))
            }
            SliderRow("Intensité du halo", settings.glowIntensity * 100f, 20f, 100f) {
                onSettingsChanged(settings.copy(glowIntensity = it / 100f))
            }
        }

        SettingsGroupCard("Widgets au repos", "Informations discrètes affichées autour de la caméra") {
            IslandWidget.values().forEach { widget ->
                ToggleRow(widget.label, widget.hint, settings.widgets.contains(widget.key)) { enabled ->
                    onSettingsChanged(
                        settings.copy(
                            widgets = if (enabled) settings.widgets + widget.key
                            else settings.widgets - widget.key
                        )
                    )
                }
            }
        }

        SettingsGroupCard("Durée par activité", "Définissez un délai propre à chaque catégorie. Auto reprend le délai général.") {
            durationRows.forEach { (key, label) ->
                val value = settings.durations[key] ?: EventDurations.GLOBAL
                SliderRow(
                    "$label — " + if (value == 0) tr("Auto") + " (${settings.collapseSeconds} s)" else "$value s",
                    value.toFloat(),
                    0f,
                    15f
                ) {
                    onSettingsChanged(settings.copy(durations = settings.durations + (key to it.toInt())))
                }
            }
        }

        SettingsGroupCard("Style des événements système", "Choisissez l'icône et la couleur utilisées pour chaque événement") {
            SystemEvent.values().forEach { event ->
                EventStyleRow(event, settings.eventStyles) {
                    onSettingsChanged(settings.copy(eventStyles = it))
                }
            }
        }

        SettingsGroupCard("Compatibilité système", "Certaines fonctions avancées nécessitent Shizuku") {
            var shizuku by remember { mutableStateOf(ShizukuBridge.isInstalled() to ShizukuBridge.hasPermission()) }
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(1500)
                    shizuku = ShizukuBridge.isInstalled() to ShizukuBridge.hasPermission()
                }
            }
            Text(
                when {
                    !shizuku.first -> tr("Shizuku n'est pas installé")
                    !shizuku.second -> tr("Shizuku est installé, mais son accès n'est pas accordé")
                    else -> tr("Shizuku est prêt")
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 5.dp)
            )
            if (shizuku.first && !shizuku.second) {
                OutlinedButton(
                    onClick = { ShizukuBridge.requestPermission(101) },
                    modifier = Modifier.padding(vertical = 4.dp)
                ) { Text(tr("Accorder l'accès Shizuku")) }
            }
            ToggleRow(
                "Points de confidentialité",
                "Afficher un indicateur lorsque la caméra ou le microphone est utilisé",
                settings.privacyDots
            ) { onSettingsChanged(settings.copy(privacyDots = it)) }
            SettingsHint("La barre d'état du Pixel 8 est préservée. Les options nécessitant Shizuku restent indisponibles tant que l'autorisation n'est pas accordée.")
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
                "Version 3.1 • Material You\nIsland dynamique fidèle à iOS, 100 % hors ligne.",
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
fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tr(title), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(tr(subtitle), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
