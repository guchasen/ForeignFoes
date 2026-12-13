package foreignfoes.entity;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class Cinderspine extends Monster implements GeoEntity {
    public static final String ID = "cinderspine";
    private static final String PREFIX = "animation." + ID + ".";
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(PREFIX + "idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop(PREFIX + "walk");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(PREFIX + "death");

    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Cinderspine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LEFT =
            SynchedEntityData.defineId(Cinderspine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RIGHT =
            SynchedEntityData.defineId(Cinderspine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STINGER =
            SynchedEntityData.defineId(Cinderspine.class, EntityDataSerializers.FLOAT);
    private static final int CLAW_HP = 70;
    private static final int STINGER_HP = 55;
    private static final double CRUSH_RADIUS = 2.65;
    private static final double VENOM_RADIUS = 2.8;

    private enum Action {
        NONE("idle", 0),
        LEFT_CRUSH("crush_left", 36),
        RIGHT_CRUSH("crush_right", 36),
        VENOM("venom", 40),
        BITE("bite", 26),
        RUSH("rush", 44),
        STAGGER("stagger", 34);

        final RawAnimation animation;
        final int duration;

        Action(String clip, int duration) {
            this.animation = RawAnimation.begin().thenPlayAndHold(PREFIX + clip);
            this.duration = duration;
        }
    }

    private static final Action[] ACTIONS = Action.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);

    private final CinderspinePart left = new CinderspinePart(this, "left_claw", 2.65F, 1.8F, LEFT, CLAW_HP);
    private final CinderspinePart right = new CinderspinePart(this, "right_claw", 2.65F, 1.8F, RIGHT, CLAW_HP);
    private final CinderspinePart stinger = new CinderspinePart(this, "stinger", 1.65F, 2.7F, STINGER, STINGER_HP);
    private final CinderspinePart head = new CinderspinePart(this, "head", 2, 2, null, 0);
    private final CinderspinePart[] parts = {left, right, stinger, head};
    private final Set<Integer> rammed = new HashSet<>();
    private int actionTick;
    private int cooldown;
    private int venomCooldown;
    private int rushCooldown;
    private boolean preferRight;
    private boolean lastWasCrush;
    private Vec3 mark;

    public Cinderspine(EntityType<? extends Cinderspine> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.25F);
        // Reserve a contiguous ID range as Forge does for the Ender Dragon.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 14);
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
        entityData.define(LEFT, (float) CLAW_HP);
        entityData.define(RIGHT, (float) CLAW_HP);
        entityData.define(STINGER, (float) STINGER_HP);
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public CinderspinePart[] getParts() {
        return parts;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) parts[i].setId(id + i + 1);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(5, 5, 5);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        updateParts();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && action() != Action.NONE) actionTick++;
        yBodyRot = getYRot();
        updateParts();
    }

    private void updateParts() {
        for (var part : parts) part.setOldPosAndRot();
        moveClaw(left, -1, Action.LEFT_CRUSH);
        moveClaw(right, 1, Action.RIGHT_CRUSH);
        double lift = action() == Action.VENOM ? pose(13, 13, 18, 23, 34, 1, -1) : 0;
        double slump = action() == Action.STAGGER
                ? Mth.clamp(Math.min(actionTick / 10.0, (34 - actionTick) / 7.0), 0, 1) : 0;
        stinger.setPos(local(0, 3.35 + lift * 0.35 - slump * 0.8, 1 - lift * 0.55));
        head.setPos(local(0, 0.48 - slump * 0.4, 2.8));
    }

    private void moveClaw(CinderspinePart claw, int side, Action crush) {
        double x = 51, y = 10, z = 60;
        if (action() == crush) {
            // Match the arm's translation keys in the Blockbench clip (16 pixels per block).
            x += pose(12, 16, 20, 24, 36, 5, -26);
            y += pose(12, 16, 20, 24, 36, 16, -8);
            z += pose(12, 16, 20, 24, 36, -4, 7);
        } else if (action() == Action.STAGGER) {
            y += pose(5, 5, 11, 27, 34, 6, -6);
        }
        claw.setPos(local(side * x / 16, y / 16, z / 16));
    }

    private double pose(int up, int hold, int down, int rest, int end, double peak, double impact) {
        if (actionTick < up) return peak * actionTick / up;
        if (actionTick <= hold) return peak;
        if (actionTick < down) return Mth.lerp((double) (actionTick - hold) / (down - hold), peak, impact);
        if (actionTick <= rest) return impact;
        if (actionTick >= end) return 0;
        return impact * (end - actionTick) / (end - rest);
    }

    private Vec3 local(double right, double height, double forward) {
        Vec3 facing = Vec3.directionFromRotation(0, getYRot());
        return position().add(facing.x * forward - facing.z * right, height,
                facing.z * forward + facing.x * right);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        for (var part : parts) part.saveDurability(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (var part : parts) part.loadDurability(tag);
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

    private Action action() {
        return ACTIONS[entityData.get(ACTION)];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) actionTick = 0;
    }

    private void begin(Action action) {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        actionTick = 0;
        entityData.set(ACTION, action.ordinal());
        rammed.clear();
        lastWasCrush = action == Action.LEFT_CRUSH || action == Action.RIGHT_CRUSH;
        if (action != Action.STAGGER) {
            playSound(action == Action.VENOM ? SoundEvents.SPIDER_AMBIENT : SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
        }
    }

    void breakPart(CinderspinePart part, Component name) {
        begin(Action.STAGGER);
        playSound(SoundEvents.ANVIL_BREAK, 2, 0.65F);
        var level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.LAVA, part.getX(), part.getY(0.5), part.getZ(), 24, 0.65, 0.5, 0.65, 0.1);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, part.getX(), part.getY(0.5), part.getZ(), 30, 0.6, 0.4, 0.6, 0.05);
        for (ServerPlayer player : bar.getPlayers()) {
            player.displayClientMessage(Component.translatable("message.foreignfoes.part_broken", name), true);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, action() == Action.STAGGER ? amount * 1.5F : amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setName(getDisplayName());
        if (cooldown > 0) cooldown--;
        if (venomCooldown > 0) venomCooldown--;
        if (rushCooldown > 0) rushCooldown--;
        if (action() != Action.NONE) {
            tickAction((ServerLevel) level());
            return;
        }

        LivingEntity target = getTarget();
        if (target == null || !canAttack(target)) {
            getNavigation().stop();
            return;
        }
        Vec3 delta = target.position().subtract(position());
        float heading = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        setYRot(Mth.approachDegrees(getYRot(), heading, 6));
        setYHeadRot(getYRot());
        double distance = delta.horizontalDistance();
        boolean visible = getSensing().hasLineOfSight(target);
        boolean levelGround = Math.abs(delta.y) < 2.5;
        boolean crush = levelGround && distance <= 5.8 && (!left.isBroken() || !right.isBroken())
                && (!lastWasCrush || distance > 4.3);
        boolean bite = levelGround && distance <= 4.3;
        boolean venom = !stinger.isBroken() && venomCooldown == 0 && delta.lengthSqr() <= 26 * 26;
        boolean rush = levelGround && distance > 6 && distance < 17 && rushCooldown == 0;
        if (visible && cooldown == 0 && (crush || bite || venom || rush)) {
            // A wide mob's next path node can be several blocks to one side of its target.
            // Clear the pending movement before turning so it cannot override the wind-up.
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            if (Math.abs(Mth.wrapDegrees(heading - getYRot())) > 1) return;
            if (crush) {
                boolean useRight = left.isBroken() || preferRight && !right.isBroken();
                begin(useRight ? Action.RIGHT_CRUSH : Action.LEFT_CRUSH);
                preferRight = !useRight;
            } else if (bite) {
                begin(Action.BITE);
            } else if (venom) {
                mark = target.position();
                begin(Action.VENOM);
                venomCooldown = 115;
            } else {
                begin(Action.RUSH);
                rushCooldown = 100;
            }
            return;
        }
        if (visible && levelGround && distance < 4) {
            getNavigation().stop();
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(target, 1.15);
        }
    }

    private void tickAction(ServerLevel level) {
        actionTick++;
        switch (action()) {
            case LEFT_CRUSH, RIGHT_CRUSH -> {
                double side = action() == Action.LEFT_CRUSH ? -1.55 : 1.55;
                Vec3 center = local(side, 0, 4.15);
                if (actionTick < 20 && actionTick % 4 == 1) warn(level, center, CRUSH_RADIUS);
                if (actionTick == 20) impact(level, center, CRUSH_RADIUS, 1.25F, 1.15);
            }
            case BITE -> {
                if (actionTick == 11) impact(level, local(0, 0, 3), 1.95, 1, 0.6);
            }
            case VENOM -> {
                if (actionTick < 28 && actionTick % 4 == 1) warn(level, mark, VENOM_RADIUS);
                if (actionTick >= 18 && actionTick < 28) {
                    double t = (actionTick - 18) / 10.0;
                    Vec3 shot = stinger.getBoundingBox().getCenter().lerp(mark, t);
                    level.sendParticles(ParticleTypes.SNEEZE, shot.x, shot.y + 7 * t * (1 - t), shot.z, 12,
                            0.18, 0.18, 0.18, 0.02);
                }
                if (actionTick == 28) impact(level, mark, VENOM_RADIUS, 0.8F, 0.3);
            }
            case RUSH -> {
                if (actionTick < 16 && actionTick % 5 == 1) {
                    for (int i = 3; i <= 13; i++) {
                        Vec3 point = local(0, 0.2, i);
                        level.sendParticles(ParticleTypes.FLAME, point.x, point.y, point.z, 2, 0.1, 0, 0.1, 0);
                    }
                }
                if (actionTick >= 16 && actionTick < 30) {
                    Vec3 motion = Vec3.directionFromRotation(0, getYRot()).scale(0.72);
                    setDeltaMovement(motion.x, getDeltaMovement().y, motion.z);
                    impact(level, local(0, 0, 2.6), 2.35, 1.15F, 1.6);
                } else if (actionTick == 30) {
                    setDeltaMovement(0, getDeltaMovement().y, 0);
                }
            }
            case STAGGER -> level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.5, getZ(),
                    2, 0.6, 0.15, 0.6, 0.02);
            default -> {}
        }
        if (actionTick >= action().duration) {
            entityData.set(ACTION, Action.NONE.ordinal());
            cooldown = 13;
        }
    }

    private void warn(ServerLevel level, Vec3 center, double radius) {
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.sendParticles(action() == Action.VENOM ? ParticleTypes.SNEEZE : ParticleTypes.FLAME,
                    center.x + radius * Math.cos(angle), center.y + 0.18, center.z + radius * Math.sin(angle),
                    1, 0, 0, 0, 0);
        }
    }

    private void impact(ServerLevel level, Vec3 center, double radius, float power, double push) {
        boolean venom = action() == Action.VENOM;
        boolean rushing = action() == Action.RUSH;
        if (!rushing) {
            playSound(venom ? SoundEvents.SLIME_SQUISH : SoundEvents.GENERIC_EXPLODE, 1.6F, 0.85F);
        }
        level.sendParticles(venom ? ParticleTypes.SNEEZE : ParticleTypes.POOF,
                center.x, center.y + 0.3, center.z, rushing ? 4 : 32, 0.9, 0.35, 0.9, 0.08);
        AABB area = new AABB(center, center).inflate(radius, 2.5, radius);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, area)) {
            if (!(victim instanceof Player || victim == getTarget()) || isAlliedTo(victim) || !canAttack(victim)) continue;
            Vec3 offset = victim.position().subtract(center);
            if (offset.horizontalDistance() > radius || Math.abs(offset.y) > 2.5 || !hasLineOfSight(victim)) continue;
            if (rushing && !rammed.add(victim.getId())) continue;
            if (victim.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * power)) {
                victim.knockback(push, getX() - victim.getX(), getZ() - victim.getZ());
                if (venom) victim.addEffect(new MobEffectInstance(MobEffects.POISON, 80), this);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, this::animate));
    }

    private PlayState animate(AnimationState<Cinderspine> state) {
        if (isDeadOrDying()) return state.setAndContinue(DEATH);
        if (action() != Action.NONE) return state.setAndContinue(action().animation);
        return state.setAndContinue(state.isMoving() ? WALK : IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
