package foreignfoes.client.effect;

import foreignfoes.entity.Duskbell;
import foreignfoes.entity.Duskbell.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static foreignfoes.client.effect.EffectMesh.*;
import static foreignfoes.entity.Duskbell.*;

final class DuskbellEffects {
    private static final int JADE = 0x23E7CB;
    private static final int EMBER = 0xFF561D;
    private static final int BRONZE = 0x30182A;
    private final EffectMesh mesh;
    private final Duskbell boss;
    private final Action action;
    private final Vec3 origin;
    private final Vec3 forward;
    private final double time;
    private final int fire;
    final int accent;

    DuskbellEffects(EffectMesh mesh, Duskbell boss, double time, float partial) {
        this.mesh = mesh;
        this.boss = boss;
        this.action = boss.action();
        this.origin = boss.getPosition(partial);
        this.forward = boss.cast().forward();
        this.time = time;
        this.fire = boss.isAwakened() ? EMBER : JADE;
        this.accent = boss.isAwakened() ? 0xFFCF65 : 0xA2FFF7;
    }

    void draw() {
        if (action == Action.AWAKEN) {
            awaken(time - action.impact(0));
            return;
        }
        for (int wave = 0; wave < action.waves(); wave++) {
            int start = wave == 0 ? 0 : action.impact(0) + 1;
            double dt = time - action.impact(wave);
            if (time < start || dt >= 8) continue;
            double charge = Mth.clamp((time - start) / (action.impact(wave) - start), 0, 1);
            if (action == Action.SWEEP) sweep(dt, charge);
            else if (action.toll()) {
                Vec3 first = boss.cast().previousMark();
                toll(wave == 0 && first != null ? first : boss.cast().mark(), dt, charge);
            } else peal(wave, dt, charge);
        }
        if ((action == Action.PEAL || action == Action.PEAL_ECHO) && time >= action.impact(action.waves() - 1) + 1)
            exposed();
    }

    private void sweep(double dt, double charge) {
        double angle = Math.atan2(forward.z, forward.x);
        if (dt < 0) {
            mesh.warning(origin, 0, SWEEP_REACH, angle, SWEEP_ANGLE, charge, fire, BRONZE, accent);
            return;
        }
        double fade = 1 - dt / 8;
        for (int j = 0; j < 3; j++) {
            Vec3 last = null;
            for (int i = 0; i <= 32; i++) {
                double t = i / 32.0;
                Vec3 dir = radial(X, Z, angle + SWEEP_ANGLE * (2 * t - 1));
                double arc = Math.sin(Math.PI * t);
                Vec3 p = origin.add(dir.scale(SWEEP_REACH - j * 0.45 - 0.72 * fade))
                        .add(0, 0.65 + t * 0.96 + j * 0.26, 0);
                if (last != null) {
                    mesh.ribbon(last, p, arc * 0.23 * fade, tint(fire, fade), tint(accent, fade), t - time * 0.2);
                    mesh.ribbon(last, p, arc * 0.046, tint(LIGHT, fade), tint(LIGHT, fade), t);
                }
                last = p;
            }
        }
    }

    // The sixteen pendants echo the spokes on the model's halo.
    private void dial(Vec3 center, double inner, double radius, double charge) {
        mesh.warning(center, inner, radius, 0, Math.PI, charge, fire, BRONZE, accent);
        mesh.ring(center, radius - 0.48, 0.042, tint(accent, 0.88));
        for (int i = 0; i < 16; i++) {
            Vec3 d = radial(X, Z, i * TAU / 16);
            Vec3 p = mesh.ground(center.add(d.scale(radius - 0.34)));
            Vec3 w = d.cross(UP);
            boolean major = i % 4 == 0;
            mesh.shard(p, d.scale(major ? 0.34 : 0.19), w.scale(0.087), tint(LIGHT, 1));
            if (major || mesh.detail > 1) {
                double h = (major ? 1.05 : 0.55) * (1 - 0.65 * charge);
                Vec3 top = p.add(0, h, 0);
                mesh.ribbon(p, top, 0.024, tint(fire, 0.15), tint(accent, 0.97), i);
                mesh.shard(top, UP.scale(0.14), w.scale(0.064), tint(i < charge * 16 ? LIGHT : fire, 1));
            }
        }
    }

    private void peal(int wave, double dt, double charge) {
        double inner = wave == 0 ? SAFE_RADIUS : 0;
        double outer = wave == 0 ? PEAL_REACH : SAFE_RADIUS;
        if (dt < 0) {
            dial(origin, inner, outer, charge);
            return;
        }
        double fade = 1 - dt / 8;
        double r = Mth.lerp(1 - fade * fade, inner, outer);
        mesh.shockwave(origin, r, 1.65 * fade, 0, Math.PI, fire, fade, time);
        for (int j = 0; j < 3; j++) {
            double radius = Math.max(inner, r - j * 0.42);
            mesh.band(origin.add(0, 0.32 + j * 0.38, 0), X, Z, Math.max(inner, radius - 0.1),
                    radius, 0, TAU, tint(j == 0 ? LIGHT : accent, fade), false);
        }
    }

    private void toll(Vec3 mark, double dt, double charge) {
        Vec3 p = mesh.ground(mark);
        if (dt < 0) {
            dial(mark, 0, TOLL_RADIUS, charge);
            // A hollow spectral bell descends on the locked point.
            Vec3 rim = p.add(0, 0.24 + 3.1 * (1 - charge * charge), 0);
            mesh.band(rim, X, Z, 0.81, 0.96, 0, TAU, tint(accent, 1), false);
            mesh.band(rim.add(0, 1.04, 0), X, Z, 0.36, 0.44, 0, TAU, tint(LIGHT, 0.96), false);
            for (int i = 0; i < 12; i++) {
                Vec3 dir = radial(X, Z, TAU * i / 12 + time * 0.08);
                Vec3 waist = rim.add(dir.scale(0.62)).add(0, 0.28, 0);
                mesh.ribbon(rim.add(dir.scale(0.9)), waist, 0.055, tint(accent, 1), tint(fire, 0.8), 0);
                mesh.ribbon(waist, rim.add(dir.scale(0.4)).add(0, 1.04, 0), 0.038,
                        tint(fire, 0.8), tint(accent, 1), 0);
            }
            mesh.star(rim, 0.32 + charge * 0.22, LIGHT, 1);
        } else {
            double fade = 1 - dt / 8;
            mesh.shockwave(mark, TOLL_RADIUS, 1.42 * fade, 0, Math.PI, fire, fade, time);
            mesh.tube(p, p.add(0, 5, 0), 0.62 * fade, tint(fire, fade * 0.76), dt * 0.32);
            mesh.tube(p, p.add(0, 4.8, 0), 0.13 * fade, tint(LIGHT, fade), dt);
            mesh.star(p.add(0, 0.88, 0), 1.8 * fade, accent, fade);
        }
    }

    private void exposed() {
        Vec3 heart = origin.add(forward.scale(1.04)).add(0, 2.22, 0);
        double pulse = 0.5 + 0.5 * Math.cos(time * 0.75);
        mesh.star(heart, 0.53 + pulse * 0.29, 0xFFFFFF, 1);
        for (int i = 0; i < 4; i++) {
            Vec3 axis = radial(mesh.right, mesh.up, time * 0.06 + i * TAU / 4);
            mesh.star(heart.add(axis.scale(0.46 + pulse * 0.09)), 0.11, LIGHT, 1);
        }
    }

    private void awaken(double dt) {
        Vec3 center = origin.add(0, 2.7, 0);
        Vec3 side = forward.cross(UP);
        double fade = Mth.clamp((action.duration() - time) / 11, 0, 1);
        double r = dt < 0 ? 1.8 - dt * 0.085 : 1.8 + dt * 0.09;
        for (int i = 0; i < 16; i++) {
            double angle = TAU * i / 16 + time * 0.064;
            Vec3 d = radial(side, UP, angle);
            Vec3 p = center.add(d.scale(r));
            mesh.shard(p, d.scale(0.38), d.cross(forward).scale(0.13), tint(fire, fade));
            mesh.shard(p, d.scale(0.23), d.cross(forward).scale(0.054), tint(LIGHT, fade));
            mesh.band(center, side, UP, r - 0.23, r - 0.16, angle + 0.04, angle + 0.35,
                    tint(accent, fade), false);
        }
        if (dt >= 0 && dt < 11) {
            double alpha = 1 - dt / 11;
            mesh.star(center.add(forward.scale(1.2)), 2.4 * alpha, LIGHT, alpha);
            mesh.shockwave(origin, 1 + 4 * (1 - alpha * alpha), 1.75 * alpha, 0, Math.PI, EMBER, alpha, dt);
        }
    }
}
