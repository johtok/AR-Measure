package com.hanif.armeasurearea

import android.hardware.Sensor
import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay

private enum class Mode(val label: String, val hint: String) {
    LENGTH("Length", "Aim at both endpoints"),
    HEIGHT("Height", "Aim at the bottom and top"),
    AREA("Area", "Mark corners in boundary order"),
    CENTER("Center", "Mark corners to find their area center")
}
private data class FrameInfo(val timestamp: Long, val receivedAt: Long, val luma: Int)

@Composable
fun MeasureScreen(activity: MainActivity, cameraGranted: Boolean, imu: ImuCapture, requestCamera: () -> Unit) {
    var mode by remember { mutableStateOf(Mode.CENTER) }
    var showInfo by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var frame by remember { mutableStateOf<FrameInfo?>(null) }
    var imuReady by remember { mutableStateOf(false) }
    val latest = remember { AtomicReference<FrameInfo?>(null) }
    val accent = Color(0xFF8CE5D1)
    MaterialTheme(colorScheme = darkColorScheme(primary = accent, surface = Color(0xFF182321))) {
        LaunchedEffect(cameraGranted) {
            while (true) {
                val now = SystemClock.elapsedRealtimeNanos()
                frame = latest.get()?.takeIf { now - it.receivedAt in 0L..1_000_000_000L }
                val recent = imu.snapshot().filter { now - it.timeNanos in 0L..1_000_000_000L }
                imuReady = recent.any { it.type == Sensor.TYPE_ACCELEROMETER } &&
                    recent.any { it.type == Sensor.TYPE_GYROSCOPE }
                delay(200)
            }
        }
        Box(Modifier.fillMaxSize().background(Color(0xFF101716))) {
            if (cameraGranted) {
                CameraFeed(activity, latest, { cameraError = it })
            }
            Canvas(Modifier.fillMaxSize()) {
                val r = 12.dp.toPx()
                val gap = 5.dp.toPx()
                val center = this.center
                for (d in listOf(Offset(1f, 0f), Offset(-1f, 0f), Offset(0f, 1f), Offset(0f, -1f))) {
                    drawLine(Color.White, center + d * gap, center + d * r, 2.dp.toPx(), StrokeCap.Round)
                }
                drawCircle(accent, radius = 2.dp.toPx(), center = center)
            }
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xE6182321), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(horizontal = 15.dp, vertical = 9.dp)) {
                            Text("Measure", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("v0.2 · local capture", color = accent, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    FilledTonalButton(onClick = { showInfo = true }) { Text("Status") }
                }
                Spacer(Modifier.height(12.dp))
                Surface(color = Color(0xE6182321), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(when {
                            !cameraGranted -> "Camera access needed"
                            cameraError != null -> cameraError!!
                            frame == null -> "Waiting for camera"
                            frame!!.luma < 40 -> "Too dark — try more light"
                            !imuReady -> "Waiting for motion sensors"
                            else -> "Camera and motion sensors ready"
                        }, fontWeight = FontWeight.Medium)
                        Text("Metric tracking not available yet", color = Color(0xFFB8C5C1),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.weight(1f))
                if (!cameraGranted) {
                    Button(onClick = requestCamera, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Enable camera")
                    }
                }
                Spacer(Modifier.weight(1f))
                Surface(color = Color(0xF0182321), shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mode.hint, style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Mode.entries.forEach { item ->
                                FilterChip(selected = mode == item, onClick = { mode = item }, label = {
                                    Text(item.label, style = MaterialTheme.typography.labelMedium)
                                })
                            }
                        }
                        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text("Place point · tracking required")
                        }
                        Text("No estimated distances until scale and pose are valid.",
                            style = MaterialTheme.typography.labelSmall, color = Color(0xFFB8C5C1),
                            modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }
        if (showInfo) AlertDialog(onDismissRequest = { showInfo = false },
            title = { Text("Measurement readiness") },
            text = { Text("Camera: ${if (frame != null) "receiving frames" else "not ready"}\nMotion sensors: ${if (imuReady) "receiving samples" else "not ready"}\nDepth and position: not implemented\nAll capture stays on device.") },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Close") } })
    }
}

@Composable
private fun CameraFeed(activity: MainActivity, latest: AtomicReference<FrameInfo?>, onError: (String?) -> Unit) {
    val context = LocalContext.current
    val view = remember { PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
    } }
    val errorCallback by rememberUpdatedState(onError)
    AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
    DisposableEffect(activity, view) {
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        val preview = Preview.Builder().build().apply { setSurfaceProvider(view.surfaceProvider) }
        val analyzer = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
        var disposed = false
        var provider: ProcessCameraProvider? = null
        analyzer.setAnalyzer(executor) { image ->
            try {
                val buffer = image.planes[0].buffer
                val start = buffer.position()
                val end = buffer.limit()
                var sum = 0
                var count = 0
                for (i in start until end step 127) {
                    sum += buffer.get(i).toInt() and 255
                    count++
                }
                if (count > 0) latest.set(FrameInfo(image.imageInfo.timestamp,
                    SystemClock.elapsedRealtimeNanos(), sum / count))
            } finally { image.close() }
        }
        future.addListener({
            if (!disposed) {
                try {
                    provider = future.get()
                    provider!!.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, preview, analyzer)
                    errorCallback(null)
                } catch (e: Exception) {
                    errorCallback("Camera unavailable")
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            analyzer.clearAnalyzer()
            provider?.unbind(preview, analyzer)
            executor.shutdown()
            latest.set(null)
        }
    }
}
