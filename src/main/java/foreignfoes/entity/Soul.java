package foreignfoes.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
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

import static foreignfoes.entity.SoulMove.*;

public final class Soul extends CastingBoss implements GeoEntity {
    public static final String ID = "soul";
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(Soul.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Soul.class, EntityDataSerializers.INT);
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("animation.soul.death");

    public enum Phase {
        DAO("dao", BossEvent.BossBarColor.RED, CRESCENT, SUNDERING, WHEEL, REVERSE),
        JIAN("jian", BossEvent.BossBarColor.WHITE, PIERCE, RAIN, FALLING_STAR, CROSS),
        FIST("fist", BossEvent.BossBarColor.YELLOW, CHAIN, BAJI, WHIRLWIND, PALM);

        final String key;
        final BossEvent.BossBarColor color;
        final SoulMove[] attacks;
        final RawAnimation idle, walk, run, hurt;

        Phase(String key, BossEvent.BossBarColor color, SoulMove... attacks) {
            this.key = key;
            this.color = color;
            this.attacks = attacks;
            String prefix = "animation.soul." + key;
            idle = RawAnimation.begin().thenLoop(prefix + "_idle");
            walk = RawAnimation.begin().thenLoop(prefix + "_walk");
            run = RawAnimation.begin().thenLoop(prefix + "_run");
            hurt = RawAnimation.begin().thenPlayAndHold(prefix + "_hurt");
        }
    }

    private static final Phase[] PHASES = Phase.values();
    private static final SoulMove[] MOVES = SoulMove.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            Phase.DAO.color, BossEvent.BossBarOverlay.PROGRESS);
    private final SoulCombat combat = new SoulCombat(this);
    private SoulMove pending = ARRIVAL;
    private int elapsed;
    private int cooldown;
    private boolean protectingPhase;
    private boolean depleted;

    public Soul(EntityType<? extends Soul> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.1F);
        updateBar();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.ATTACK_DAMAGE, 7);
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
        entityData.define(PHASE, 0);
        entityData.define(ACTION, NONE.ordinal());
    }

    public Phase phase() {
        return PHASES[entityData.get(PHASE)];
    }

    @Override
    public SoulMove action() {
        return MOVES[entityData.get(ACTION)];
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3, 2, 3);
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

    private void updateBar() {
        bar.setName(Component.translatable("boss.foreignfoes.soul." + phase().key, getDisplayName()));
        bar.setColor(phase().color);
        bar.setProgress(getHealth() / getMaxHealth());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SoulPhase", phase().ordinal());
        tag.putBoolean("SoulSwitching", switching());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PHASE, Mth.clamp(tag.getInt("SoulPhase"), 0, PHASES.length - 1));
        // The new health pool is already committed. Only replay the switch, never the refill or attacks.
        pending = tag.contains("SoulPhase") ? NONE : ARRIVAL;
        if (tag.getBoolean("SoulSwitching") && phase() != Phase.DAO)
            pending = phase() == Phase.JIAN ? DRAW : RELEASE;
        updateBar();
    }

    private boolean switching() {
        return action() == DRAW || action() == RELEASE || pending == DRAW || pending == RELEASE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (switching() || action() == ARRIVAL)) return false;
        return super.hurt(source, amount);
    }

    // Detect a depleted bar after mitigation, before vanilla can run totem, death and loot handling.
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        protectingPhase = phase() != Phase.FIST && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        depleted = false;
        try {
            super.actuallyHurt(source, amount);
        } finally {
            protectingPhase = false;
        }
        if (depleted && !level().isClientSide) {
            entityData.set(PHASE, phase().ordinal() + 1);
            setHealth(getMaxHealth());
            begin(phase() == Phase.JIAN ? DRAW : RELEASE, position());
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5F, 0.72F);
        }
        updateBar();
    }

    @Override
    public void setHealth(float health) {
        if (protectingPhase && health <= 0) {
            depleted = true;
            health = 1;
        }
        super.setHealth(health);
    }

    private void stopMoving() {
        getNavigation().stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        setSprinting(false);
        setDeltaMovement(0, getDeltaMovement().y, 0);
    }

    private void begin(SoulMove move, Vec3 destination) {
        stopMoving();
        pending = NONE;
        elapsed = 0;
        startCast(destination);
        entityData.set(ACTION, move.ordinal());
    }

    @Override
    protected float tickHeadTurn(float bodyRot, float distance) {
        if (action() == NONE || cast() == null) return super.tickHeadTurn(bodyRot, distance);
        yBodyRot = cast().yaw();
        setYHeadRot(yBodyRot);
        return distance;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        updateBar();
        if (pending != NONE) begin(pending, position());
        SoulMove move = action();
        if (move != NONE) {
            setYRot(cast().yaw());
            combat.tick(move, ++elapsed);
            if (elapsed >= move.duration()) {
                entityData.set(ACTION, NONE.ordinal());
                cooldown = move.attacking() ? 13 - phase().ordinal() * 2 : 7;
            }
            return;
        }

        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();
        if (target == null || !canAttack(target)) {
            getNavigation().stop();
            setSprinting(false);
            return;
        }
        Vec3 delta = target.position().subtract(position());
        boolean visible = getSensing().hasLineOfSight(target) && Math.abs(delta.y) <= SoulCombat.HEIGHT;
        double distance = delta.horizontalDistance();
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        setYRot(Mth.approachDegrees(getYRot(), yaw, 18));
        setYHeadRot(getYRot());
        if (visible && cooldown == 0 && (onGround() || isInWater()) && distance <= 15) {
            if (Math.abs(Mth.wrapDegrees(yaw - getYRot())) > 1) {
                stopMoving();
                return;
            }
            var plan = combat.choose(distance);
            if (plan != null) {
                begin(plan.move(), plan.destination());
                return;
            }
        }
        if (visible && distance < 2) {
            stopMoving();
        } else {
            setSprinting(distance > 7);
            if (tickCount % 6 == 0 || getNavigation().isDone()) getNavigation().moveTo(target, 1);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, this::animate));
    }

    private PlayState animate(AnimationState<Soul> state) {
        if (isDeadOrDying()) return state.setAndContinue(DEATH);
        if (action() != NONE) return state.setAndContinue(action().clip);
        Phase phase = phase();
        if (hurtTime > 0) return state.setAndContinue(phase.hurt);
        if (!state.isMoving()) return state.setAndContinue(phase.idle);
        return state.setAndContinue(isSprinting() ? phase.run : phase.walk);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
