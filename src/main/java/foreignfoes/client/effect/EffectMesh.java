package foreignfoes.client.effect;

import com.mojang.blaze3d.vertex.VertexConsumer;
import foreignfoes.EffectConfig;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

// All coordinates are world space. Subtract the camera in double precision before submitting vertices.
final class EffectMesh {
    static final Vec3 UP = new Vec3(0, 1, 0);
    static final Vec3 X = new Vec3(1, 0, 0);
    static final Vec3 Z = new Vec3(0, 0, 1);
    static final double TAU = Math.PI * 2;
    static final int INK = 0x230E35;
    static final int LIGHT = 0xFFF9CF;

    final Vec3 camera;
    final Vec3 right;
    final Vec3 up;
    final int detail;
    private final ClientLevel level;
    private final Matrix4f pose;
    private final VertexConsumer out;
    private final boolean shader;
    private final Long2DoubleOpenHashMap heights = new Long2DoubleOpenHashMap();

    EffectMesh(ClientLevel level, Camera view, Matrix4f pose, MultiBufferSource buffers) {
        this.level = level;
        this.camera = view.getPosition();
        this.right = new Vec3(view.getLeftVector()).scale(-1);
        this.up = new Vec3(view.getUpVector());
        this.pose = pose;
        var type = EffectRenderType.current();
        this.shader = type == EffectRenderType.ENERGY;
        this.out = buffers.getBuffer(type);
        this.detail = EffectConfig.QUALITY.get().ordinal() + 1;
        heights.defaultReturnValue(Double.NaN);
    }

    static int tint(int color, double alpha) {
        return color & 0xffffff | (int) (Mth.clamp(alpha, 0, 1) * 255) << 24;
    }

    private void vertex(Vec3 point, int argb, double u, double v) {
        out.vertex(pose, (float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z))
                .color(argb);
        if (shader) out.uv((float) u, (float) v);
        out.endVertex();
    }

    void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        vertex(a, color, 0, -1);
        vertex(b, color, 0, -1);
        vertex(c, color, 0, -1);
        vertex(d, color, 0, -1);
    }

    void strip(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int start, int end, double u, double v) {
        vertex(a, start, u, 0);
        vertex(b, start, u, 1);
        vertex(c, end, v, 1);
        vertex(d, end, v, 0);
    }

    // Width is a half-width. A perpendicular fallback keeps head-on beams visible.
    void ribbon(Vec3 a, Vec3 b, double width, int start, int end, double scroll) {
        Vec3 n = b.subtract(a).cross(camera.subtract(a)).normalize();
        Vec3 offset = (n.lengthSqr() < 0.1 ? right : n).scale(width);
        strip(a.subtract(offset), a.add(offset), b.add(offset), b.subtract(offset),
                start, end, scroll, scroll + a.distanceTo(b) * 0.5);
    }

    void shard(Vec3 p, Vec3 axis, Vec3 lateral, int color) {
        quad(p.add(axis), p.add(lateral), p.subtract(axis), p.subtract(lateral), color);
    }

    void star(Vec3 p, double size, int color, double opacity) {
        Vec3 h = up.scale(size);
        Vec3 w = right.scale(size);
        shard(p, h, w, tint(color, opacity * 0.24));
        shard(p, h, w.scale(0.19), tint(color, opacity));
        shard(p, w.scale(0.75), h.scale(0.16), tint(LIGHT, opacity));
    }

    // Snap each sampled edge to the closest walkable surface, including slabs and stairs.
    Vec3 ground(Vec3 point) {
        int x = Mth.floor(point.x);
        int z = Mth.floor(point.z);
        int y = Mth.floor(point.y);
        long key = BlockPos.asLong(x, y, z);
        double top = heights.get(key);
        if (Double.isNaN(top)) {
            top = point.y;
            double best = 2.76;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int dy = -3; dy <= 2; dy++) {
                pos.set(x, y + dy, z);
                var shape = level.getBlockState(pos).getCollisionShape(level, pos);
                if (shape.isEmpty()) continue;
                double surface = pos.getY() + shape.max(Direction.Axis.Y);
                double distance = Math.abs(point.y - surface);
                if (distance < best) {
                    best = distance;
                    top = surface;
                }
            }
            heights.put(key, top);
        }
        return new Vec3(point.x, top + 0.048, point.z);
    }

    static Vec3 radial(Vec3 x, Vec3 y, double angle) {
        return x.scale(Math.cos(angle)).add(y.scale(Math.sin(angle)));
    }

    void band(Vec3 center, Vec3 x, Vec3 y, double inner, double outer, double from, double to,
              int color, boolean floor) {
        int steps = Math.max(4, (int) Math.ceil((to - from) * (5 + detail * 2 + outer * 0.65)));
        Vec3 prevIn = null, prevOut = null;
        for (int i = 0; i <= steps; i++) {
            Vec3 axis = radial(x, y, Mth.lerp((double) i / steps, from, to));
            Vec3 in = center.add(axis.scale(inner));
            Vec3 out = center.add(axis.scale(outer));
            if (floor) {
                in = ground(in);
                out = ground(out);
            }
            if (i > 0) quad(prevIn, prevOut, out, in, color);
            prevIn = in;
            prevOut = out;
        }
    }

    void ring(Vec3 center, double radius, double width, int color) {
        band(center, X, Z, Math.max(0, radius - width), radius, 0, TAU, color, true);
    }

    void lane(Vec3 a, Vec3 b, double width, int color) {
        Vec3 side = b.subtract(a).normalize().cross(UP).scale(width);
        int steps = Mth.ceil(a.distanceTo(b) * 2);
        Vec3 last = a;
        for (int i = 1; i <= steps; i++) {
            Vec3 next = a.lerp(b, (double) i / steps);
            quad(ground(last.add(side)), ground(last.subtract(side)),
                    ground(next.subtract(side)), ground(next.add(side)), color);
            last = next;
        }
    }

    // Fill in narrow strips so that the warning follows uneven ground across its whole width.
    void warning(Vec3 p, double inner, double outer, double angle, double half, double charge,
                 int fill, int edge, int highlight) {
        double from = angle - half, to = angle + half;
        int count = Mth.ceil(outer - inner);
        for (int i = 0; i < count; i++) {
            double width = (outer - inner) / count;
            band(p, X, Z, inner + i * width, inner + (i + 1) * width, from, to,
                    tint(fill, 0.15 + charge * 0.18), true);
        }
        band(p, X, Z, outer - 0.21, outer, from, to, tint(edge, 0.89), true);
        band(p, X, Z, outer - 0.095, outer, from, to, tint(highlight, 1), true);
        if (inner > 0) {
            band(p, X, Z, inner, inner + 0.17, from, to, tint(edge, 0.88), true);
            band(p, X, Z, inner, inner + 0.08, from, to, tint(highlight, 1), true);
        }
        if (half < Math.PI) {
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 dir = radial(X, Z, angle + sign * half);
                lane(p.add(dir.scale(inner)), p.add(dir.scale(outer)), 0.05, tint(highlight, 1));
            }
        }
        double sweep = inner + (outer - inner) * charge;
        band(p, X, Z, Math.max(inner, sweep - 0.085), sweep, from, to, tint(LIGHT, 0.96), true);
    }

    void shockwave(Vec3 center, double radius, double height, double angle, double halfAngle,
                   int color, double alpha, double time) {
        int count = 16 + 12 * detail;
        Vec3 base = null, peak = null;
        for (int i = 0; i <= count; i++) {
            double phase = (double) i / count;
            double a = angle + (phase * 2 - 1) * halfAngle;
            Vec3 dir = radial(X, Z, a);
            Vec3 p = ground(center.add(dir.scale(radius)));
            double crest = height * (i % 2 == 0 ? 1 : 0.55);
            Vec3 q = p.add(dir.scale(-0.35 * crest)).add(0, crest, 0);
            if (i > 0) {
                strip(base, peak, q, p, tint(color, alpha * 0.62), tint(color, alpha * 0.62),
                        phase * 5 - time * 0.2, phase * 5 - time * 0.2 + 5.0 / count);
                ribbon(base, p, 0.09, tint(LIGHT, alpha), tint(color, alpha), phase);
            }
            base = p;
            peak = q;
        }
    }

    void tube(Vec3 a, Vec3 b, double radius, int color, double scroll) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 x = axis.cross(Math.abs(axis.y) > 0.95 ? X : UP).normalize().scale(radius);
        Vec3 y = axis.cross(x);
        int sides = 4 + detail * 2;
        Vec3 last = x;
        for (int i = 1; i <= sides; i++) {
            Vec3 offset = radial(x, y, TAU * i / sides);
            strip(a.add(last), a.add(offset), b.add(offset), b.add(last), color, color,
                    scroll, scroll + a.distanceTo(b) * 0.32);
            last = offset;
        }
    }
}
