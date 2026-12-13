package foreignfoes.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Duskbell extends Monster implements GeoEntity {
    public static final String ID = "duskbell";
    private static final String PREFIX = "animation." + ID + ".";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(PREFIX + "idle");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop(PREFIX + "glide");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(PREFIX + "death");
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Duskbell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AWAKENED =
            SynchedEntityData.defineId(Duskbell.class, EntityDataSerializers.BOOLEAN);

    private static final DustParticleOptions JADE = new DustParticleOptions(new Vector3f(0.15F, 1, 0.85F), 1.4F);
    private static final DustParticleOptions EMBER = new DustParticleOptions(new Vector3f(1, 0.32F, 0.05F), 1.5F);
    private static final double SWEEP_REACH = 4.5;
    private static final double SAFE_RADIUS = 3;
    private static final double PEAL_REACH = 8;
    private static final double TOLL_REACH = 24;
    private static final double HEIGHT_TOLERANCE = 2.5;

    private enum Action {
        NONE("idle", 0),
        SWEEP("sweep", 30),
        PEAL("peal", 62),
        PEAL_ECHO("peal_echo", 62),
        TOLL("toll", 36),
        TOLL_ECHO("toll_echo", 50),
        AWAKEN("awaken", 40);

        final RawAnimation animation;
        final int duration;

        Action(String clip, int duration) {
            this.animation = RawAnimation.begin().thenPlayAndHold(PREFIX + clip);
            this.duration = duration;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private Action action = Action.NONE;
    private int actionTick;
    private int cooldown;
    private int pealCooldown;
    private int tollCooldown;
    private boolean lastAttackWasSweep;
    private float lockedYaw;
    private Vec3 mark;

    public Duskbell(EntityType<? extends Duskbell> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 12);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, Action.NONE.ordinal());
        entityData.define(AWAKENED, false);
    }

    public boolean isAwakened() {
        return entityData.get(AWAKENED);
    }

    private void awaken() {
        entityData.set(AWAKENED, true);
        bar.setColor(BossEvent.BossBarColor.RED);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Awakened", isAwakened());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Awakened")) {
            awaken();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setName(getDisplayName());
        if (cooldown > 0) cooldown--;
        if (pealCooldown > 0) pealCooldown--;
        if (tollCooldown > 0) tollCooldown--;

        if (action != Action.NONE) {
            face(lockedYaw);
            tickAction(level);
            return;
        }
        if (!isAwakened() && getHealth() <= getMaxHealth() / 2) {
            begin(Action.AWAKEN);
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !canAttack(target)) {
            getNavigation().stop();
            return;
        }
        Vec3 delta = target.position().subtract(position());
        face((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        double distance = delta.horizontalDistance();
        boolean sameHeight = Math.abs(delta.y) <= HEIGHT_TOLERANCE;
        boolean inReach = sameHeight && distance <= SWEEP_REACH;
        boolean visible = getSensing().hasLineOfSight(target);
        if (visible && cooldown == 0) {
            if (sameHeight && distance <= PEAL_REACH && pealCooldown == 0
                    && (distance >= SAFE_RADIUS || lastAttackWasSweep)) {
                begin(isAwakened() ? Action.PEAL_ECHO : Action.PEAL);
                pealCooldown = 150;
                return;
            }
            if (inReach) {
                begin(Action.SWEEP);
                return;
            }
            if (delta.lengthSqr() <= TOLL_REACH * TOLL_REACH && tollCooldown == 0) {
                mark = target.position();
                begin(isAwakened() ? Action.TOLL_ECHO : Action.TOLL);
                tollCooldown = 105;
                return;
            }
        }
        if (visible && inReach && distance < SAFE_RADIUS) {
            getNavigation().stop();
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(target, 1.1);
        }
    }

    private void face(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void begin(Action next) {
        getNavigation().stop();
        lockedYaw = getYRot();
        actionTick = 0;
        action = next;
        lastAttackWasSweep = next == Action.SWEEP;
        entityData.set(ACTION, next.ordinal());
        playSound(next == Action.SWEEP ? SoundEvents.IRON_GOLEM_ATTACK : SoundEvents.BELL_RESONATE,
                1.8F, isAwakened() ? 1.2F : 0.75F);
    }

    private void tickAction(ServerLevel level) {
        actionTick++;
        switch (action) {
            case SWEEP -> strike(level, 14, position(), 0, SWEEP_REACH, 1, 1.1);
            case PEAL, PEAL_ECHO -> {
                strike(level, 24, position(), SAFE_RADIUS, PEAL_REACH, 1.25F, 1.3);
                if (action == Action.PEAL_ECHO && actionTick > 24) {
                    strike(level, 40, position(), 0, SAFE_RADIUS, 1, 1.1);
                }
                if (exposed()) {
                    level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.3, getZ(), 3,
                            0.55, 0.35, 0.55, 0.04);
                }
            }
            case TOLL, TOLL_ECHO -> {
                if (actionTick <= 22) {
                    strike(level, 22, mark, 0, 2.25, 1, 0.55);
                } else if (action == Action.TOLL_ECHO) {
                    if (actionTick == 23) {
                        LivingEntity target = getTarget();
                        if (target != null && canAttack(target) && distanceToSqr(target) <= TOLL_REACH * TOLL_REACH
                                && getSensing().hasLineOfSight(target)) {
                            mark = target.position();
                        }
                    }
                    strike(level, 36, mark, 0, 2.25, 1, 0.55);
                }
            }
            case AWAKEN -> {
                if (actionTick == 19) {
                    awaken();
                    playSound(SoundEvents.WARDEN_ROAR, 2, 0.8F);
                    level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.5, getZ(), 90, 1, 1, 1, 0.15);
                }
            }
            default -> {}
        }
        if (actionTick >= action.duration) {
            action = Action.NONE;
            entityData.set(ACTION, action.ordinal());
            cooldown = isAwakened() ? 10 : 17;
        }
    }

    private boolean exposed() {
        return action == Action.PEAL && actionTick > 24 || action == Action.PEAL_ECHO && actionTick > 40;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, exposed() ? amount * 1.5F : amount);
    }

    // The same center and radii drive the warning and the hit test. The sweep covers the forward 120 degrees.
    private void strike(ServerLevel level, int impact, Vec3 center, double inner, double outer,
                        float multiplier, double knockback) {
        if (actionTick > impact) return;
        boolean sweep = action == Action.SWEEP;
        if (actionTick % 4 == 1 || actionTick == impact) {
            outline(level, center, outer, sweep, actionTick == impact);
            if (inner > 0) outline(level, center, inner, false, actionTick == impact);
        }
        if (actionTick != impact) return;

        playSound(sweep ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.BELL_BLOCK, 2, isAwakened() ? 1.1F : 0.7F);
        if (action == Action.TOLL || action == Action.TOLL_ECHO) {
            level.sendParticles(isAwakened() ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                    center.x, center.y + 1, center.z, 48, 0.7, 1.1, 0.7, 0.06);
        }
        Vec3 forward = Vec3.directionFromRotation(0, lockedYaw);
        AABB area = new AABB(center, center).inflate(outer, HEIGHT_TOLERANCE, outer);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!(victim instanceof Player || victim == getTarget()) || !canAttack(victim)
                    || isAlliedTo(victim) || !hasLineOfSight(victim)) continue;
            Vec3 delta = victim.position().subtract(center);
            double distance = delta.horizontalDistance();
            if (distance < inner || distance > outer || Math.abs(delta.y) > HEIGHT_TOLERANCE) continue;
            if (sweep && delta.dot(forward) < distance * 0.5) continue;
            if (victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier)) {
                victim.knockback(knockback, getX() - victim.getX(), getZ() - victim.getZ());
            }
        }
    }

    private void outline(ServerLevel level, Vec3 center, double radius, boolean sweep, boolean impact) {
        double angle = sweep ? Math.PI / 3 : Math.PI;
        int steps = Mth.ceil(radius * angle * 3);
        for (int i = 0; i < steps || sweep && i == steps; i++) {
            double yaw = Math.toRadians(lockedYaw) - angle + 2 * angle * i / steps;
            double x = center.x - radius * Math.sin(yaw);
            double z = center.z + radius * Math.cos(yaw);
            if (impact) {
                level.sendParticles(isAwakened() ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                        x, center.y + 0.35, z, 2, 0.1, 0.25, 0.1, 0.04);
            } else {
                level.sendParticles(isAwakened() ? EMBER : JADE, x, center.y + 0.18, z, 1, 0, 0, 0, 0);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, this::animate));
    }

    private PlayState animate(AnimationState<Duskbell> state) {
        if (isDeadOrDying()) return state.setAndContinue(DEATH);
        Action current = Action.values()[entityData.get(ACTION)];
        if (current != Action.NONE) return state.setAndContinue(current.animation);
        return state.setAndContinue(state.isMoving() ? GLIDE : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
