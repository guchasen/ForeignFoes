package foreignfoes.entity;

import foreignfoes.entity.Dreamreaver.Action;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class DreamreaverCombat {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.86F, 0.17F), 1.4F);
    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1, 0.16F, 0.48F), 1.5F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.76F, 0.25F, 1), 1.55F);

    private final Dreamreaver boss;
    private Vec3 origin;
    private Vec3 forward;
    private Vec3 mark;

    DreamreaverCombat(Dreamreaver boss) {
        this.boss = boss;
    }

    void prepare(Action action, LivingEntity target) {
        origin = boss.position();
        forward = Vec3.directionFromRotation(0, boss.getYRot());
        mark = target.position();
        boss.playSound(switch (action) {
            case GAZE, PRISM -> SoundEvents.WARDEN_SONIC_CHARGE;
            case SQUALL, POLLEN -> SoundEvents.PHANTOM_FLAP;
            case FEAST, LASH -> SoundEvents.PHANTOM_SWOOP;
            default -> SoundEvents.EVOKER_CAST_SPELL;
        }, 1.7F, 0.85F);
    }

    // Impact ticks correspond to the contact poses in the exported clips.
    void tick(ServerLevel level, Action action, int tick) {
        switch (action) {
            case LASH -> cone(level, tick, 15, 5, 65, false);
            case GAZE -> rays(level, tick, 19, false);
            case SEEDS -> seeds(level, tick);
            case SQUALL -> cone(level, tick, 18, 9, 55, true);
            case PRISM -> rays(level, tick, 21, true);
            case POLLEN -> pollen(level, tick);
            case FEAST -> feast(level, tick);
            case CROSS -> cross(level, tick);
            case RIPPLES -> ripples(level, tick);
            default -> {}
        }
    }

    private void cone(ServerLevel level, int tick, int impact, int reach, double halfAngle, boolean wind) {
        if (!pulse(tick, impact)) return;
        double radians = Math.toRadians(halfAngle);
        for (int i = -12; i <= 12; i++) {
            Vec3 direction = turn(forward, radians * i / 12);
            dot(level, origin.add(direction.scale(reach)), wind ? PINK : GOLD, tick == impact);
            if (Math.abs(i) == 12) line(level, origin, direction, reach, wind ? PINK : GOLD, false);
        }
        if (tick != impact) return;

        boss.playSound(wind ? SoundEvents.PHANTOM_FLAP : SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.65F);
        for (LivingEntity victim : nearby(level, origin, reach)) {
            Vec3 delta = victim.position().subtract(origin);
            if (delta.dot(forward) < delta.horizontalDistance() * Math.cos(radians)) continue;
            if (hit(victim, wind ? 0.8F : 1.1F, wind ? 2.2 : 0.55) && wind) {
                victim.push(0, 0.35, 0);
                victim.hurtMarked = true;
            }
        }
    }

    private void rays(ServerLevel level, int tick, int impact, boolean split) {
        if (!pulse(tick, impact)) return;
        Vec3 eye = origin.add(0, split ? 2.9 : 2.1, 0);
        Vec3 aim = mark.add(0, 0.9, 0).subtract(eye).normalize();
        Vec3[] directions = split
                ? new Vec3[]{turn(aim, -0.42), aim, turn(aim, 0.42)}
                : new Vec3[]{aim};
        for (Vec3 direction : directions) {
            line(level, eye, direction, 25, split ? PINK : GOLD, tick == impact);
        }
        if (tick != impact) return;

        boss.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.3F, split ? 1.45F : 0.9F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                boss.getBoundingBox().inflate(26), this::validTarget)) {
            for (Vec3 direction : directions) {
                if (victim.getBoundingBox().inflate(0.48).clip(eye, eye.add(direction.scale(25))).isPresent()) {
                    hit(victim, split ? 1.1F : 1.25F, 0.35);
                    break;
                }
            }
        }
    }

    private void seeds(ServerLevel level, int tick) {
        if (tick > 42) return;
        int impact = tick <= 18 ? 18 : tick <= 30 ? 30 : 42;
        if (tick == 19 || tick == 31) {
            LivingEntity target = boss.getTarget();
            if (target != null && validTarget(target) && boss.distanceToSqr(target) <= 24 * 24) {
                mark = target.position();
            }
        }
        if (!pulse(tick, impact)) return;
        circle(level, mark, 2, GOLD, tick == impact);
        if (tick == impact) {
            burst(level, mark);
            for (LivingEntity victim : nearby(level, mark, 2)) hit(victim, 0.65F, 0.2);
        }
    }

    private void pollen(ServerLevel level, int tick) {
        if (tick > 48) return;
        boolean erupt = tick == 18 || tick == 33 || tick == 48;
        if (!erupt && tick % 5 != 1) return;
        Vec3 across = turn(forward, Math.PI / 2);
        for (int i = -1; i <= 1; i++) {
            Vec3 center = mark.add(across.scale(i * 4.5));
            if (tick < 18) circle(level, center, 2.2, PINK, false);
            else level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.x, center.y + 1, center.z,
                    30, 1, 0.55, 1, 0.02);
            if (!erupt) continue;
            burst(level, center);
            for (LivingEntity victim : nearby(level, center, 2.2)) {
                if (hit(victim, 0.55F, 0)) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), boss);
                }
            }
        }
    }

    private void feast(ServerLevel level, int tick) {
        if (tick > 30) return;
        if (tick < 23 && tick % 3 == 1) {
            for (LivingEntity victim : nearby(level, origin, 10)) {
                Vec3 pull = origin.subtract(victim.position()).multiply(1, 0, 1).normalize().scale(0.19);
                victim.push(pull.x, 0, pull.z);
                victim.hurtMarked = true;
            }
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, origin.x, origin.y + 1.5, origin.z,
                    25, 2, 0.85, 2, 0.15);
        }
        if (pulse(tick, 30)) circle(level, origin, 5, VIOLET, tick == 30);
        if (tick != 30) return;
        boss.playSound(SoundEvents.PHANTOM_BITE, 2.5F, 0.52F);
        for (LivingEntity victim : nearby(level, origin, 5)) {
            float hp = victim.getHealth();
            if (hit(victim, 1.5F, 1.4)) boss.heal(Math.min(12, (hp - victim.getHealth()) * 0.7F));
        }
    }

    private void cross(ServerLevel level, int tick) {
        int impact = tick <= 22 ? 22 : 38;
        if (!pulse(tick, impact)) return;
        Vec3 axis = impact == 22 ? forward : turn(forward, Math.PI / 4);
        Vec3 normal = turn(axis, Math.PI / 2);
        for (Vec3 dir : List.of(axis, normal)) {
            line(level, mark.subtract(dir.scale(8)), dir, 16, VIOLET, tick == impact);
        }
        if (tick != impact) return;
        burst(level, mark);
        for (LivingEntity victim : nearby(level, mark, 8.1)) {
            Vec3 offset = victim.position().subtract(mark);
            double x = Math.abs(offset.dot(axis));
            double z = Math.abs(offset.dot(normal));
            if (Math.min(x, z) <= 0.95 && Math.max(x, z) <= 8) hit(victim, 1.15F, 0.3);
        }
    }

    private void ripples(ServerLevel level, int tick) {
        if (tick > 42) return;
        int band = tick <= 18 ? 0 : tick <= 30 ? 1 : 2;
        int impact = 18 + band * 12;
        if (!pulse(tick, impact)) return;
        int inner = band * 4;
        int outer = inner + 4;
        if (inner != 0) circle(level, origin, inner, VIOLET, tick == impact);
        circle(level, origin, outer, VIOLET, tick == impact);
        if (tick != impact) return;
        boss.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.75F + band * 0.25F);
        for (LivingEntity victim : nearby(level, origin, outer)) {
            if (victim.position().subtract(origin).horizontalDistance() >= inner) hit(victim, 1, 0.4);
        }
    }

    private boolean validTarget(LivingEntity victim) {
        return (victim instanceof Player || victim == boss.getTarget()) && boss.canAttack(victim)
                && !boss.isAlliedTo(victim) && boss.hasLineOfSight(victim);
    }

    private List<LivingEntity> nearby(ServerLevel level, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius, 2.75, radius);
        return level.getEntitiesOfClass(LivingEntity.class, box, victim -> {
            Vec3 delta = victim.position().subtract(center);
            return Math.abs(delta.y) <= 2.75 && delta.horizontalDistanceSqr() <= radius * radius && validTarget(victim);
        });
    }

    private boolean hit(LivingEntity victim, float factor, double knockback) {
        float damage = (float) boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor;
        if (!victim.hurt(boss.damageSources().mobAttack(boss), damage)) return false;
        if (knockback > 0) victim.knockback(knockback, boss.getX() - victim.getX(), boss.getZ() - victim.getZ());
        return true;
    }

    private static Vec3 turn(Vec3 direction, double radians) {
        return direction.yRot((float) radians);
    }

    private static boolean pulse(int tick, int impact) {
        return tick == impact || tick < impact && tick % 5 == 1;
    }

    private static void line(ServerLevel level, Vec3 start, Vec3 direction, int length,
                             DustParticleOptions color, boolean impact) {
        for (int i = 0; i <= length; i++) dot(level, start.add(direction.scale(i)), color, impact);
    }

    private static void circle(ServerLevel level, Vec3 center, double radius, DustParticleOptions color, boolean impact) {
        int count = Math.max(18, (int) (radius * 4));
        for (int i = 0; i < count; i++) {
            double a = 2 * Math.PI * i / count;
            dot(level, center.add(radius * Math.cos(a), 0, radius * Math.sin(a)), color, impact);
        }
    }

    private static void dot(ServerLevel level, Vec3 pos, DustParticleOptions color, boolean impact) {
        if (impact) {
            level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y + 0.25, pos.z, 2, 0.12, 0.2, 0.12, 0.045);
        } else {
            level.sendParticles(color, pos.x, pos.y + 0.15, pos.z, 1, 0, 0, 0, 0);
        }
    }

    private static void burst(ServerLevel level, Vec3 center) {
        level.sendParticles(ParticleTypes.WITCH, center.x, center.y + 0.6, center.z, 32, 0.7, 0.7, 0.7, 0.08);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.EVOKER_CAST_SPELL,
                SoundSource.HOSTILE, 1, 1.4F);
    }
}
