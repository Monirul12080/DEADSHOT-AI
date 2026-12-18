package com.deadshot.ai

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deadshot.ai.core.brain.DataSensitivity
import com.deadshot.ai.core.brain.ModelImage
import com.deadshot.ai.core.brain.ModelRequest
import com.deadshot.ai.core.brain.ProviderMode
import com.deadshot.ai.core.device.OneShotScreenCaptureService
import com.deadshot.ai.core.device.OneShotScreenCaptureSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Owner-consented one-frame preview; cloud transfer always requires a second explicit tap. */
@Composable
internal fun OneShotScreenVisionCard(runtime: DeadshotRuntime, onProviderSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projectionManager = remember(context) {
        requireNotNull(context.getSystemService(MediaProjectionManager::class.java))
    }
    var capturedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var captureBusy by remember { mutableStateOf(false) }
    var analysisBusy by remember { mutableStateOf(false) }
    var projectorDownloadBusy by remember { mutableStateOf(false) }
    var projectorRefreshToken by remember { mutableStateOf(0) }
    var status by remember { mutableStateOf("") }

    val qwenModelInstalled = runtime.localModel.isQwen35Installed
    val projectorInstalled = remember(projectorRefreshToken) {
        runtime.localModel.isQwen35VisionInstalled
    }

    val captureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            capturedBytes?.fill(0)
            capturedBytes = null
            captureBusy = true
            status = "Android approved capture. Switch to the target app; one frame is captured after a 5-second countdown."
            val intent = Intent(context, OneShotScreenCaptureService::class.java).apply {
                action = OneShotScreenCaptureService.ACTION_CAPTURE
                putExtra(OneShotScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(OneShotScreenCaptureService.EXTRA_RESULT_DATA, data)
            }
            runCatching { context.startForegroundService(intent) }.onFailure { error ->
                captureBusy = false
                status = "Could not start one-shot capture: " + (error.message ?: "service unavailable")
            }
        } else {
            captureBusy = false
            status = "Screen capture cancelled. No image was captured."
        }
    }

    DisposableEffect(context) {
        OneShotScreenCaptureSession.onResult = { result ->
            Handler(Looper.getMainLooper()).post {
                captureBusy = false
                result.fold(
                    onSuccess = { bytes ->
                        capturedBytes?.fill(0)
                        capturedBytes = bytes
                        status = "One frame captured. It remains in memory until discarded or explicitly sent."
                    },
                    onFailure = { error -> status = "Capture failed: " + (error.message ?: "unknown error") }
                )
            }
        }
        onDispose {
            OneShotScreenCaptureSession.onResult = null
            runCatching { context.stopService(Intent(context, OneShotScreenCaptureService::class.java)) }
            capturedBytes?.fill(0)
            capturedBytes = null
        }
    }

    val preview: Bitmap? = remember(capturedBytes) {
        capturedBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
    }
    DisposableEffect(preview) {
        onDispose { preview?.recycle() }
    }

    val localVisionReady = runtime.localModel.isQwen35VisionLoaded
    val qwenCloudReady = runtime.brain.health().optionalOnlineModelReady &&
        runtime.configuration.allowPersonalData()

    fun analyzeCapturedImage(mode: ProviderMode) {
        val bytes = capturedBytes?.copyOf()
        if (bytes == null) {
            status = "Capture a fresh screen frame first."
            return
        }
        val providerLabel = if (mode == ProviderMode.LOCAL_ONLY) "LOCAL QWEN" else "QWEN CLOUD"
        analysisBusy = true
        status = if (mode == ProviderMode.LOCAL_ONLY) {
            "Analyzing this image locally with Qwen3.5. The screenshot stays on this device."
        } else {
            "Sending only this approved image to Qwen Cloud. Personal-data transfer is separately enabled."
        }
        scope.launch {
            val result = try {
                runtime.brain.generate(
                    ModelRequest(
                        prompt = "Analyze this owner-approved Android screen capture. Describe only what is visible and explain likely next steps. Do not reproduce passwords, one-time codes, payment details, private identifiers or other secrets; warn if sensitive content is visible. Clearly state uncertainty.",
                        sensitivity = DataSensitivity.PERSONAL,
                        image = ModelImage("image/jpeg", bytes),
                        providerMode = mode
                    )
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            } finally {
                // Wipe both the request copy and the preview buffer even when the UI scope is cancelled.
                bytes.fill(0)
                capturedBytes?.fill(0)
                capturedBytes = null
                analysisBusy = false
            }
            status = result.fold(
                onSuccess = { "$providerLabel SCREEN ANALYSIS\n" + it.text },
                onFailure = { "$providerLabel SCREEN ANALYSIS FAILED\n" + (it.message ?: "No permitted image-capable provider.") }
            )
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191F)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ONE-TIME VISUAL SCREEN INSPECTION", color = Color(0xFFD6D9E0), fontSize = 11.sp)
            Text(
                "Every capture requires Android's system consent. Exactly one frame is captured; no continuous recording, background capture or automatic upload.",
                color = Color(0xFF9DA3AE), fontSize = 10.sp
            )
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !captureBusy && !analysisBusy,
                onClick = {
                    status = "Waiting for Android screen-capture permission…"
                    runCatching { captureLauncher.launch(projectionManager.createScreenCaptureIntent()) }
                        .onFailure { error -> status = "Could not request capture: " + (error.message ?: "permission unavailable") }
                }
            ) { Text(if (captureBusy) "CAPTURING ONE FRAME…" else "CAPTURE SCREEN ONCE") }

            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Owner-approved one-time screen preview",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    contentScale = ContentScale.Fit
                )
                Text("Preview only. This image has not been uploaded.", color = Color(0xFF8ED6B1), fontSize = 10.sp)
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !analysisBusy && localVisionReady,
                    onClick = { analyzeCapturedImage(ProviderMode.LOCAL_ONLY) }
                ) { Text(if (analysisBusy) "ANALYZING…" else "ANALYZE LOCALLY WITH QWEN") }

                if (!projectorInstalled && qwenModelInstalled) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !projectorDownloadBusy && !analysisBusy,
                        onClick = {
                            scope.launch {
                                projectorDownloadBusy = true
                                status = "Downloading and verifying the pinned Qwen Q8_0 vision projector (about 362 MB). The app needs sufficient free storage and will unload the current model safely before installing it."
                                try {
                                    runtime.localModel.downloadQwen35VisionProjector()
                                    projectorRefreshToken++
                                    status = "Qwen vision projector downloaded and SHA-256 verified. Reload Qwen3.5-2B from Local Model Core to activate image analysis."
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (error: Exception) {
                                    status = "Qwen vision-projector installation failed: " + (error.message ?: "unknown error")
                                } finally {
                                    projectorDownloadBusy = false
                                }
                            }
                        }
                    ) {
                        Text(if (projectorDownloadBusy) "DOWNLOADING & VERIFYING…" else "DOWNLOAD & VERIFY QWEN VISION PROJECTOR (≈362 MB)")
                    }
                } else if (projectorInstalled && !localVisionReady) {
                    Text(
                        "Qwen vision projector is installed and hash-verified. Load Qwen3.5-2B from Local Model Core to initialize both together.",
                        color = Color(0xFF8ED6B1), fontSize = 10.sp
                    )
                } else if (!qwenModelInstalled) {
                    Text(
                        "Install the Qwen3.5-2B model from Local Model Core before downloading its separate vision projector.",
                        color = Color(0xFFFFC66D), fontSize = 10.sp
                    )
                }

                if (!localVisionReady) {
                    Text(
                        "Local Qwen vision needs the separately installed Q8_0 mmproj. Open Security → Local Model Core to install it.",
                        color = Color(0xFFFFC66D), fontSize = 10.sp
                    )
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !analysisBusy && qwenCloudReady,
                    onClick = { analyzeCapturedImage(ProviderMode.CLOUD_ONLY) }
                ) { Text(if (analysisBusy) "ANALYZING…" else "ANALYZE WITH QWEN CLOUD") }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !analysisBusy,
                    onClick = {
                        capturedBytes?.fill(0)
                        capturedBytes = null
                        status = "Capture discarded locally. Nothing was uploaded."
                    }
                ) { Text("DISCARD CAPTURE") }
                if (!qwenCloudReady) {
                    Text(
                        "Qwen Cloud analysis requires a connected key and separately enabled personal-data transfer. Local Qwen analysis does not need either.",
                        color = Color(0xFFFFC66D), fontSize = 10.sp
                    )
                    TextButton(onClick = onProviderSettings) { Text("OPEN ONLINE PROVIDER SETTINGS") }
                }
            }
            if (status.isNotBlank()) Text(status, color = Color(0xFF9DA3AE), fontSize = 10.sp)
            Text(
                "Do not capture or send passwords, OTPs, banking/payment information or content you do not want processed by Alibaba Cloud Model Studio. Cloud analysis is separate from local Qwen.",
                color = Color(0xFF9DA3AE), fontSize = 9.sp
            )
        }
    }
}
