package foreignfoes.client.effect;

import foreignfoes.entity.Dreamreaver;
import foreignfoes.entity.Dreamreaver.Action;
import foreignfoes.entity.BossCast;
import foreignfoes.entity.DreamreaverCast;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

import static foreignfoes.client.effect.EffectMesh.*;
import static foreignfoes.entity.DreamreaverCast.*;

final class DreamreaverEffects {
    private final EffectMesh mesh;
    private final Dreamreaver boss;
    private final Action action;
    private final BossCast cast;
    private final Vec3 origin;
    private final double time;
    private final int color;
    final int accent;

    DreamreaverEffects(EffectMesh mesh, Dreamreaver boss, double time) {
        this.mesh = mesh;
        this.boss = boss;
        this.action = boss.action();
        this.cast = boss.cast();
        this.origin = cast.origin();
        this.time = time;
        int phase = boss.form().ordinal() + (action.transforming() ? 1 : 0);
        color = switch (phase) {
            case 0 -> 0xFFAC32;
            case 1 -> 0xFF388B;
            default -> 0x9D53FF;
        };
        accent = switch (phase) {
            case 0 -> 0xEBFF84;
            case 1 -> 0x6BFFF0;
            default -> 0xFF64D4;
        };
    }

    void draw() {
        double dt = time - action.impact(0);
        switch (action) {
            case LASH, SQUALL -> cone(dt);
            case GAZE, PRISM -> rays(dt);
            case EMERGE, INVERT -> molt(dt);
            case FEAST -> feast(dt);
            case SEEDS, POLLEN, CROSS, RIPPLES -> {
                for (int i = 0; i < action.waves(); i++) {
                    int start = i == 0 ? 0 : action.impact(i - 1) + 1;
                    double delta = time - action.impact(i);
                    if (time < start || delta >= 6) continue;
                    double charge = unit((time - start) / (action.impact(i) - start));
                    switch (action) {
                        case POLLEN -> {
                            for (int j = -1; j <= 1; j++) bloom(pollen(cast, j), POLLEN_RADIUS, charge, delta);
                        }
                        case SEEDS -> {
                            Vec3 target = delta >= 1 && i + 1 < action.waves() ? cast.previousMark() : cast.mark();
                            if (target != null) bloom(target, SEED_RADIUS, charge, delta);
                        }
                        case CROSS -> cross(crossAxis(cast, i), charge, delta);
                        case RIPPLES -> ripple(i * BAND_WIDTH, charge, delta);
                        default -> {}
                    }
                }
            }
            default -> {}
        }
    }

    private static double unit(double x) {
        return Mth.clamp(x, 0, 1);
    }

    // The outside edge stays fixed. Only the pale arc counts down to impact.
    private void seal(Vec3 p, double inner, double radius, double charge) {
        mesh.band(p, X, Z, inner, radius, 0, TAU, tint(color, 0.12 + charge * 0.18), true);
        if (inner > 0) {
            mesh.ring(p, inner + 0.14, 0.14, tint(INK, 0.85));
            mesh.ring(p, inner + 0.07, 0.07, tint(accent, 1));
        }
        mesh.ring(p, radius, 0.23, tint(INK, 0.84));
        mesh.ring(p, radius, 0.095, tint(color, 1));
        mesh.band(p, X, Z, radius - 0.20, radius - 0.11, -TAU / 4, TAU * (charge - 0.25),
                tint(LIGHT, 1), true);
        int count = radius < 3 ? 8 : 16;
        for (int i = 0; i < count; i++) {
            Vec3 axis = radial(X, Z, TAU * i / count + time * 0.028);
            Vec3 center = mesh.ground(p.add(axis.scale(radius - 0.39)));
            mesh.shard(center, axis.scale(i % 2 == 0 ? 0.3 : 0.16), axis.cross(UP).scale(0.09),
                    tint(i % 2 == 0 ? LIGHT : accent, 0.94));
        }
    }

    private void halo(Vec3 p, Vec3 x, Vec3 y, double radius, double spin, double alpha) {
        mesh.band(p, x, y, radius * 0.92, radius, 0, TAU, tint(INK, alpha * 0.8), false);
        mesh.band(p, x, y, radius * 0.96, radius, 0, TAU, tint(accent, alpha), false);
        for (int i = 0; i < 8; i++) {
            double a = spin + i * TAU / 8;
            Vec3 d = radial(x, y, a);
            Vec3 w = radial(x, y, a + TAU / 4);
            mesh.band(p, x, y, radius * 0.83, radius * 0.88, a + 0.09, a + 0.69, tint(color, alpha), false);
            mesh.shard(p.add(d.scale(radius)), d.scale(radius * 0.17), w.scale(radius * 0.055), tint(LIGHT, alpha));
        }
    }

    // An opening eye is the recurring tell for a locked target.
    private void eye(Vec3 p, double size, double open, double alpha) {
        Vec3 x = mesh.right.scale(size);
        Vec3 y = mesh.up.scale(size * (0.1 + open * 0.4));
        Vec3 top = p.subtract(x), bottom = top;
        for (int i = 1; i <= 16; i++) {
            double t = i / 8.0 - 1;
            Vec3 mid = p.add(x.scale(t));
            Vec3 h = y.scale(1 - t * t);
            Vec3 a = mid.add(h), b = mid.subtract(h);
            mesh.quad(top, bottom, b, a, tint(INK, alpha * 0.92));
            mesh.ribbon(top, a, size * 0.063, tint(accent, alpha), tint(LIGHT, alpha), i);
            mesh.ribbon(bottom, b, size * 0.04, tint(color, alpha), tint(accent, alpha), i);
            top = a;
            bottom = b;
        }
        mesh.shard(p, y, x.scale(0.19), tint(accent, alpha));
        mesh.shard(p, y.scale(0.76), x.scale(0.065), tint(INK, alpha));
        mesh.star(p.add(y.scale(0.34)), size * 0.15, LIGHT, alpha);
    }

    // Procedural particles use cast time instead of frame-based spawning.
    private void scales(Vec3 p, double radius, double height, double progress, double alpha) {
        int n = 7 * mesh.detail;
        for (int i = 0; i < n; i++) {
            double t = unit(progress * (1.0 + (i % 4) * 0.18));
            Vec3 axis = radial(X, Z, i * 2.39996 + t * 0.46);
            Vec3 pt = p.add(axis.scale(radius * (0.1 + t * (0.48 + i % 6 * 0.09))))
                    .add(0, height * (t * (1.1 + (i % 3) * 0.23) - t * t * 0.86), 0);
            double size = 0.09 + (i % 5) * 0.043;
            if (i % 3 == 0) mesh.star(pt, size, accent, alpha);
            else mesh.shard(pt, axis.add(UP).scale(size), mesh.right.scale(size * 0.48),
                    tint(i % 2 == 0 ? LIGHT : color, alpha));
        }
    }

    private void bloom(Vec3 p, double radius, double charge, double dt) {
        Vec3 center = mesh.ground(p);
        if (dt < 0) {
            seal(p, 0, radius, charge);
            Vec3 tip = center.add(0, 0.45 + 2.1 * (1 - charge), 0);
            mesh.ribbon(tip, center, 0.04, tint(LIGHT, 1), tint(color, 0.5), time * 0.1);
            eye(tip, 0.48, charge, 0.95);
            for (int i = 0; i < 6; i++) {
                Vec3 dir = radial(X, Z, time * 0.155 + i * TAU / 6);
                mesh.shard(tip.add(dir.scale(0.78 * (1 - charge) + 0.3)), UP.scale(0.18),
                        dir.cross(UP).scale(0.085), tint(accent, charge));
            }
        } else {
            double fade = 1 - dt / 6;
            mesh.shockwave(p, radius, fade * 1.5, 0, Math.PI, color, fade, time);
            mesh.tube(center, center.add(0, 4 * fade, 0), 0.42 * fade, tint(accent, fade), -dt);
            mesh.star(center.add(0, 1, 0), 1.4 * fade, LIGHT, fade);
            scales(center, radius, 4, dt / 6, fade);
        }
    }

    private void cone(double dt) {
        if (dt >= 9) return;
        Vec3 dir = cast.forward();
        double a = Math.atan2(dir.z, dir.x), half = halfAngle(action), r = action.reach;
        if (dt < 0) {
            double charge = time / action.impact(0);
            mesh.band(origin, X, Z, 0, r, a - half, a + half, tint(color, 0.1 + 0.2 * charge), true);
            mesh.band(origin, X, Z, r - 0.22, r, a - half, a + half, tint(INK, 0.88), true);
            mesh.band(origin, X, Z, r - 0.12, r, a - half, a + half, tint(accent, 1), true);
            mesh.band(origin, X, Z, r * charge, r * charge + 0.08, a - half, a + half, tint(LIGHT, 0.94), true);
            for (int sign : new int[]{-1, 1}) {
                Vec3 end = origin.add(radial(X, Z, a + sign * half).scale(r));
                mesh.lane(origin, end, 0.09, tint(INK, 0.8));
                mesh.lane(origin, end, 0.045, tint(accent, 1));
            }
            return;
        }
        double fade = 1 - dt / 9;
        boolean wind = action == Action.SQUALL;
        mesh.shockwave(origin, r * (1 - fade * fade * 0.55), fade * (wind ? 2.1 : 0.83),
                a, half, color, fade, time);
        for (int j = 0; j < (wind ? 4 : 2); j++) {
            Vec3 prev = null;
            for (int i = 0; i <= 28; i++) {
                double t = i / 14.0 - 1;
                Vec3 point = origin.add(radial(X, Z, a + half * t).scale(r * (1 - fade * 0.4 - j * 0.105)))
                        .add(0, 1.1 + j * 0.44 + t * (j % 2 == 0 ? 0.85 : -0.85), 0);
                if (prev != null) {
                    double width = (1 - t * t) * fade;
                    mesh.ribbon(prev, point, 0.35 * width, tint(color, fade), tint(accent, fade), -time * 0.2 + t);
                    mesh.ribbon(prev, point, 0.08 * width, tint(LIGHT, fade), tint(LIGHT, fade), t);
                }
                prev = point;
            }
        }
    }

    private void rays(double dt) {
        if (dt >= 9) return;
        Vec3 source = DreamreaverCast.eye(cast, action);
        double fade = unit(1 - dt / 9);
        double charge = unit(time / action.impact(0));
        for (Vec3 dir : DreamreaverCast.rays(cast, action)) {
            Vec3 end = boss.level().clip(new ClipContext(source, source.add(dir.scale(BEAM_LENGTH)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss)).getLocation();
            Vec3 x = dir.cross(Math.abs(dir.y) > 0.95 ? X : UP).normalize();
            Vec3 y = dir.cross(x);
            double length = source.distanceTo(end);
            if (length < 0.01) continue;
            Vec3 focus = source.add(dir.scale(Math.min(2.6, length)));
            halo(focus, x, y, 1.36 - 0.57 * charge, time * 0.13, fade);
            if (dt < 0) {
                mesh.ribbon(source, end, 0.065, tint(INK, 1), tint(INK, 1), 0);
                mesh.ribbon(source, end, 0.03, tint(accent, 1), tint(LIGHT, 1), -time * 0.2);
                mesh.tube(source, end, BEAM_RADIUS, tint(color, 0.08 + 0.12 * charge), -time * 0.2);
                mesh.star(end, 0.42, accent, charge);
                continue;
            }
            mesh.tube(source, end, BEAM_RADIUS * fade, tint(color, 0.63 * fade), -dt * 0.46);
            mesh.tube(source, end, 0.17 * fade, tint(LIGHT, fade), -dt);
            mesh.ribbon(source, end, 0.08 * fade, tint(LIGHT, fade), tint(LIGHT, fade), -dt);
            int steps = Mth.ceil(length * (1.5 + mesh.detail));
            for (int j = 0; j < 2; j++) {
                Vec3 prev = null;
                for (int i = 0; i <= steps; i++) {
                    double t = (double) i / steps;
                    Vec3 offset = radial(x, y, j * Math.PI + t * length * 1.1 - dt * 0.76);
                    Vec3 point = source.lerp(end, t).add(offset.scale(0.5 * fade));
                    if (i > 0) mesh.ribbon(prev, point, 0.067 * fade, tint(accent, fade), tint(LIGHT, fade), t);
                    prev = point;
                }
            }
            mesh.star(end, 1.7 * fade, accent, fade);
            scales(end, 1.5, 2.4, dt / 9, fade);
        }
        mesh.star(source.add(cast.forward().scale(1.45)), 1.1 * charge, LIGHT, fade);
    }

    private void ripple(double inner, double charge, double dt) {
        if (dt < 0) {
            seal(origin, inner, inner + BAND_WIDTH, charge);
            double r = inner + BAND_WIDTH * charge;
            mesh.ring(origin, r, 0.09, tint(accent, 0.88));
            return;
        }
        double fade = 1 - dt / 6;
        mesh.band(origin, X, Z, inner, inner + BAND_WIDTH, 0, TAU, tint(accent, 0.5 * fade), true);
        mesh.shockwave(origin, inner + BAND_WIDTH * (1 - fade * fade), 2.2 * fade, 0, Math.PI, color, fade, dt);
        mesh.shockwave(origin, inner + BAND_WIDTH, fade, 0, Math.PI, accent, fade, -dt);
    }

    private void cross(Vec3 axis, double charge, double dt) {
        Vec3 p = cast.mark();
        for (Vec3 dir : new Vec3[]{axis, axis.yRot((float) Math.PI / 2)}) {
            Vec3 a = p.subtract(dir.scale(CROSS_LENGTH)), b = p.add(dir.scale(CROSS_LENGTH));
            Vec3 side = dir.cross(UP).scale(CROSS_RADIUS - 0.05);
            if (dt < 0) {
                mesh.lane(a, b, CROSS_RADIUS, tint(INK, 0.47));
                mesh.lane(a, b, CROSS_RADIUS - 0.1, tint(color, 0.26 + 0.27 * charge));
                mesh.lane(a.add(side), b.add(side), 0.05, tint(accent, 1));
                mesh.lane(a.subtract(side), b.subtract(side), 0.05, tint(accent, 1));
                mesh.lane(p.lerp(a, charge), p.lerp(b, charge), 0.045, tint(LIGHT, 1));
                continue;
            }
            double fade = 1 - dt / 6;
            mesh.lane(a, b, CROSS_RADIUS * fade, tint(color, fade * 0.82));
            for (int i = 0; i <= 32; i++) {
                Vec3 base = mesh.ground(a.lerp(b, i / 32.0));
                Vec3 peak = base.add(dir.scale(0.42 * fade)).add(0, fade * (i % 2 == 0 ? 3.7 : 2.1), 0);
                mesh.ribbon(base, peak, 0.48 * fade, tint(INK, fade), tint(color, fade * 0.65), dt);
                mesh.ribbon(base, peak, 0.12 * fade, tint(LIGHT, fade), tint(accent, fade), -dt);
            }
        }
        if (dt < 0) eye(mesh.ground(p).add(0, 1.8, 0), 1, charge, 1);
        else scales(mesh.ground(p), 4, 5, dt / 6, 1 - dt / 6);
    }

    private void feast(double dt) {
        if (dt >= 10) return;
        double fade = unit(1 - dt / 10);
        Vec3 center = origin.add(0, 2.9, 0).add(cast.forward().scale(1.8));
        if (dt < 0) seal(origin, 0, FEAST_RADIUS, time / action.impact(0));
        if (time < 23) {
            int count = 3 + mesh.detail;
            double alpha = unit((23 - time) / 5);
            for (int j = 0; j < count; j++) {
                Vec3 prev = null;
                for (int i = 0; i <= 36; i++) {
                    double t = i / 36.0;
                    Vec3 axis = radial(X, Z, TAU * j / count + t * 4.1 - time * 0.22);
                    Vec3 point = origin.lerp(center, t).add(axis.scale(action.reach * (1 - t)))
                            .add(0, (1 - t) * (0.68 + j % 2 * 0.7), 0);
                    if (i > 0) mesh.ribbon(prev, point, 0.08 + 0.22 * t,
                            tint(color, alpha * t), tint(accent, alpha * t), i * 0.16 - time * 0.23);
                    if ((i + 36 - (int) (time * 2) % 12) % 12 == 0) mesh.star(point, 0.23, LIGHT, alpha);
                    prev = point;
                }
            }
        }
        Vec3 side = cast.forward().cross(UP);
        double radius = (1.2 + 0.25 * Math.sin(time * 0.35)) * fade;
        mesh.band(center, side, UP, 0, radius, 0, TAU, tint(0x0A0016, 0.9 * fade), false);
        halo(center, side, UP, radius, time * 0.15, fade);
        for (int i = 0; i < 20; i++) {
            Vec3 d = radial(side, UP, TAU * i / 20 - time * 0.07);
            mesh.shard(center.add(d.scale(radius * 0.74)), d.scale(radius * 0.26),
                    d.cross(cast.forward()).scale(0.09), tint(accent, fade));
        }
        if (dt >= 0) {
            mesh.star(center, 2.6 * fade, LIGHT, fade);
            mesh.shockwave(origin, FEAST_RADIUS * fade, 2.4 * fade, 0, Math.PI, color, fade, dt);
        }
    }

    private void molt(double dt) {
        double progress = unit(time / 18);
        double fade = unit((action.duration - time) / 12);
        Vec3 center = origin.add(0, 2.6, 0);
        Vec3 side = cast.forward().cross(UP);
        double r = 2 + 1.4 * progress + 0.5 * Math.sin(time * 0.25);
        halo(center, side, UP, r, time * 0.095, fade);
        halo(center, X, Z, r + 0.75, -time * 0.07, fade);
        for (int i = 0; i < 12 * mesh.detail; i++) {
            double h = (time * 0.035 + i * 0.618) % 1;
            Vec3 d = radial(X, Z, i * 2.39996 - time * 0.13);
            Vec3 p = origin.add(d.scale(r * (0.7 + 0.27 * Math.sin(h * Math.PI)))).add(0, h * 6, 0);
            mesh.shard(p, UP.scale(0.37), d.cross(UP).scale(0.13), tint(i % 2 == 0 ? color : accent,
                    Math.sin(h * Math.PI) * fade));
        }
        if (dt >= 0 && dt < 13) {
            double alpha = 1 - dt / 13;
            mesh.shockwave(origin, 1 + 7 * (1 - alpha * alpha), 2.6 * alpha, 0, Math.PI, accent, alpha, dt);
            scales(center, 7, 6, dt / 13, alpha);
            mesh.star(center.add(cast.forward().scale(2)), 3.2 * alpha, LIGHT, alpha);
        }
    }
}
