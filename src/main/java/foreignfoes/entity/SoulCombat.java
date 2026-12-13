package foreignfoes.entity;

import foreignfoes.ForeignFoes;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class SoulCombat {
    static final double HEIGHT = 2.25;
    private static final ResourceKey<DamageType> FOLLOW_UP = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(ForeignFoes.MOD_ID, "soul_combo"));

    record Plan(SoulMove move, Vec3 destination) {}

    private final Soul boss;
    private final Set<Integer> struck = new HashSet<>();
    private SoulMove previous;
    private boolean blocked;

    SoulCombat(Soul boss) {
        this.boss = boss;
    }

    Plan choose(double distance) {
        SoulMove[] moves = boss.phase().attacks;
        Vec3 forward = Vec3.directionFromRotation(0, boss.getYRot());
        double clear = 0;
        Plan choice = null;
        int count = 0;
        for (SoulMove move : moves) {
            boolean spin = move.shape == SoulMove.Shape.CIRCLE;
            double advance = Math.min(move.travel, Math.max(0, distance + (spin ? 1 : -1.6)));
            if (distance - advance > move.reach) continue;
            if (advance > clear) clear = clearDistance(forward, advance);
            double step = Math.min(clear, advance);
            if (distance - step > move.reach) continue;
            if (choice != null && move == previous) continue;
            if (choice == null || choice.move == previous || boss.getRandom().nextInt(count + 1) == 0)
                choice = new Plan(move, boss.position().add(forward.scale(step)));
            if (move != previous) count++;
        }
        if (choice != null) {
            previous = choice.move;
            blocked = false;
            struck.clear();
            boss.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.65F + boss.phase().ordinal() * 0.22F);
        }
        return choice;
    }

    // Probe the complete body and the floor, both when telegraphing and during the actual dash.
    private double clearDistance(Vec3 forward, double distance) {
        double clear = 0;
        while (clear < distance) {
            double next = Math.min(distance, clear + 0.35);
            AABB box = boss.getBoundingBox().move(forward.scale(next));
            if (!boss.level().getWorldBorder().isWithinBounds(box) || !boss.level().noCollision(boss, box)
                    || boss.level().containsAnyLiquid(box)
                    || !boss.level().getBlockCollisions(boss, box.move(0, -0.7, 0)).iterator().hasNext()) break;
            clear = next;
        }
        return clear;
    }

    void tick(SoulMove move, int tick) {
        if (move.attacking() && !blocked && tick >= move.dashStart && tick < move.impact(0)) {
            BossCast cast = boss.cast();
            Vec3 forward = cast.forward();
            double remaining = cast.mark().subtract(boss.position()).dot(forward);
            if (remaining > 0.01) {
                double step = remaining / (move.impact(0) - tick);
                double clear = clearDistance(forward, step);
                boss.move(MoverType.SELF, forward.scale(clear));
                if (clear < step || boss.horizontalCollision) {
                    blocked = true;
                    boss.syncCast(new BossCast(cast.origin(), boss.position(), cast.yaw(), cast.start()));
                }
            }
        }
        for (int wave = 0; wave < move.waves(); wave++) {
            if (tick != move.impact(wave)) continue;
            if (move.attacking()) strike(move, wave);
            else boss.playSound(wave == 0 ? SoundEvents.BEACON_ACTIVATE : SoundEvents.ANVIL_LAND,
                    1.1F, 1.1F + wave * 0.25F);
        }
    }

    private void strike(SoulMove move, int wave) {
        boolean last = wave == move.waves() - 1;
        Vec3 forward = boss.cast().forward();
        Vec3 center = move.center(boss.position(), forward);
        var sound = switch (move.shape) {
            case SLAM -> SoundEvents.GENERIC_EXPLODE;
            case LINE -> SoundEvents.TRIDENT_THROW;
            default -> boss.phase() == Soul.Phase.FIST ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP;
        };
        boss.playSound(sound, 1.25F, 1.05F + wave * 0.16F);
        AABB box = new AABB(center, center).inflate(move.reach + move.halfWidth, HEIGHT, move.reach + move.halfWidth);
        for (LivingEntity victim : boss.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (!(victim instanceof Player || victim == boss.getTarget()) || !boss.canAttack(victim)
                    || boss.isAlliedTo(victim) || !boss.hasLineOfSight(victim)) continue;
            Vec3 offset = victim.position().subtract(center);
            if (Math.abs(offset.y) > HEIGHT || !move.contains(offset, forward)) continue;

            // Only subsequent hits of this combo bypass the usual ten-tick hurt cooldown.
            DamageSource source = struck.contains(victim.getId())
                    ? new DamageSource(boss.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                            .getHolderOrThrow(FOLLOW_UP), boss)
                    : boss.damageSources().mobAttack(boss);
            float amount = (float) boss.getAttributeValue(Attributes.ATTACK_DAMAGE) * move.damage / 7;
            if (!victim.hurt(source, amount)) continue;
            struck.add(victim.getId());
            if (last) {
                double push = move == SoulMove.PALM ? 1.5 : move.shape == SoulMove.Shape.SLAM ? 1 : 0.55;
                victim.knockback(push, -offset.x, -offset.z);
            }
        }
    }
}
