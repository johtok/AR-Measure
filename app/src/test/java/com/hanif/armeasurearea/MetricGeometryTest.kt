package com.hanif.armeasurearea

import com.hanif.armeasurearea.engine.*
import org.junit.Assert.*
import org.junit.Test

class MetricGeometryTest {
    private val k = Pinhole(100.0,100.0,50.0,50.0)
    private val pose = MetricPose(listOf(1.0,0.0,0.0,0.0,1.0,0.0,0.0,0.0,1.0),Vec3(1.0,0.0,0.0))
    @Test fun metricProjection() {
        val p = pointInWorld(100.0,50.0,DepthSample(2.0,0.95,Scale.METRIC),k,pose)
        assertEquals(Vec3(2.0,0.0,2.0),p)
    }
    @Test fun relativeDepthRejected() {
        assertNull(pointInWorld(50.0,50.0,DepthSample(2.0,0.99,Scale.UNKNOWN),k,pose))
    }
    @Test fun weakAndInvalidDepthRejected() {
        assertNull(pointInWorld(50.0,50.0,DepthSample(2.0,0.4,Scale.METRIC),k,pose))
        assertNull(pointInWorld(50.0,50.0,DepthSample(Double.NaN,0.95,Scale.METRIC),k,pose))
    }
}
