package foreignfoes.client.effect;

import foreignfoes.entity.BossCast;
import foreignfoes.entity.Soul;
import foreignfoes.entity.SoulMove;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static foreignfoes.client.effect.EffectMesh.*;
import static foreignfoes.entity.SoulMove.*;

final class SoulEffects {
    private static final int VERMILION = 0xFF303E;
    private static final int FROST = 0x88E6FF;
    private static final int GOLD = 0xFFB643;
    private final EffectMesh mesh;
    private final SoulMove move;
    private final BossCast cast;
    private final Vec3 feet;
    private final Vec3 forward;
    private final Vec3 side;
    private final double time;
    final int accent;

    SoulEffects(EffectMesh mesh, Soul soul, double time, float partial) {
        this.mesh = mesh;
        this.move = soul.action();
        this.cast = soul.cast();
        this.feet = soul.getPosition(partial);
        this.forward = cast.forward();
        this.side = forward.cross(UP);
        this.time = time;
        this.accent = switch (soul.phase()) {
            case DAO -> VERMILION;
            case JIAN -> FROST;
            case FIST -> GOLD;
        };
    }

    static Vec3 tip(SoulMove move, String bone) {
        return switch (move) {
            case CRESCENT, SUNDERING, WHEEL, REVERSE -> bone.equals("dao_tip") ? Vec3.ZERO : null;
            case PIERCE, RAIN, FALLING_STAR, CROSS -> bone.equals("jian_tip") ? Vec3.ZERO : null;
            case WHIRLWIND -> bone.equals("foot_l") || bone.equals("foot_r") ? new Vec3(0, -0.06, -0.31) : null;
            case BAJI, PALM, CHAIN -> bone.equals("fist_tip_l") || bone.equals("fist_tip_r") ? Vec3.ZERO : null;
            default -> null;
        };
    }

    void draw() {
        if (!move.attacking()) {
            transition();
            return;
        }
        int first = move.impact(0);
        if (time < first && cast.origin().distanceToSqr(cast.mark()) > 0.1) {
            mesh.lane(cast.origin(), cast.mark(), 0.055, tint(accent, 0.78));
            for (int i = 1; i <= 3; i++) {
                double f = ((time / first + i) / 3) % 1;
                Vec3 p = mesh.ground(cast.origin().lerp(cast.mark(), f));
                mesh.shard(p, forward.scale(0.32), side.scale(0.13), tint(LIGHT, 0.9));
            }
        }
        if (time >= move.dashStart && time < first + 4) {
            double fade = Math.min(1, (first + 4 - time) / 4);
            for (int i = 0; i < 2 * mesh.detail; i++) {
                Vec3 offset = side.scale((i % 2 == 0 ? -1 : 1) * 0.45).add(0, 0.4 + i * 0.28, 0);
                Vec3 end = feet.add(offset);
                mesh.ribbon(cast.origin().add(offset), end, 0.07 * fade, tint(INK, 0), tint(accent, fade), time * 0.3);
            }
        }
        Vec3 origin = move.center(time < first ? cast.mark() : feet, forward);
        double angle = Math.atan2(forward.z, forward.x);
        for (int i = 0; i < move.waves(); i++) {
            int hit = move.impact(i);
            double dt = time - hit;
            if (dt < 0) {
                int start = i == 0 ? 0 : move.impact(i - 1);
                warn(origin, angle, (time - start) / (hit - start));
                break;
            }
            if (dt >= 6) continue;
            double fade = 1 - dt / 6;
            switch (move.shape) {
                case LINE -> thrust(origin, i, fade);
                case SLAM -> {
                    mesh.shockwave(origin, move.reach * (1 - fade * fade), 1.6 * fade, 0, Math.PI, accent, fade, time);
                    mesh.star(origin.add(0, 0.6, 0), 1.4 * fade, LIGHT, fade);
                    for (int j = 0; j < 6 * mesh.detail; j++) {
                        Vec3 dir = radial(X, Z, j * 2.4);
                        Vec3 spark = origin.add(dir.scale((1 - fade) * move.reach))
                                .add(0, 0.1 + Math.sin(dt * Math.PI / 6) * (0.55 + j % 4 * 0.4), 0);
                        mesh.shard(spark, dir.add(UP).scale(0.35 * fade), dir.cross(UP).scale(0.08), tint(accent, fade));
                    }
                }
                case ARC, CIRCLE -> sweep(origin, angle, i, fade);
                default -> {}
            }
        }
    }

    private void warn(Vec3 center, double angle, double charge) {
        if (move.shape == Shape.LINE) {
            Vec3 end = center.add(forward.scale(move.reach));
            mesh.lane(center, end, move.halfWidth, tint(accent, 0.13 + charge * 0.23));
            for (int sign : new int[]{-1, 1}) {
                Vec3 edge = side.scale(sign * move.halfWidth);
                mesh.lane(center.add(edge), end.add(edge), 0.054, tint(accent, 1));
            }
            Vec3 p = center.lerp(end, charge);
            Vec3 width = side.scale(move.halfWidth);
            mesh.lane(p.add(width), p.subtract(width), 0.042, tint(LIGHT, 1));
        } else {
            mesh.warning(center, 0, move.reach, angle, move.halfAngle, charge, accent, INK, LIGHT);
        }
    }

    private void thrust(Vec3 origin, int wave, double fade) {
        Vec3 start = origin.add(0, 1.6 - (wave % 2) * 0.45, 0);
        Vec3 end = start.add(forward.scale(move.reach));
        mesh.ribbon(start, end, 0.24 * fade, tint(accent, 0.3), tint(accent, fade), time);
        mesh.ribbon(start, end, 0.043 * fade, tint(LIGHT, fade), tint(LIGHT, fade), time);
        Vec3 pulse = start.lerp(end, 1 - fade * fade);
        mesh.band(pulse, side, UP, 0.63 * fade, 0.78 * fade, 0, TAU, tint(accent, fade), false);
        mesh.star(end, 0.65 * fade, LIGHT, fade);
    }

    private void sweep(Vec3 origin, double angle, int wave, double fade) {
        double radius = move.reach * (1 - (move == PALM ? 0.8 : 0.32) * fade);
        double slope = (wave % 2 == 0 ? 1 : -1) * (move == CROSS ? 1.25 : 0.48);
        Vec3 last = null;
        int steps = 16 * (1 + mesh.detail);
        for (int i = 0; i <= steps; i++) {
            double u = 2.0 * i / steps - 1;
            Vec3 d = radial(X, Z, angle + move.halfAngle * u);
            Vec3 p = origin.add(d.scale(radius)).add(0, 1.2 + slope * Math.sin(u * move.halfAngle), 0);
            if (last != null) {
                double width = (0.08 + 0.17 * (1 - u * u)) * fade;
                mesh.ribbon(last, p, width, tint(accent, fade), tint(accent, fade), u + time * 0.2);
                mesh.ribbon(last, p, width * 0.21, tint(LIGHT, fade), tint(LIGHT, fade), u);
            }
            last = p;
        }
    }

    private void transition() {
        double fade = Math.sin(Math.PI * time / move.duration());
        int old = move == DRAW ? VERMILION : move == RELEASE ? FROST : accent;
        int color = time < move.impact(0) ? old : accent;
        for (int i = 0; i < 5 * mesh.detail; i++) {
            double u = (time / 27 + i * 0.37) % 1;
            Vec3 d = radial(X, Z, time * 0.14 + i * 2.4);
            Vec3 p = feet.add(d.scale(0.9 + u)).add(0, 3.5 * u, 0);
            mesh.shard(p, UP.scale(0.25 * fade), d.cross(UP).scale(0.08), tint(color, fade));
        }
        for (int i = 0; i < move.waves(); i++) {
            double dt = time - move.impact(i);
            if (dt < 0 || dt >= 9) continue;
            double intensity = Mth.square(1 - dt / 9);
            mesh.shockwave(feet, 0.7 + 3 * (1 - intensity), intensity, 0, Math.PI,
                    i == 0 ? old : accent, intensity, time);
            mesh.star(feet.add(0, 1.9, 0), 1.5 * intensity, LIGHT, intensity);
        }
    }
}
