package com.hanif.armeasurearea

import com.hanif.armeasurearea.utils.CentroidMath
import org.junit.Assert.*
import org.junit.Test

class CentroidMathTest {
    @Test fun rectangleCenterInVerticalPlane() {
        val p = arrayOf(doubleArrayOf(0.0, 0.0, 2.0), doubleArrayOf(4.0, 0.0, 2.0),
            doubleArrayOf(4.0, 2.0, 2.0), doubleArrayOf(0.0, 2.0, 2.0))
        assertArrayEquals(doubleArrayOf(2.0, 1.0, 2.0), CentroidMath.polygonCenter(p), 1e-9)
    }
    @Test fun collinearPointsHaveNoAreaCenter() {
        assertNull(CentroidMath.polygonCenter(arrayOf(doubleArrayOf(0.0, 0.0, 0.0),
            doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(2.0, 0.0, 0.0))))
    }
}
