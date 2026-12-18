package com.deadshot.ai.core.device

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityEvent

/**
 * Owner-enabled bridge for supported, no-root Android accessibility actions.
 * No screen text is collected or persisted in the background. Screen
 * understanding must be explicit, foreground-visible and owner-requested.
 * Android secure windows and protected surfaces remain inaccessible.
 */
enum class AccessibilityDiagnosticAction { BACK, RECENTS }

class DeadshotAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 120L
        }
        activeService = this
        serviceConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no background screen scraping or event-content logging.
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (activeService === this) activeService = null
        serviceConnected = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (activeService === this) activeService = null
        serviceConnected = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var serviceConnected: Boolean = false

        @Volatile
        private var activeService: DeadshotAccessibilityService? = null

        /**
         * Direct diagnostic actions only. Model-generated text cannot call this
         * method; the Security screen invokes it from an explicit owner tap.
         */
        fun performDiagnosticAction(
            context: Context,
            action: AccessibilityDiagnosticAction
        ): Boolean {
            if (!isConnected(context)) return false
            val service = activeService ?: return false
            val globalAction = when (action) {
                AccessibilityDiagnosticAction.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
                AccessibilityDiagnosticAction.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
            }
            return runCatching { service.performGlobalAction(globalAction) }.getOrDefault(false)
        }

        /** Android's installed-service inventory, independent of the enabled toggle. */
        fun isInstalled(context: Context): Boolean {
            val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            return runCatching {
                manager.installedAccessibilityServiceList.any { entry ->
                    val resolved = entry.resolveInfo?.serviceInfo
                    resolved != null &&
                        resolved.packageName == context.packageName &&
                        resolved.name == DeadshotAccessibilityService::class.java.name
                }
            }.getOrDefault(false)
        }

        fun isEnabled(context: Context): Boolean {
            val expected = ComponentName(context, DeadshotAccessibilityService::class.java)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
        }

        /** Process-local liveness check; avoids a stale persisted "connected" flag. */
        fun isConnected(context: Context): Boolean =
            isEnabled(context) && serviceConnected && activeService != null
    }
}
