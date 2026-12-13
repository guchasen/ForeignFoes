package foreignfoes.entity;

import static foreignfoes.entity.DreamreaverCast.*;

import foreignfoes.entity.Dreamreaver.Action;
import java.util.List;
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

final class DreamreaverCombat {
    private final Dreamreaver boss;
    private Vec3 origin;
    private Vec3 mark;

    DreamreaverCombat(Dreamreaver boss) {
        this.boss = boss;
    }

    void prepare(Action action, LivingEntity target) {
        origin = boss.position();
        mark = target.position();
        boss.syncCast(new DreamreaverCast(origin, mark, boss.getYRot(), boss.level().getGameTime()));
        boss.playSound(switch (action) {
            case GAZE, PRISM -> SoundEvents.WARDEN_SONIC_CHARGE;
            case SQUALL, POLLEN -> SoundEvents.PHANTOM_FLAP;
            case FEAST, LASH -> SoundEvents.PHANTOM_SWOOP;
            default -> SoundEvents.EVOKER_CAST_SPELL;
        }, 1.7F, 0.85F);
    }

    void tick(ServerLevel level, Action action, int tick) {
        if (action == Action.FEAST && tick < 23 && tick % 3 == 1) {
            for (LivingEntity victim : nearby(level, origin, action.reach)) {
                Vec3 pull = origin.subtract(victim.position()).multiply(1, 0, 1).normalize().scale(0.19);
                victim.push(pull.x, 0, pull.z);
                victim.hurtMarked = true;
            }
        }

        for (int wave = 0; wave < action.waves(); wave++) {
            if (action == Action.SEEDS && wave + 1 < action.waves() && tick == action.impact(wave) + 1) {
                LivingEntity target = boss.getTarget();
                if (target != null && validTarget(target) && boss.distanceToSqr(target) <= action.reach * action.reach) {
                    mark = target.position();
                }
                boss.syncCast(boss.cast().retarget(mark));
            }
            if (tick != action.impact(wave)) continue;
            switch (action) {
                case LASH, SQUALL -> cone(level, action);
                case GAZE, PRISM -> rays(level, action);
                case SEEDS -> {
                    burst(level, mark);
                    for (LivingEntity victim : nearby(level, mark, SEED_RADIUS)) hit(victim, 0.65F, 0.2);
                }
                case POLLEN -> pollen(level);
                case FEAST -> feast(level);
                case CROSS -> cross(level, wave);
                case RIPPLES -> ripples(level, wave);
                default -> {}
            }
        }
    }

    private void cone(ServerLevel level, Action action) {
        boolean wind = action == Action.SQUALL;
        double radians = halfAngle(action);
        Vec3 forward = boss.cast().forward();
        boss.playSound(wind ? SoundEvents.PHANTOM_FLAP : SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.65F);
        for (LivingEntity victim : nearby(level, origin, action.reach)) {
            Vec3 delta = victim.position().subtract(origin);
            if (delta.dot(forward) < delta.horizontalDistance() * Math.cos(radians)) continue;
            if (hit(victim, wind ? 0.8F : 1.1F, wind ? 2.2 : 0.55) && wind) {
                victim.push(0, 0.35, 0);
                victim.hurtMarked = true;
            }
        }
    }

    private void rays(ServerLevel level, Action action) {
        boolean split = action == Action.PRISM;
        Vec3 eye = boss.cast().eye(action);
        Vec3[] directions = boss.cast().rays(action);
        boss.playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.3F, split ? 1.45F : 0.9F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                boss.getBoundingBox().inflate(26), this::validTarget)) {
            for (Vec3 direction : directions) {
                if (victim.getBoundingBox().inflate(BEAM_RADIUS).clip(eye, eye.add(direction.scale(BEAM_LENGTH))).isPresent()) {
                    hit(victim, split ? 1.1F : 1.25F, 0.35);
                    break;
                }
            }
        }
    }

    private void pollen(ServerLevel level) {
        for (int i = -1; i <= 1; i++) {
            Vec3 center = boss.cast().pollen(i);
            burst(level, center);
            for (LivingEntity victim : nearby(level, center, POLLEN_RADIUS)) {
                if (hit(victim, 0.55F, 0)) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), boss);
                }
            }
        }
    }

    private void feast(ServerLevel level) {
        boss.playSound(SoundEvents.PHANTOM_BITE, 2.5F, 0.52F);
        for (LivingEntity victim : nearby(level, origin, FEAST_RADIUS)) {
            float hp = victim.getHealth();
            if (hit(victim, 1.5F, 1.4)) boss.heal(Math.min(12, (hp - victim.getHealth()) * 0.7F));
        }
    }

    private void cross(ServerLevel level, int wave) {
        Vec3 axis = boss.cast().crossAxis(wave);
        Vec3 normal = axis.yRot((float) Math.PI / 2);
        burst(level, mark);
        for (LivingEntity victim : nearby(level, mark, 8.1)) {
            Vec3 offset = victim.position().subtract(mark);
            double x = Math.abs(offset.dot(axis));
            double z = Math.abs(offset.dot(normal));
            if (Math.min(x, z) <= CROSS_RADIUS && Math.max(x, z) <= CROSS_LENGTH) hit(victim, 1.15F, 0.3);
        }
    }

    private void ripples(ServerLevel level, int band) {
        double inner = band * BAND_WIDTH;
        double outer = inner + BAND_WIDTH;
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

    private static void burst(ServerLevel level, Vec3 center) {
        level.playSound(null, center.x, center.y, center.z, SoundEvents.EVOKER_CAST_SPELL,
                SoundSource.HOSTILE, 1, 1.4F);
    }
}
