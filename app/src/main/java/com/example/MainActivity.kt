package com.example

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SleekBorder
import com.example.ui.theme.SleekSurface
import com.example.ui.theme.SleekSurfaceVariant
import com.example.ui.theme.SleekBackground
import com.example.ui.theme.SleekPurpleAccent

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var selectedTab by remember { mutableStateOf(0) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        SleekBottomNavigation(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }
                ) { innerPadding ->
                    DynamicIslandConfigScreen(
                        selectedTab = selectedTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DynamicIslandConfigScreen(
    selectedTab: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Permission and service states
    var isOverlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var isAccessibilityEnabled by remember {
        mutableStateOf(isAccessibilityServiceEnabled(context, DynamicIslandAccessibilityService::class.java))
    }
    
    val isOverlayRunning by DynamicIslandManager.isOverlayServiceRunning.collectAsState()
    val settings by DynamicIslandManager.settings.collectAsState()

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    // Refresh permission states whenever activity returns to foreground/resume
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isOverlayGranted = Settings.canDrawOverlays(context)
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context, DynamicIslandAccessibilityService::class.java)
                
                // Keep the Accessibility Service running state in sync with actual status
                DynamicIslandManager.isAccessibilityServiceRunning.value = isAccessibilityEnabled
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Permission launcher for Android 13+ Notifications
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (isGranted) {
            Toast.makeText(context, "Notification permission granted!", Toast.LENGTH_SHORT).show()
        }
    }

    // Overlay settings helpers
    val startOverlayIntent = remember { Intent(context, DynamicIslandService::class.java) }

    Column(
        modifier = modifier
            .background(SleekBackground)
            .verticalScroll(scrollState)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (selectedTab == 0) {
            // ================= TAB 0: HOME / SIMULATION =================

            // Dynamic Island Mini Simulation Header Item (Row) from HTML
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .width(136.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFC084FC)) // Purple-400
                        )
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(0.5f)
                                    .background(Color(0xFFC084FC))
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E)) // Green-500
                    )
                }
            }

            // Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Dynamic System",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFE6E1E5)
                    )
                )
                Text(
                    text = "Control notification overlays",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFCAC4D0)
                    )
                )
            }

            // Status Card with spinning active indicator from HTML
            val isServiceActive = isOverlayRunning && isAccessibilityEnabled
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(SleekSurface)
                    .border(1.dp, SleekBorder, RoundedCornerShape(28.dp))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "STATUS",
                            color = Color(0xFFD0BCFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isServiceActive) "Service is Active" else "Setup Required",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Smooth Spinning Circle Animation
                    val infiniteTransition = rememberInfiniteTransition(label = "spin")
                    val rotationAngle by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "rotation"
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4F378B)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isServiceActive) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(rotationAngle)
                                    .border(2.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                            ) {
                                // Mask to simulate a spinning gap (border-t-transparent)
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.TopCenter)
                                        .background(Color(0xFF4F378B))
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Setup Needed",
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // System Permissions list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "SYSTEM PERMISSIONS",
                    color = Color(0xFFCAC4D0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                )

                // Accessibility Service Toggle
                SleekPermissionRow(
                    iconSymbol = "◈",
                    title = "Accessibility Service",
                    description = "Listen for notifications",
                    isGranted = isAccessibilityEnabled,
                    onRequestGrant = {
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        context.startActivity(intent)
                    }
                )

                // Overlay Toggle
                SleekPermissionRow(
                    iconSymbol = "❏",
                    title = "Display Over Apps",
                    description = "Draw the floating notch",
                    isGranted = isOverlayGranted,
                    onRequestGrant = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                )

                // Android 13+ Notification Permission
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    SleekPermissionRow(
                        iconSymbol = "⚡",
                        title = "Post Notifications",
                        description = "Post system test notifications",
                        isGranted = hasNotificationPermission,
                        onRequestGrant = {
                            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Overlay Running Control Service Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SleekSurface)
                    .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dynamic Island Overlay",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isOverlayRunning) "Running background floating service" else "Service: Inactive",
                            color = if (isOverlayRunning) Color(0xFF00FF66) else Color(0xFF938F99),
                            fontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = isOverlayRunning,
                        onCheckedChange = { start ->
                            if (start) {
                                if (!isOverlayGranted) {
                                    Toast.makeText(context, "Please grant Overlay permission first!", Toast.LENGTH_LONG).show()
                                } else {
                                    context.startService(startOverlayIntent)
                                }
                            } else {
                                context.stopService(startOverlayIntent)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF381E72),
                            checkedTrackColor = Color(0xFFD0BCFF),
                            uncheckedThumbColor = Color(0xFF938F99),
                            uncheckedTrackColor = Color(0xFF49454F)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Simulation Sandbox Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SleekSurface)
                    .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "Interactive Sandbox",
                        color = Color(0xFFD0BCFF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Simulate notification triggers to test morphing animation.",
                        color = Color(0xFF938F99),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (!isOverlayRunning) {
                                Toast.makeText(context, "Please start the overlay service first!", Toast.LENGTH_SHORT).show()
                            } else {
                                DynamicIslandManager.postNotification(
                                    title = "Incoming Message",
                                    text = "Is this the real life? Or is this just fantasy? Responsive spring physics active!",
                                    packageName = context.packageName
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F378B)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = "Simulate", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Instant Local Simulation", color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (!isOverlayRunning) {
                                Toast.makeText(context, "Please start the overlay service first!", Toast.LENGTH_SHORT).show()
                            } else if (!isAccessibilityEnabled) {
                                Toast.makeText(context, "Enable Accessibility notification service first!", Toast.LENGTH_LONG).show()
                            } else {
                                postSystemNotification(context)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD0BCFF)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = "System Notif", tint = Color(0xFF381E72))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("E2E Accessibility Test", color = Color(0xFF381E72))
                    }
                }
            }
        } else if (selectedTab == 1) {
            // ================= TAB 1: CUSTOMS / CALIBRATION =================

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "System Customization",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFE6E1E5)
                    )
                )
                Text(
                    text = "Calibrate positioning and standby behaviors",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFCAC4D0)
                    )
                )
            }

            // Calibration / Settings Panel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(SleekSurface)
                    .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text(
                        text = "Dynamic Island Calibration",
                        color = Color(0xFFD0BCFF),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Always show idle pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Always Show Idle Pill",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Standby island always visible.",
                                color = Color(0xFF938F99),
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = settings.alwaysShowPill,
                            onCheckedChange = { alwaysShow ->
                                DynamicIslandManager.updateSettings(settings.copy(alwaysShowPill = alwaysShow))
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF381E72),
                                checkedTrackColor = Color(0xFFD0BCFF)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Y Offset Slider
                    Text(
                        text = "Camera Cutout Offset: ${settings.yOffsetDp} dp",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Adjust placement relative to your camera cutout.",
                        color = Color(0xFF938F99),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Slider(
                        value = settings.yOffsetDp.toFloat(),
                        onValueChange = { value ->
                            DynamicIslandManager.updateSettings(settings.copy(yOffsetDp = value.toInt()))
                        },
                        valueRange = 0f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFD0BCFF),
                            activeTrackColor = Color(0xFFD0BCFF),
                            inactiveTrackColor = Color(0xFF49454F)
                        )
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Expansion Duration Slider
                    Text(
                        text = "Expansion Timeout: ${(settings.expandedDurationMs / 1000f)} sec",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Duration the expanded island is shown.",
                        color = Color(0xFF938F99),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Slider(
                        value = settings.expandedDurationMs.toFloat(),
                        onValueChange = { value ->
                            DynamicIslandManager.updateSettings(settings.copy(expandedDurationMs = value.toLong()))
                        },
                        valueRange = 2000f..10000f,
                        steps = 8,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFD0BCFF),
                            activeTrackColor = Color(0xFFD0BCFF),
                            inactiveTrackColor = Color(0xFF49454F)
                        )
                    )
                }
            }
        } else if (selectedTab == 2) {
            // ================= TAB 2: HELP & WALKTHROUGH =================

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Help & Support",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFE6E1E5)
                    )
                )
                Text(
                    text = "সহজ বাংলা ও ইংরেজিতে নির্দেশনাবলী",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFCAC4D0)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Accessibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SleekSurface)
                        .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column {
                        Text(
                            text = "◈ ACCESSIBILITY ON করবেন কেমনে?",
                            color = Color(0xFFD0BCFF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "১. Home স্ক্রিনে গিয়ে 'Accessibility Service' লেখার পাশের গোল সুইচে ক্লিক করুন বা ফোনের Settings-এ যান।\n" +
                                   "২. 'Accessibility' বা 'অ্যাক্সেসিবিলিটি' অপশনে প্রবেশ করুন।\n" +
                                   "৩. সেখান থেকে 'Installed Services' (বা 'Downloaded Apps' / 'ইনস্টল করা অ্যাপ্স') সিলেক্ট করুন।\n" +
                                   "৪. 'Dynamic Island' (বা 'My Application') এ ক্লিক করে Toggle/Switch-টি অন (On) করে দিন।\n" +
                                   "৫. নিচের দিকে 'Allow' বা 'অনুমতি দিন' বাটনে ট্যাপ করুন।\n\n" +
                                   "English Guide:\n" +
                                   "1. Go to the Home tab and tap 'Accessibility Service' or go to Phone Settings > Accessibility.\n" +
                                   "2. Locate 'Installed Services' or 'Downloaded Apps'.\n" +
                                   "3. Select 'Dynamic Island' and toggle the service to ON.\n" +
                                   "4. Grant required overlay/alert permissions by clicking 'Allow'.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Section 2: App Download
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SleekSurface)
                        .border(1.dp, SleekBorder, RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column {
                        Text(
                            text = "⚡ APP DOWNLOAD করবেন কেমনে?",
                            color = Color(0xFFD0BCFF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "১. এই স্ক্রিনের ওপরের ডানদিকের কোণায় সেটিংস বা ড্যাশবোর্ড মেনু দেখুন।\n" +
                                   "২. সেখানে 'Download APK' বা 'Generate APK' (বা Export Project ZIP) অপশনটি পাবেন।\n" +
                                   "৩. APK ফাইলটি ডাউনলোড করে আপনার অ্যান্ড্রয়েড ফোনে ইনস্টল করুন।\n" +
                                   "৪. ইনস্টলেশনের সময় 'Unknown Sources' থেকে ইনস্টল করার পারমিশনটি অন করে দিন।\n\n" +
                                   "English Guide:\n" +
                                   "1. Look at the upper right corner or settings panel of the AI Studio application workspace.\n" +
                                   "2. Select 'Download APK' to export the compiled build directly to your phone.\n" +
                                   "3. Or select 'Export Project ZIP' to download the complete source code to modify/run anywhere.",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Section 3: Navigation note
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SleekSurfaceVariant)
                        .border(1.dp, SleekBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "💡 টিপস: আপনি এখন নিচের নেভিগেশন মেনুর '⚙ Customs' ট্যাব থেকে Dynamic Island-এর সাইজ, অফসেট (Offset) এবং টাইমার কাস্টমাইজ করতে পারবেন!",
                        color = Color(0xFFCAC4D0),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun SleekPermissionRow(
    iconSymbol: String,
    title: String,
    description: String,
    isGranted: Boolean,
    onRequestGrant: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SleekSurfaceVariant)
            .border(1.dp, SleekBorder, RoundedCornerShape(20.dp))
            .clickable { if (!isGranted) onRequestGrant() }
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF313033)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = iconSymbol,
                        color = Color(0xFFD0BCFF),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = description,
                        color = Color(0xFF938F99),
                        fontSize = 11.sp
                    )
                }
            }

            // Custom Switch style toggle indicators matching the theme mockup
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (isGranted) Color(0xFFD0BCFF) else Color(0xFF49454F))
                    .padding(horizontal = 4.dp),
                contentAlignment = if (isGranted) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isGranted) Color(0xFF381E72) else Color(0xFF938F99))
                )
            }
        }
    }
}

@Composable
fun SleekBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    Column(
        modifier = Modifier.background(SleekSurface)
    ) {
        // Divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SleekBorder)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            // Home item (Index 0)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(0) }
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selectedTab == 0) Color(0xFFE8DEF8) else Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "⌂",
                        color = if (selectedTab == 0) Color(0xFF1D192B) else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Home",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.graphicsLayer(alpha = if (selectedTab == 0) 1.0f else 0.6f)
                )
            }

            // Customs item (Index 1)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(1) }
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selectedTab == 1) Color(0xFFE8DEF8) else Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "⚙",
                        color = if (selectedTab == 1) Color(0xFF1D192B) else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Customs",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.graphicsLayer(alpha = if (selectedTab == 1) 1.0f else 0.6f)
                )
            }

            // Help item (Index 2)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTabSelected(2) }
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selectedTab == 2) Color(0xFFE8DEF8) else Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "◔",
                        color = if (selectedTab == 2) Color(0xFF1D192B) else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Help",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.graphicsLayer(alpha = if (selectedTab == 2) 1.0f else 0.6f)
                )
            }
        }

        // Navigation Bar pill area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.4f))
            )
        }
    }
}

private fun isAccessibilityServiceEnabled(context: Context, serviceClass: Class<out AccessibilityService>): Boolean {
    val expectedComponentName = ComponentName(context, serviceClass)
    val enabledServicesSetting = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false

    val colonSplitter = TextUtils.SimpleStringSplitter(':')
    colonSplitter.setString(enabledServicesSetting)
    while (colonSplitter.hasNext()) {
        val componentNameString = colonSplitter.next()
        val enabledService = ComponentName.unflattenFromString(componentNameString)
        if (enabledService != null && enabledService == expectedComponentName) {
            return true
        }
    }
    return false
}

private fun postSystemNotification(context: Context) {
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channelId = "dynamic_island_test_channel"
    
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId,
            "Dynamic Island Test",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Channel for testing Dynamic Island overlays"
        }
        notificationManager.createNotificationChannel(channel)
    }
    
    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("Dynamic Island Intercepted")
        .setContentText("Success! The end-to-end Accessibility Service listener captured this system notification!")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setAutoCancel(true)
        
    notificationManager.notify(1001, builder.build())
}
