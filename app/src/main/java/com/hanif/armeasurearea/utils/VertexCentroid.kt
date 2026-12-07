package com.hanif.armeasurearea.utils

data class Point3(val x: Float, val y: Float, val z: Float)

/** Equal-weight centroid of selected vertices (not an area-weighted polygon centroid). */
fun vertexCentroid(points: List<Point3>): Point3? {
    if (points.isEmpty()) return null
    return Point3(
        points.map { it.x.toDouble() }.average().toFloat(),
        points.map { it.y.toDouble() }.average().toFloat(),
        points.map { it.z.toDouble() }.average().toFloat()
    )
}
