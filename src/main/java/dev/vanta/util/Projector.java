package dev.vanta.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Draws world-space shapes as 2D screen overlays, avoiding the world render pipeline. */
public final class Projector {
    public static float zoom = 1f;
    public static float fov = 70f;

    private Projector() {}

    /** Returns {right, up, forward} of a world point relative to the camera. */
    private static double[] view(Vec3d point) {
        Camera cam = MinecraftClient.getInstance().gameRenderer.getCamera();
        double yaw = Math.toRadians(cam.getYaw()), pitch = Math.toRadians(cam.getPitch());
        Vec3d f = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        Vec3d r = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d u = r.crossProduct(f);
        Vec3d d = point.subtract(cam.getCameraPos());
        return new double[] {d.dotProduct(r), d.dotProduct(u), d.dotProduct(f)};
    }

    /** Screen position {x, y}, or null when the point is behind the camera. */
    public static float[] project(DrawContext ctx, Vec3d point) {
        double[] v = view(point);
        if (v[2] < 0.1) return null;
        double focal = (ctx.getScaledWindowHeight() / 2.0) / Math.tan(Math.toRadians(fov) / 2.0);
        return new float[] {
                (float) (ctx.getScaledWindowWidth() / 2.0 + v[0] / v[2] * focal),
                (float) (ctx.getScaledWindowHeight() / 2.0 - v[1] / v[2] * focal)
        };
    }

    /** Screen-space bounding rectangle {minX, minY, maxX, maxY}, or null if any corner is behind. */
    public static float[] bounds(DrawContext ctx, Box b) {
        float[] out = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i < 8; i++) {
            float[] p = project(ctx, new Vec3d((i & 1) == 0 ? b.minX : b.maxX,
                    (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ));
            if (p == null) return null;
            out[0] = Math.min(out[0], p[0]);
            out[1] = Math.min(out[1], p[1]);
            out[2] = Math.max(out[2], p[0]);
            out[3] = Math.max(out[3], p[1]);
        }
        return out;
    }

    public static void box(DrawContext ctx, Box b, int color) {
        float[] r = bounds(ctx, b);
        if (r == null) return;
        int x1 = (int) r[0], y1 = (int) r[1], x2 = (int) r[2], y2 = (int) r[3];
        ctx.fill(x1, y1, x2 + 1, y1 + 1, color);
        ctx.fill(x1, y2, x2 + 1, y2 + 1, color);
        ctx.fill(x1, y1, x1 + 1, y2 + 1, color);
        ctx.fill(x2, y1, x2 + 1, y2 + 1, color);
    }

    /** Line from the bottom centre of the screen towards a world point, including points behind. */
    public static void tracer(DrawContext ctx, Vec3d target, int color) {
        float cx = ctx.getScaledWindowWidth() / 2f, cy = ctx.getScaledWindowHeight() / 2f;
        float[] p = project(ctx, target);
        if (p == null) {
            double[] v = view(target);
            double len = Math.max(1e-4, Math.hypot(v[0], v[1]));
            float reach = cx + cy;
            p = new float[] {(float) (cx + v[0] / len * reach), (float) (cy - v[1] / len * reach)};
        }
        float x = cx, y = ctx.getScaledWindowHeight();
        float dx = p[0] - x, dy = p[1] - y;
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.rotate((float) Math.atan2(dy, dx));
        ctx.fill(0, 0, (int) Math.min(Math.hypot(dx, dy), 4000), 1, color);
        matrices.popMatrix();
    }
}
