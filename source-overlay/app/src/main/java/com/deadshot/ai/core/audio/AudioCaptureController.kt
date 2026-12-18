package com.deadshot.ai.core.audio

import android.content.Context
import android.content.Intent
import android.os.Build

/** Explicit owner-action entry points for the visible microphone foreground service. */
object AudioCaptureController {
    @Volatile
    var isActive: Boolean = false
        private set

    internal fun markActive(active: Boolean) {
        isActive = active
    }

    fun start(context: Context) {
        val intent = Intent(context, DeadshotAudioCaptureService::class.java)
            .setAction(DeadshotAudioCaptureService.ACTION_START)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    fun stop(context: Context) {
        isActive = false
        context.stopService(Intent(context, DeadshotAudioCaptureService::class.java))
    }
}
