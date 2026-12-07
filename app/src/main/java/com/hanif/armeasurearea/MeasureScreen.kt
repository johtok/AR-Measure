package com.hanif.armeasurearea

import android.hardware.Sensor
import android.os.SystemClock
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import android.hardware.camera2.CameraCharacteristics
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import com.hanif.armeasurearea.engine.FrameInput
import com.hanif.armeasurearea.engine.CameraCalibration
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
    val engineInput = remember { AtomicReference<FrameInput?>(null) }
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
                CameraFeed(activity, imu, latest, engineInput, { cameraError = it })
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
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Image(painterResource(R.drawable.measure_mark), contentDescription = null, modifier = Modifier.size(40.dp))
                            Column {
                                Text("Measure", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                Text("v0.2 · local capture", color = accent, style = MaterialTheme.typography.labelSmall)
                            }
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

@androidx.annotation.OptIn(markerClass = [ExperimentalCamera2Interop::class])
@Composable
private fun CameraFeed(activity: MainActivity, imu: ImuCapture, latest: AtomicReference<FrameInfo?>, engineInput: AtomicReference<FrameInput?>, onError: (String?) -> Unit) {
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
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).build()
        val realTimeClock = java.util.concurrent.atomic.AtomicBoolean(false)
        val calibration = AtomicReference<CameraCalibration?>(null)
        var lastCopied = 0L
        var disposed = false
        var provider: ProcessCameraProvider? = null
        analyzer.setAnalyzer(executor) { image ->
            try {
                // Sample at most 5 Hz while the model backend is absent, so preview stays responsive.
                val now = SystemClock.elapsedRealtimeNanos()
                if (now - lastCopied < 200_000_000L) return@setAnalyzer
                lastCopied = now
                val plane = image.planes[0]
                val buffer = plane.buffer
                val offset = buffer.position()
                val width = image.width
                val height = image.height
                val rgb = ByteArray(width * height * 3)
                var cursor = 0
                var lumaSum = 0L
                for (y in 0 until height) for (x in 0 until width) {
                    val i = offset + y * plane.rowStride + x * plane.pixelStride
                    if (i + 2 >= buffer.limit()) return@setAnalyzer
                    val r = buffer.get(i)
                    val g = buffer.get(i+1)
                    val b = buffer.get(i+2)
                    rgb[cursor++] = r; rgb[cursor++] = g; rgb[cursor++] = b
                    lumaSum += ((r.toInt() and 255) * 54 + (g.toInt() and 255) * 183 + (b.toInt() and 255) * 19) / 256
                }
                val t = image.imageInfo.timestamp
                val matrix = FloatArray(9).also { image.imageInfo.sensorToBufferTransformMatrix.getValues(it) }
                val synced = realTimeClock.get()
                val samples = if (synced) imu.snapshot().filter { it.timeNanos in (t-250_000_000L)..t } else emptyList()
                engineInput.set(FrameInput(t, width, height, rgb, image.imageInfo.rotationDegrees,
                    matrix, samples, synced, calibration.get()))
                latest.set(FrameInfo(t, now, (lumaSum/(width.toLong()*height)).toInt()))
            } finally { image.close() }
        }
        future.addListener({
            if (!disposed) {
                try {
                    provider = future.get()
                    val camera = provider!!.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, preview, analyzer)
                    val info = Camera2CameraInfo.from(camera.cameraInfo)
                    val source = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE)
                    val active = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PRE_CORRECTION_ACTIVE_ARRAY_SIZE)
                    calibration.set(CameraCalibration(
                        info.getCameraCharacteristic(CameraCharacteristics.LENS_INTRINSIC_CALIBRATION),
                        active?.let { intArrayOf(it.left,it.top,it.right,it.bottom) },
                        info.getCameraCharacteristic(CameraCharacteristics.LENS_POSE_ROTATION),
                        info.getCameraCharacteristic(CameraCharacteristics.LENS_POSE_TRANSLATION)))
                    realTimeClock.set(source == CameraCharacteristics.SENSOR_INFO_TIMESTAMP_SOURCE_REALTIME)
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
            engineInput.set(null)
        }
    }
}
