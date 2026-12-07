package com.hanif.armeasurearea

import com.hanif.armeasurearea.utils.Point3
import com.hanif.armeasurearea.utils.vertexCentroid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VertexCentroidTest {
    @Test fun empty() { assertNull(vertexCentroid(emptyList())) }
    @Test fun midpoint() {
        assertEquals(Point3(1f, 2f, 3f), vertexCentroid(listOf(Point3(0f, 0f, 0f), Point3(2f, 4f, 6f))))
    }
    @Test fun nonCoplanarVertices() {
        assertEquals(Point3(1f, 2f, 3f), vertexCentroid(listOf(
            Point3(0f, 0f, 0f), Point3(4f, 0f, 0f), Point3(0f, 8f, 0f), Point3(0f, 0f, 12f)
        )))
    }
}
