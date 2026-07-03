package com.example

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationData(
    val title: String,
    val text: String,
    val packageName: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class DynamicIslandSettings(
    val alwaysShowPill: Boolean = true,
    val yOffsetDp: Int = 16,
    val expandedDurationMs: Long = 4000L,
    val showTestOnStart: Boolean = true
)

object DynamicIslandManager {
    // Flow of notifications to display on the island
    private val _notificationEvents = MutableSharedFlow<NotificationData>(extraBufferCapacity = 64)
    val notificationEvents = _notificationEvents.asSharedFlow()

    // Configuration settings
    private val _settings = MutableStateFlow(DynamicIslandSettings())
    val settings = _settings.asStateFlow()

    // Service status indicators
    val isOverlayServiceRunning = MutableStateFlow(false)
    val isAccessibilityServiceRunning = MutableStateFlow(false)

    fun postNotification(title: String, text: String, packageName: String) {
        val event = NotificationData(
            title = title,
            text = text,
            packageName = packageName
        )
        _notificationEvents.tryEmit(event)
    }

    fun updateSettings(newSettings: DynamicIslandSettings) {
        _settings.value = newSettings
    }
}
