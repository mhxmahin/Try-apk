package com.example

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Notification
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class DynamicIslandAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // We only care about notification changes
        if (event.eventType == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: ""

            // Extract notification data using Notification object from parcelableData
            val notification = event.parcelableData as? Notification
            if (notification != null) {
                val extras = notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()

                if (!title.isNullOrBlank() || !text.isNullOrBlank()) {
                    DynamicIslandManager.postNotification(
                        title = title ?: "",
                        text = text ?: "",
                        packageName = packageName
                    )
                }
            } else {
                // Fallback to accessibility event text if parcelable data is empty or not a Notification
                val textList = event.text
                if (textList.isNotEmpty()) {
                    val fullText = textList.joinToString(separator = " ") { it?.toString() ?: "" }
                    if (fullText.isNotBlank()) {
                        DynamicIslandManager.postNotification(
                            title = "System Alert",
                            text = fullText,
                            packageName = packageName
                        )
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        // Required method to implement, called when the service is interrupted
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        
        // Dynamically configure service parameters to listen exclusively to notifications
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.DEFAULT
            notificationTimeout = 100 // debounce time in milliseconds
        }
        this.serviceInfo = info

        DynamicIslandManager.isAccessibilityServiceRunning.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        DynamicIslandManager.isAccessibilityServiceRunning.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        DynamicIslandManager.isAccessibilityServiceRunning.value = false
    }
}
