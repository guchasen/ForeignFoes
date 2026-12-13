package foreignfoes.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Duskbell extends CastingBoss implements GeoEntity {
    public static final String ID = "duskbell";
    private static final String PREFIX = "animation." + ID + ".";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(PREFIX + "idle");
    private static final RawAnimation GLIDE = RawAnimation.begin().thenLoop(PREFIX + "glide");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(PREFIX + "death");
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Duskbell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AWAKENED =
            SynchedEntityData.defineId(Duskbell.class, EntityDataSerializers.BOOLEAN);

    public static final double SWEEP_REACH = 4.5;
    public static final double SAFE_RADIUS = 3;
    public static final double PEAL_REACH = 8;
    public static final double TOLL_REACH = 24;
    public static final double TOLL_RADIUS = 2.25;
    public static final double SWEEP_ANGLE = Math.PI / 3;
    private static final double HEIGHT_TOLERANCE = 2.5;

    public enum Action implements TimedAction {
        NONE("idle", 0),
        SWEEP("sweep", 30, 14),
        PEAL("peal", 62, 24),
        PEAL_ECHO("peal_echo", 62, 24, 40),
        TOLL("toll", 36, 22),
        TOLL_ECHO("toll_echo", 50, 22, 36),
        AWAKEN("awaken", 40, 19);

        final RawAnimation animation;
        final int duration;

        private final int[] impacts;

        Action(String clip, int duration, int... impacts) {
            this.impacts = impacts;
            this.animation = RawAnimation.begin().thenPlayAndHold(PREFIX + clip);
            this.duration = duration;
        }

        public int duration() { return duration; }
        public int waves() { return impacts.length; }
        public int impact(int wave) { return impacts[wave]; }

        public boolean toll() {
            return this == TOLL || this == TOLL_ECHO;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private int actionTick;
    private int cooldown;
    private int pealCooldown;
    private int tollCooldown;
    private boolean lastAttackWasSweep;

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

    @Override
    public Action action() {
        return ACTIONS[entityData.get(ACTION)];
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

        if (action() != Action.NONE) {
            face(cast().yaw());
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
                begin(isAwakened() ? Action.TOLL_ECHO : Action.TOLL, target.position());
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
        begin(next, position());
    }

    private void begin(Action next, Vec3 mark) {
        getNavigation().stop();
        startCast(mark);
        actionTick = 0;
        lastAttackWasSweep = next == Action.SWEEP;
        entityData.set(ACTION, next.ordinal());
        playSound(next == Action.SWEEP ? SoundEvents.IRON_GOLEM_ATTACK : SoundEvents.BELL_RESONATE,
                1.8F, isAwakened() ? 1.2F : 0.75F);
    }

    private void tickAction(ServerLevel level) {
        Action action = action();
        actionTick++;
        switch (action) {
            case SWEEP -> strike(level, action.impact(0), position(), 0, SWEEP_REACH, 1, 1.1);
            case PEAL, PEAL_ECHO -> {
                strike(level, action.impact(0), position(), SAFE_RADIUS, PEAL_REACH, 1.25F, 1.3);
                if (action == Action.PEAL_ECHO && actionTick > action.impact(0)) {
                    strike(level, action.impact(1), position(), 0, SAFE_RADIUS, 1, 1.1);
                }
            }
            case TOLL, TOLL_ECHO -> {
                if (actionTick <= action.impact(0)) {
                    strike(level, action.impact(0), cast().mark(), 0, TOLL_RADIUS, 1, 0.55);
                } else if (action == Action.TOLL_ECHO) {
                    if (actionTick == action.impact(0) + 1) {
                        LivingEntity target = getTarget();
                        if (target != null && canAttack(target) && distanceToSqr(target) <= TOLL_REACH * TOLL_REACH
                                && getSensing().hasLineOfSight(target)) {
                            syncCast(cast().retarget(target.position()));
                        }
                    }
                    strike(level, action.impact(1), cast().mark(), 0, TOLL_RADIUS, 1, 0.55);
                }
            }
            case AWAKEN -> {
                if (actionTick == action.impact(0)) {
                    awaken();
                    playSound(SoundEvents.WARDEN_ROAR, 2, 0.8F);
                }
            }
            default -> {}
        }
        if (actionTick >= action.duration) {
            entityData.set(ACTION, Action.NONE.ordinal());
            cooldown = isAwakened() ? 10 : 17;
        }
    }

    private boolean exposed() {
        Action action = action();
        return (action == Action.PEAL || action == Action.PEAL_ECHO) && actionTick > action.impact(action.waves() - 1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, exposed() ? amount * 1.5F : amount);
    }

    // The same center and radii drive the warning and the hit test. The sweep covers the forward 120 degrees.
    private void strike(ServerLevel level, int impact, Vec3 center, double inner, double outer,
                        float multiplier, double knockback) {
        if (actionTick != impact) return;
        boolean sweep = action() == Action.SWEEP;

        playSound(sweep ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.BELL_BLOCK, 2, isAwakened() ? 1.1F : 0.7F);
        Vec3 forward = cast().forward();
        AABB area = new AABB(center, center).inflate(outer, HEIGHT_TOLERANCE, outer);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!(victim instanceof Player || victim == getTarget()) || !canAttack(victim)
                    || isAlliedTo(victim) || !hasLineOfSight(victim)) continue;
            Vec3 delta = victim.position().subtract(center);
            double distance = delta.horizontalDistance();
            if (distance < inner || distance > outer || Math.abs(delta.y) > HEIGHT_TOLERANCE) continue;
            if (sweep && delta.dot(forward) < distance * Math.cos(SWEEP_ANGLE)) continue;
            if (victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier)) {
                victim.knockback(knockback, getX() - victim.getX(), getZ() - victim.getZ());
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
        Action current = action();
        if (current != Action.NONE) return state.setAndContinue(current.animation);
        return state.setAndContinue(state.isMoving() ? GLIDE : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
