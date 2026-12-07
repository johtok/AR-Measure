package com.hanif.armeasurearea.engine

import kotlin.math.sqrt

data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(v: Vec3) = Vec3(x + v.x, y + v.y, z + v.z)
    operator fun minus(v: Vec3) = Vec3(x - v.x, y - v.y, z - v.z)
    operator fun times(k: Double) = Vec3(x * k, y * k, z * k)
    fun norm() = sqrt(x*x + y*y + z*z)
    fun finite() = x.isFinite() && y.isFinite() && z.isFinite()
}

/** Calibrated pixel coordinates in the original sensor-oriented image buffer. */
data class Pinhole(val fx: Double, val fy: Double, val cx: Double, val cy: Double) {
    fun unproject(u: Double, v: Double, z: Double): Vec3? {
        if (!listOf(fx, fy, cx, cy, u, v, z).all { it.isFinite() } || fx <= 0 || fy <= 0 || z <= 0) return null
        return Vec3((u-cx)*z/fx, (v-cy)*z/fy, z)
    }
}

/** World-from-camera transform: rotation row-major, translation in metres. */
data class MetricPose(val r: List<Double>, val t: Vec3) {
    init { require(r.size == 9 && r.all { it.isFinite() } && t.finite()) }
    fun world(p: Vec3) = Vec3(r[0]*p.x+r[1]*p.y+r[2]*p.z,
        r[3]*p.x+r[4]*p.y+r[5]*p.z, r[6]*p.x+r[7]*p.y+r[8]*p.z) + t
}

enum class Scale { UNKNOWN, METRIC }
data class DepthSample(val z: Double, val confidence: Double, val scale: Scale)

/** Never convert relative depth into a physical measurement. */
fun pointInWorld(u: Double, v: Double, depth: DepthSample, k: Pinhole, pose: MetricPose): Vec3? {
    if (depth.scale != Scale.METRIC || !depth.confidence.isFinite() || depth.confidence !in 0.8..1.0) return null
    return k.unproject(u,v,depth.z)?.let(pose::world)
}

fun distance(a: Vec3, b: Vec3): Double = (a-b).norm()
