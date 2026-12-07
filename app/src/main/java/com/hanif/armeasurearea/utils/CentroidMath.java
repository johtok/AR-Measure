package com.hanif.armeasurearea.utils;

/** Geometry in a metric world coordinate system, in metres. */
public final class CentroidMath {
    private CentroidMath() {}

    public static double[] pointCenter(double[][] p) {
        if (p.length == 0) return null;
        double[] c = new double[3];
        for (double[] v : p) for (int k = 0; k < 3; k++) c[k] += v[k] / p.length;
        return c;
    }

    /** Area centroid of a simple planar polygon, entered in boundary order.
     * Returns null for degenerate or measurably non-planar input.
     */
    public static double[] polygonCenter(double[][] p) {
        if (p.length < 3) return null;
        double[] origin = p[0], normal = new double[3];
        // Signed triangle fan also handles concave polygons.
        for (int i = 1; i < p.length - 1; i++) {
            double[] cross = cross(sub(p[i], origin), sub(p[i+1], origin));
            for (int k = 0; k < 3; k++) normal[k] += cross[k];
        }
        double norm = Math.sqrt(dot(normal, normal));
        if (norm < 1e-8) return null;
        for (int k = 0; k < 3; k++) normal[k] /= norm;
        // Reject points more than 5 cm out of the polygon plane.
        for (double[] v : p) if (Math.abs(dot(sub(v, origin), normal)) > .05) return null;
        double total = 0;
        double[] c = new double[3];
        for (int i = 1; i < p.length-1; i++) {
            double weight = dot(cross(sub(p[i], origin), sub(p[i+1], origin)), normal);
            total += weight;
            for (int k = 0; k < 3; k++)
                c[k] += weight * (origin[k] + p[i][k] + p[i+1][k]) / 3;
        }
        if (Math.abs(total) < 1e-8) return null;
        for (int k = 0; k < 3; k++) c[k] /= total;
        return c;
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[]{a[0]-b[0], a[1]-b[1], a[2]-b[2]};
    }
    private static double dot(double[] a, double[] b) {
        return a[0]*b[0]+a[1]*b[1]+a[2]*b[2];
    }
    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1]*b[2]-a[2]*b[1], a[2]*b[0]-a[0]*b[2], a[0]*b[1]-a[1]*b[0]};
    }
}
