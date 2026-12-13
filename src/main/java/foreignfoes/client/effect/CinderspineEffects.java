package foreignfoes.client.effect;

import foreignfoes.entity.Cinderspine;
import foreignfoes.entity.CinderspinePart;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static foreignfoes.client.effect.EffectMesh.*;
import static foreignfoes.entity.Cinderspine.*;

final class CinderspineEffects {
    private static final int BASALT = 0x311725;
    private static final int MAGMA = 0xFF4518;
    private static final int GOLD = 0xFFBC43;
    private static final int ACID = 0x67D627;
    private static final int LIME = 0xD9FF62;
    private final EffectMesh mesh;
    private final Cinderspine boss;
    private final Vec3 center;
    private final Vec3 forward;
    private final Vec3 side;
    private final float partial;
    private final double time;
    private final double dt;

    CinderspineEffects(EffectMesh mesh, Cinderspine boss, double time, float partial) {
        this.mesh = mesh;
        this.boss = boss;
        this.center = boss.attackCenter(boss.getPosition(partial));
        this.forward = Vec3.directionFromRotation(0, boss.getYRot());
        this.side = forward.cross(UP);
        this.partial = partial;
        this.time = time;
        this.dt = time - boss.action().impact(0);
    }

    void draw(EffectTrail left, EffectTrail right) {
        switch (boss.action()) {
            case LEFT_CRUSH, RIGHT_CRUSH -> crush(left, right);
            case BITE -> bite();
            case VENOM -> venom();
            case RUSH -> rush(left, right);
            case STAGGER -> shatter();
            default -> {}
        }
    }

    private double progress() {
        return Math.min(1, time / boss.action().impact(0));
    }

    private Vec3 partCenter(CinderspinePart part) {
        return part.getPosition(partial).add(0, part.getBbHeight() * 0.5, 0);
    }

    private void crush(EffectTrail left, EffectTrail right) {
        if (dt >= 11 || boss.crushingClaw().isBroken()) return;
        if (dt < 0) {
            mesh.warning(center, 0, CRUSH_RADIUS, 0, Math.PI, progress(), MAGMA, BASALT, GOLD);
            for (int i = 0; i < 8; i++) {
                Vec3 d = radial(X, Z, i * TAU / 8);
                Vec3 p = mesh.ground(center.add(d.scale(CRUSH_RADIUS * (0.82 - 0.64 * progress()))));
                mesh.shard(p, d.scale(0.31), d.cross(UP).scale(0.11), tint(GOLD, 1));
            }
        } else {
            double fade = 1 - dt / 11;
            double reach = CRUSH_RADIUS * (1 - Math.pow(fade, 5));
            mesh.shockwave(center, reach, 1.38 * fade, 0, Math.PI, MAGMA, fade, dt);
            for (int i = 0; i < 9; i++) {
                Vec3 p = center;
                for (int j = 1; j <= 5; j++) {
                    double angle = i * TAU / 9 + Math.sin(i * 17 + j * 5.1) * 0.18;
                    Vec3 q = center.add(radial(X, Z, angle).scale(reach * j / 5));
                    mesh.lane(p, q, 0.13 * fade, tint(BASALT, fade));
                    mesh.lane(p, q, 0.065 * fade, tint(j < 3 ? LIGHT : GOLD, fade));
                    p = q;
                }
            }
            fragments(center, dt / 11, CRUSH_RADIUS, 1.7, false);
        }
        if (time > 10 && dt < 1) {
            Vec3 claw = partCenter(boss.crushingClaw()).add(forward.scale(0.85));
            left.sample(claw.add(side.scale(0.7)), time);
            right.sample(claw.subtract(side.scale(0.7)), time);
        }
        left.draw(mesh, time, GOLD);
        right.draw(mesh, time, MAGMA);
    }

    private void bite() {
        if (dt >= 6) return;
        if (dt < 0) mesh.warning(center, 0, BITE_RADIUS, 0, Math.PI, progress(), MAGMA, BASALT, GOLD);
        double fade = Math.min(1, 1 - dt / 6);
        Vec3 jaw = center.add(0, 1, 0);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 last = null;
            for (int i = 0; i <= 16; i++) {
                double t = i / 8.0 - 1;
                double gap = (1 - Math.pow(progress(), 4)) * 1.23 + t * t * 0.65;
                Vec3 p = jaw.add(forward.scale(t * 1.4)).add(side.scale(sign * gap)).add(0, t * 0.31, 0);
                if (last != null) {
                    mesh.ribbon(last, p, 0.17 * fade, tint(MAGMA, fade), tint(GOLD, fade), t);
                    if (i % 3 == 0) mesh.shard(p, side.scale(0.31 * fade), forward.scale(0.085), tint(LIGHT, fade));
                }
                last = p;
            }
        }
        if (dt >= 0) mesh.star(jaw, fade * 1.3, GOLD, fade);
    }

    private void venom() {
        if (dt >= 10 || boss.stinger().isBroken()) return;
        Vec3 ground = mesh.ground(center);
        if (dt < 0) {
            mesh.warning(center, 0, VENOM_RADIUS, 0, Math.PI, progress(), ACID, 0x123727, LIME);
            for (int i = 0; i < 3; i++) {
                double a = time * 0.064 + i * TAU / 3;
                Vec3 p = center.add(radial(X, Z, a).scale(1.26));
                mesh.band(p, X, Z, 0.67, 0.8, a - 2.15, a + 2.15, tint(LIME, 0.9), true);
            }
            Vec3 tip = partCenter(boss.stinger());
            double t = Math.max(0, (time - VENOM_LAUNCH) / (boss.action().impact(0) - VENOM_LAUNCH));
            Vec3 head = arc(tip, ground, t);
            double size = 0.13 + 0.35 * Math.min(1, time / VENOM_LAUNCH);
            mesh.shard(head, mesh.up.scale(size), mesh.right.scale(size), tint(ACID, 1));
            mesh.star(head, size * 0.94, LIME, 1);
            Vec3 prev = head;
            int n = 6 * mesh.detail;
            for (int i = 1; i <= n; i++) {
                double fade = 1 - (double) i / n;
                double u = t - (1 - fade) * 0.42;
                if (u < 0) break;
                Vec3 p = arc(tip, ground, u);
                mesh.ribbon(prev, p, 0.36 * fade, tint(LIME, fade), tint(ACID, fade), time * 0.2 + u);
                if (i % 3 == 0) mesh.star(p.add(0, -0.55 * (1 - fade), 0), 0.12, LIME, fade);
                prev = p;
            }
        } else {
            double fade = 1 - dt / 10;
            mesh.shockwave(center, VENOM_RADIUS * (1 - fade * fade * fade), fade * 1.8,
                    0, Math.PI, ACID, fade, time);
            mesh.ring(center, VENOM_RADIUS, VENOM_RADIUS, tint(ACID, 0.36 * fade));
            fragments(ground, dt / 10, VENOM_RADIUS, 2.3, true);
        }
    }

    private static Vec3 arc(Vec3 source, Vec3 target, double t) {
        return source.lerp(target, t).add(0, 7 * t * (1 - t), 0);
    }

    private void rush(EffectTrail left, EffectTrail right) {
        if (time >= RUSH_END + 6) return;
        if (dt < 0) {
            // Project the open-ground path during wind-up only. Obstacles can stop real movement.
            double length = (RUSH_END - boss.action().impact(0) - 1) * RUSH_SPEED;
            Vec3 end = center.add(forward.scale(length));
            double heading = Math.atan2(forward.z, forward.x);
            mesh.lane(center, end, RUSH_RADIUS, tint(MAGMA, 0.24));
            for (int sign = -1; sign <= 1; sign += 2) {
                Vec3 edge = side.scale(sign * (RUSH_RADIUS - 0.065));
                mesh.lane(center.add(edge), end.add(edge), 0.065, tint(GOLD, 1));
                Vec3 cap = sign == 1 ? end : center;
                double a = heading + (sign == 1 ? 0 : Math.PI);
                mesh.band(cap, X, Z, 0, RUSH_RADIUS, a - Math.PI / 2, a + Math.PI / 2, tint(MAGMA, 0.24), true);
                mesh.band(cap, X, Z, RUSH_RADIUS - 0.13, RUSH_RADIUS, a - Math.PI / 2, a + Math.PI / 2,
                        tint(GOLD, 1), true);
            }
            for (int i = 0; i < 5; i++) {
                double t = (i * 0.2 + time * 0.032) % 1;
                Vec3 p = center.lerp(end, t);
                Vec3 base = p.subtract(forward.scale(0.9));
                int col = tint(LIGHT, 0.44 + progress() * 0.56);
                mesh.lane(base.add(side.scale(1.18)), p, 0.087, col);
                mesh.lane(base.subtract(side.scale(1.18)), p, 0.087, col);
            }
            return;
        }
        double fade = Math.min(1, (RUSH_END + 6 - time) / 6);
        if (time < RUSH_END) {
            mesh.ring(center, RUSH_RADIUS, 0.13, tint(GOLD, 0.94));
            left.sample(center.add(side.scale(RUSH_RADIUS)).add(0, 0.56, 0), time);
            right.sample(center.subtract(side.scale(RUSH_RADIUS)).add(0, 0.56, 0), time);
        }
        left.draw(mesh, time, GOLD);
        right.draw(mesh, time, GOLD);
        mesh.shockwave(center, RUSH_RADIUS, 1.42 * fade, Math.atan2(forward.z, forward.x),
                Math.PI / 2, MAGMA, fade, time);
    }

    private void shatter() {
        if (time < 13) {
            double fade = 1 - time / 13;
            mesh.star(center, 2.3 * fade * fade, LIGHT, fade);
            mesh.band(center, mesh.right, mesh.up, 2.3 * (1 - fade), 2.3 * (1 - fade) + 0.13 * fade,
                    0, TAU, tint(GOLD, fade), false);
            fragments(center, time / 13, 3.3, 2.6, false);
        }
        // Broken parts disappear immediately. Sparks remain over the exposed body until recovery.
        Vec3 p = boss.getPosition(partial).add(0, 2.48, 0);
        for (int i = 0; i < 5; i++) {
            Vec3 d = radial(X, Z, time * 0.16 + i * TAU / 5);
            mesh.star(p.add(d.scale(1.13)).add(0, 0.23 * Math.sin(time * 0.5 + i), 0),
                    0.2 + 0.08 * (i % 2), GOLD, Math.min(1, (boss.action().duration() - time) / 6));
        }
    }

    private void fragments(Vec3 p, double t, double radius, double height, boolean acid) {
        double fade = 1 - t;
        for (int i = 0; i < mesh.detail * 8; i++) {
            Vec3 dir = radial(X, Z, i * 2.39996);
            Vec3 point = p.add(dir.scale(radius * t * (0.52 + i % 6 * 0.095)))
                    .add(0, 4 * height * t * fade * (0.46 + i % 5 * 0.135), 0);
            double size = (0.11 + i % 4 * 0.05) * Math.sqrt(fade);
            if (i % 3 == 0) {
                mesh.star(point, size * 1.34, acid ? LIME : GOLD, fade);
            } else {
                Vec3 axis = radial(dir, UP, time * 0.42 + i).scale(size);
                Vec3 w = mesh.right.scale(size * 0.66);
                mesh.shard(point, axis, w, tint(acid ? ACID : BASALT, fade));
                mesh.shard(point, axis.scale(0.86), w.scale(0.36), tint(acid ? LIME : MAGMA, fade));
            }
        }
    }
}
