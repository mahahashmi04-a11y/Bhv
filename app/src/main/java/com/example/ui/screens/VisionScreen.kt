package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.PermissionSnapshot
import com.example.data.GhostlySettings
import com.example.ui.VisionUiState
import com.example.ui.components.SpectralGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EtherealViolet
import com.example.ui.theme.GhostHairline
import com.example.ui.theme.GhostIce
import com.example.ui.theme.GhostMist
import com.example.ui.theme.GhostObsidian
import com.example.ui.theme.GhostSurfaceElevated
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalRose
import com.example.ui.theme.SpectralCyan
import java.io.ByteArrayOutputStream

@Composable
fun VisionScreen(
    settings: GhostlySettings,
    permissions: PermissionSnapshot,
    visionState: VisionUiState,
    onRequestCameraPermission: () -> Unit,
    onToggleFacing: () -> Unit,
    onAnalyzeFrame: (String, ByteArray) -> Unit,
    onCaptureError: (String) -> Unit,
    onClearResult: () -> Unit,
    onGoToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var prompt by remember { mutableStateOf("What do you see right now?") }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GhostObsidian)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Live Vision", style = MaterialTheme.typography.headlineLarge, color = GhostIce)
                Text("Ghostly sees through your camera via Gemini & Groq", style = MaterialTheme.typography.bodySmall, color = GhostMist)
            }
            StatusPill(
                label = if (visionState.isAnalyzing) "Analyzing" else if (permissions.hasCamera) "Live Eye" else "Locked",
                color = if (permissions.hasCamera) SignalEmerald else SignalRose,
                pulsing = visionState.isAnalyzing
            )
        }

        if (!permissions.hasCamera) {
            SpectralGlassCard(
                borderBrush = Brush.linearGradient(listOf(SpectralCyan.copy(alpha = 0.5f), EtherealViolet.copy(alpha = 0.4f)))
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(10.dp))
                Text("Allow Camera Access", style = MaterialTheme.typography.titleLarge, color = GhostIce)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Camera frames are captured only when you tap See & Ask, then sent to your configured Gemini or Groq API key.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GhostMist
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onRequestCameraPermission,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SpectralCyan, contentColor = GhostObsidian),
                    modifier = Modifier.testTag("vision_enable_camera_button")
                ) {
                    Text("Enable Camera")
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.5.dp,
                        Brush.linearGradient(listOf(SpectralCyan.copy(alpha = 0.8f), EtherealViolet.copy(alpha = 0.7f))),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                val previewView = remember {
                    PreviewView(context).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                }
                AndroidView(
                    factory = { previewView },
                    modifier = Modifier.fillMaxSize()
                )

                DisposableEffect(visionState.useFrontCamera, lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val selector = if (visionState.useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                    }
                }

                // Flip Camera Button
                Surface(
                    onClick = onToggleFacing,
                    shape = CircleShape,
                    color = GhostObsidian.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GhostIce.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .size(48.dp)
                        .testTag("vision_flip_camera_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Cameraswitch,
                            contentDescription = "Switch front or rear camera",
                            tint = GhostIce,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Subtle bottom label
                Surface(
                    shape = CircleShape,
                    color = GhostObsidian.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = if (visionState.useFrontCamera) "Front Camera" else "Rear Camera",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpectralCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Ask about what Ghostly sees") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vision_prompt_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SpectralCyan,
                    unfocusedBorderColor = GhostHairline,
                    focusedContainerColor = GhostSurfaceElevated,
                    unfocusedContainerColor = GhostSurfaceElevated,
                    focusedTextColor = GhostIce,
                    unfocusedTextColor = GhostIce
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Describe scene", "Read text", "What am I holding?").forEach { chip ->
                    Surface(
                        onClick = { prompt = chip },
                        shape = RoundedCornerShape(12.dp),
                        color = GhostSurfaceElevated,
                        border = BorderStroke(1.dp, GhostHairline),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                            Text(chip, style = MaterialTheme.typography.labelSmall, color = GhostIce, maxLines = 1)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (!settings.hasAnyKey) {
                        onGoToSettings()
                        return@Button
                    }
                    imageCapture.takePicture(
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageCapturedCallback() {
                            override fun onCaptureSuccess(image: ImageProxy) {
                                val jpeg = imageProxyToCompressedJpeg(image)
                                image.close()
                                if (jpeg != null) {
                                    onAnalyzeFrame(prompt, jpeg)
                                } else {
                                    onCaptureError("Could not process camera frame. Try again.")
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                onCaptureError("Camera capture failed: ${exception.localizedMessage ?: "try again"}")
                            }
                        }
                    )
                },
                enabled = !visionState.isAnalyzing,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SpectralCyan,
                    contentColor = GhostObsidian
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("vision_analyze_button")
            ) {
                if (visionState.isAnalyzing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = GhostObsidian
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Analyzing frame…", style = MaterialTheme.typography.titleMedium)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (settings.hasAnyKey) "See & Ask" else "Add API Key First",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }

        if (visionState.error != null) {
            SpectralGlassCard(
                borderBrush = Brush.linearGradient(listOf(SignalRose.copy(alpha = 0.6f), GhostHairline)),
                backgroundColor = SignalRose.copy(alpha = 0.08f)
            ) {
                Text(visionState.error, style = MaterialTheme.typography.bodyMedium, color = SignalRose)
            }
        }

        if (visionState.lastAnswer.isNotBlank()) {
            SpectralGlassCard(
                borderBrush = Brush.linearGradient(listOf(SpectralCyan.copy(alpha = 0.6f), EtherealViolet.copy(alpha = 0.4f)))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("VISUAL READOUT", style = MaterialTheme.typography.labelMedium, color = SpectralCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (visionState.lastProvider.isNotBlank()) {
                            StatusPill(label = visionState.lastProvider, color = EtherealViolet)
                        }
                        Surface(
                            onClick = onClearResult,
                            shape = RoundedCornerShape(10.dp),
                            color = GhostSurfaceElevated,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall, color = GhostMist)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(visionState.lastAnswer, style = MaterialTheme.typography.bodyLarge, color = GhostIce)
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

private fun imageProxyToCompressedJpeg(image: ImageProxy): ByteArray? {
    return runCatching {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val matrix = Matrix().apply { postRotate(image.imageInfo.rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        val maxW = 640
        val scaled = if (rotated.width > maxW) {
            val h = (rotated.height.toFloat() / rotated.width * maxW).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, maxW, h, true)
        } else {
            rotated
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
        if (scaled !== rotated) scaled.recycle()
        if (rotated !== raw) rotated.recycle()
        raw.recycle()
        out.toByteArray()
    }.getOrNull()
}
