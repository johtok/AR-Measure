package com.hanif.armeasurearea.utils;
import org.junit.Test;
import static org.junit.Assert.*;

public class CentroidMathTest {
    @Test public void horizontalRectangle() {
        assertArrayEquals(new double[]{2,3,1}, CentroidMath.polygonCenter(new double[][]{
            {0,3,0},{4,3,0},{4,3,2},{0,3,2}}), 1e-9);
    }
    @Test public void verticalTriangle() {
        assertArrayEquals(new double[]{2,1,2}, CentroidMath.polygonCenter(new double[][]{
            {2,0,0},{2,3,0},{2,0,6}}), 1e-9);
    }
    @Test public void concaveL() {
        assertArrayEquals(new double[]{5.0/6,0,5.0/6}, CentroidMath.polygonCenter(new double[][]{
            {0,0,0},{2,0,0},{2,0,1},{1,0,1},{1,0,2},{0,0,2}}), 1e-9);
    }
    @Test public void arbitrary3DPoints() {
        assertArrayEquals(new double[]{2,3,4}, CentroidMath.pointCenter(new double[][]{
            {0,1,2},{4,5,6}}), 1e-9);
    }
    @Test public void collinearPoints() {
        assertNull(CentroidMath.polygonCenter(new double[][]{{0,0,0},{1,0,0},{2,0,0}}));
    }
}
