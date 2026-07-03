package com.example

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest

class DynamicIslandService : Service() {

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var lifecycleOwner: ServiceLifecycleOwner

    // Current notification state
    private val currentNotification = MutableStateFlow<NotificationData?>(null)
    private val isExpanded = MutableStateFlow(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        // Setup custom lifecycle owner for hosting Jetpack Compose in a Service
        lifecycleOwner = ServiceLifecycleOwner().apply { onCreate() }

        setupOverlay()
        observeNotifications()
        DynamicIslandManager.isOverlayServiceRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lifecycleOwner.onStart()
        return START_STICKY
    }

    private fun setupOverlay() {
        val context = this
        composeView = ComposeView(context).apply {
            // Set required ViewTree owners so Compose functions correctly
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)

            setContent {
                DynamicIslandOverlayContent()
            }
        }

        // Layout Parameters for floating overlay
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            // DynamicIslandManager settings flow will control y placement, we default here.
            y = (DynamicIslandManager.settings.value.yOffsetDp * context.resources.displayMetrics.density).toInt()
        }

        // Add the view to WindowManager
        windowManager.addView(composeView, layoutParams)

        // Observe settings changes to update WindowManager positioning
        serviceScope.launch {
            DynamicIslandManager.settings.collect { settings ->
                composeView?.let { view ->
                    if (view.parent != null) {
                        layoutParams.y = (settings.yOffsetDp * context.resources.displayMetrics.density).toInt()
                        try {
                            windowManager.updateViewLayout(view, layoutParams)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    private fun observeNotifications() {
        serviceScope.launch {
            DynamicIslandManager.notificationEvents.collectLatest { notification ->
                currentNotification.value = notification
                isExpanded.value = true

                // Auto-collapse after the set duration
                val duration = DynamicIslandManager.settings.value.expandedDurationMs
                delay(duration)
                isExpanded.value = false
            }
        }
    }

    @Composable
    private fun DynamicIslandOverlayContent() {
        val settings by DynamicIslandManager.settings.collectAsState()
        val notification by currentNotification.collectAsState()
        val expanded by isExpanded.collectAsState()

        // Size animations using high-quality spring physics for tactile iOS-like feedback
        val islandWidth by animateDpAsState(
            targetValue = when {
                expanded -> 330.dp
                settings.alwaysShowPill -> 120.dp
                else -> 0.dp
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "width"
        )

        val islandHeight by animateDpAsState(
            targetValue = when {
                expanded -> 76.dp
                settings.alwaysShowPill -> 28.dp
                else -> 0.dp
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            ),
            label = "height"
        )

        val islandCornerRadius by animateDpAsState(
            targetValue = if (expanded) 24.dp else 14.dp,
            label = "corner_radius"
        )

        // Only render the visible UI
        if (islandWidth > 0.dp && islandHeight > 0.dp) {
            Box(
                modifier = Modifier
                    .width(islandWidth)
                    .height(islandHeight)
                    .clip(RoundedCornerShape(islandCornerRadius))
                    .background(Color.Black)
                    .clickable {
                        // Tapping the island collapses it instantly or triggers action
                        if (isExpanded.value) {
                            isExpanded.value = false
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (expanded && notification != null) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Application / Notification Icon
                        val appIcon = remember(notification?.packageName) {
                            getAppIcon(notification?.packageName)
                        }

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.DarkGray),
                            contentAlignment = Alignment.Center
                        ) {
                            if (appIcon != null) {
                                AndroidView(
                                    factory = { context ->
                                        ImageView(context).apply {
                                            scaleType = ImageView.ScaleType.FIT_CENTER
                                        }
                                    },
                                    update = { imageView ->
                                        imageView.setImageDrawable(appIcon)
                                    },
                                    modifier = Modifier.size(32.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notification Icon",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Notification Details
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = notification?.title ?: "New Notification",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = notification?.text ?: "Swipe down or tap to read",
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 13.sp
                            )
                        }
                    }
                } else {
                    // Collapsed state content: subtle ambient pill or indicator
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF00FF66)) // Sleek pulsing battery/connection status green dot
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dynamic",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    private fun getAppIcon(packageName: String?): Drawable? {
        if (packageName == null) return null
        return try {
            packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        lifecycleOwner.onStop()
        lifecycleOwner.onDestroy()

        composeView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        DynamicIslandManager.isOverlayServiceRunning.value = false
    }
}

/**
 * A custom implementation of LifecycleOwner, ViewModelStoreOwner, and SavedStateRegistryOwner
 * to support hosting Jetpack Compose inside a background Service context safely.
 */
class ServiceLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val controller = SavedStateRegistryController.create(this)

    init {
        controller.performRestore(null)
    }

    override val lifecycle: Lifecycle = lifecycleRegistry
    override val viewModelStore: ViewModelStore = store
    override val savedStateRegistry: SavedStateRegistry = controller.savedStateRegistry

    fun onCreate() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStart() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
