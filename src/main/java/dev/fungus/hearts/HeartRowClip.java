package dev.fungus.hearts;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

public record HeartRowClip(Matrix4fc projection, Matrix4fc view, boolean zeroToOneDepth) {
    private static final Map<Object, Matrix4f> UPLOADED = new WeakHashMap<>();
    private static final double HALF_WIDTH = -HeartLayout.left(HeartLayout.PER_ROW);
    // 32 float roundoff units guard the pose and both shader products, including cancellation.
    private static final double FLOAT_GUARD = 0x1p-19;

    public static void uploaded(Object slice, Matrix4fc projection) {
        UPLOADED.computeIfAbsent(slice, key -> new Matrix4f()).set(projection);
    }

    static HeartRowClip current() {
        Matrix4f projection = UPLOADED.get(RenderSystem.getProjectionMatrixBuffer());
        return projection == null ? null
                : new HeartRowClip(projection, RenderSystem.getModelViewStack(), HeartPlatform.zeroToOneDepth());
    }

    record Rows(double first, double last) {
        static final Rows ALL = new Rows(0, Double.POSITIVE_INFINITY);
        static final Rows NONE = new Rows(1, 0);
    }

    Rows rows(Matrix4fc pose, int spacing) {
        // RenderTypes.text uses ProjMat * ModelViewMat * vec4(Position, 1), with no view offset.
        Matrix4d matrix = new Matrix4d(projection).mul(new Matrix4d(view)).mul(new Matrix4d(pose));
        Matrix4d magnitude = absolute(projection).mul(absolute(view)).mul(absolute(pose));
        double first = 0;
        double last = Double.POSITIVE_INFINITY;
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                int w = axis == 2 && sign == 1 && zeroToOneDepth ? 0 : 1;
                double x = plane(matrix, axis, sign, w, 0);
                double y = plane(matrix, axis, sign, w, 1);
                double origin = plane(matrix, axis, sign, w, 3);
                double guardY = FLOAT_GUARD * plane(magnitude, axis, 1, w, 1);

                // A row has at most ten 9px sprites. Allow -2px regen, +1px jitter, and full sprite height.
                // The upper bound on the plane at every vertex in row r is intercept + slope*r.
                double intercept = origin - 12 * y + Math.abs(x) * HALF_WIDTH + Math.max(-2 * y, 10 * y)
                        + FLOAT_GUARD * (plane(magnitude, axis, 1, w, 0) * HALF_WIDTH
                        + plane(magnitude, axis, 1, w, 3)) + guardY * 14 + Float.MIN_NORMAL;
                double slope = spacing * (guardY - y);
                if (!Double.isFinite(intercept) || !Double.isFinite(slope)) return Rows.ALL;
                if (slope > 0) first = Math.max(first, Math.ceil(Math.nextDown(-intercept / slope)));
                else if (slope < 0) last = Math.min(last, Math.floor(Math.nextUp(-intercept / slope)));
                else if (intercept < 0) return Rows.NONE;
            }
        }
        return first > last || !Double.isFinite(first) ? Rows.NONE : new Rows(first, last);
    }

    private static double plane(Matrix4d matrix, int axis, int sign, int w, int column) {
        return w * matrix.get(column, 3) + sign * matrix.get(column, axis);
    }

    private static Matrix4d absolute(Matrix4fc matrix) {
        Matrix4d result = new Matrix4d();
        for (int column = 0; column < 4; column++) {
            for (int row = 0; row < 4; row++) result.set(column, row, Math.abs(matrix.get(column, row)));
        }
        return result;
    }
}
