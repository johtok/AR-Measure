package com.hanif.armeasurearea.engine

import com.hanif.armeasurearea.ImuSample

/** Sensor-space calibration, not yet adapted to the analysis buffer or corrected for distortion. */
data class CameraCalibration(val intrinsic: FloatArray?, val activeArray: IntArray?,
    val lensPoseRotation: FloatArray?, val lensPoseTranslation: FloatArray?)

/** Owned RGB buffer, in tightly packed RGB and sensor orientation. No ImageProxy survives capture. */
data class FrameInput(
    val timeNanos: Long,
    val width: Int,
    val height: Int,
    val rgb: ByteArray,
    val rotationDegrees: Int,
    val sensorToBuffer: FloatArray,
    val imu: List<ImuSample>,
    val synchronizedClock: Boolean,
    val calibration: CameraCalibration?
) {
    init { require(width > 0 && height > 0 && rgb.size.toLong() == width.toLong()*height*3) }
}

/** Model-specific preprocessing, Vulkan execution and metric calibration remain backend responsibilities. */
interface DepthBackend : AutoCloseable {
    fun infer(frame: FrameInput): DepthField
}

data class DepthField(val width: Int, val height: Int, val z: FloatArray, val confidence: FloatArray,
    val scale: Scale) {
    init { require(width > 0 && height > 0 && z.size == width*height && confidence.size == z.size) }
}
