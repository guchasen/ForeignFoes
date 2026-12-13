package foreignfoes.entity;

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
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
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

public final class Dreamreaver extends Monster implements GeoEntity {
    public static final String ID = "dreamreaver";
    private static final String PREFIX = "animation." + ID + ".";
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(Dreamreaver.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION =
            SynchedEntityData.defineId(Dreamreaver.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> CAST =
            SynchedEntityData.defineId(Dreamreaver.class, EntityDataSerializers.COMPOUND_TAG);

    public enum Action {
        NONE("idle_0", 0, 0),
        EMERGE("emerge", 44, 0, 18), INVERT("invert", 48, 0, 18),
        LASH("lash", 28, 5, 15), GAZE("gaze", 34, 24, 19), SEEDS("seeds", 54, 24, 18, 30, 42),
        SQUALL("squall", 34, 9, 18), PRISM("prism", 38, 24, 21), POLLEN("pollen", 54, 24, 18, 33, 48),
        FEAST("feast", 46, 10, 30), CROSS("cross", 50, 24, 22, 38), RIPPLES("ripples", 54, 12, 18, 30, 42);

        final RawAnimation clip;
        public final int duration;
        public final int reach;
        private final int[] impacts;

        Action(String name, int duration, int reach, int... impacts) {
            this.clip = RawAnimation.begin().thenPlayAndHold(PREFIX + name);
            this.duration = duration;
            this.reach = reach;
            this.impacts = impacts;
        }

        public int impact(int wave) {
            return impacts[wave];
        }

        public int waves() {
            return impacts.length;
        }

        public boolean transforming() {
            return this == EMERGE || this == INVERT;
        }
    }

    public enum Form {
        CHRYSALIS("chrysalis", BossEvent.BossBarColor.YELLOW, Action.LASH, Action.GAZE, Action.SEEDS),
        IMAGO("imago", BossEvent.BossBarColor.PINK, Action.SQUALL, Action.PRISM, Action.POLLEN),
        ABYSS("abyss", BossEvent.BossBarColor.PURPLE, Action.FEAST, Action.CROSS, Action.RIPPLES);

        private final String bone;
        private final BossEvent.BossBarColor color;
        private final Action[] attacks;
        private final RawAnimation idle;
        private final RawAnimation move;
        private final RawAnimation death;

        Form(String bone, BossEvent.BossBarColor color, Action... attacks) {
            this.bone = bone;
            this.color = color;
            this.attacks = attacks;
            this.idle = RawAnimation.begin().thenLoop(PREFIX + "idle_" + ordinal());
            this.move = RawAnimation.begin().thenLoop(PREFIX + "phase_" + ordinal() + "_move");
            this.death = RawAnimation.begin().thenPlayAndHold(PREFIX + "death_" + ordinal());
        }

        public String bone() {
            return bone;
        }
    }

    private static final Form[] FORMS = Form.values();
    private static final Action[] ACTIONS = Action.values();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            Form.CHRYSALIS.color, BossEvent.BossBarOverlay.PROGRESS);
    private final DreamreaverCombat combat = new DreamreaverCombat(this);
    private DreamreaverCast cast;
    private int actionTick;
    private int nextAttack;
    private int cooldown;
    private float damageFloor;

    public Dreamreaver(EntityType<? extends Dreamreaver> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setMaxUpStep(1.25F);
        updateBar();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 720)
                .add(Attributes.ARMOR, 9)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 36)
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
        entityData.define(FORM, 0);
        entityData.define(ACTION, 0);
        entityData.define(CAST, new CompoundTag());
    }

    public Form form() {
        return FORMS[entityData.get(FORM)];
    }

    public Action action() {
        return ACTIONS[entityData.get(ACTION)];
    }

    public DreamreaverCast cast() {
        return cast;
    }

    void syncCast(DreamreaverCast next) {
        cast = next;
        entityData.set(CAST, next.encode());
    }

    public boolean shows(Form form) {
        return form == form() || (action().transforming() && form.ordinal() == form().ordinal() + 1);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return switch (form()) {
            case CHRYSALIS -> super.getDimensions(pose);
            case IMAGO -> EntityDimensions.scalable(2.5F, 4.0F);
            case ABYSS -> EntityDimensions.scalable(4.2F, 5.5F);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (FORM.equals(key)) refreshDimensions();
        if (CAST.equals(key) && level().isClientSide) cast = DreamreaverCast.decode(entityData.get(CAST));
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(5, 3, 5);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DreamForm", form().ordinal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(FORM, Mth.clamp(tag.getInt("DreamForm"), 0, FORMS.length - 1));
        updateBar();
    }

    private void updateBar() {
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(form().color);
        bar.setName(Component.translatable("boss.foreignfoes.dreamreaver." + form().bone, getDisplayName()));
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

    private float threshold() {
        return getMaxHealth() * (2 - form().ordinal()) / 3;
    }

    // Limit only the health write inside normal damage processing, after armor and absorption.
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            damageFloor = Math.min(getHealth(), threshold());
        }
        try {
            super.actuallyHurt(source, amount);
        } finally {
            damageFloor = 0;
        }
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(Math.max(damageFloor, health));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (action().transforming() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive()) checkTransformation();
        return hurt;
    }

    private void checkTransformation() {
        if (form() == Form.ABYSS || action().transforming() || getHealth() > threshold()) return;
        begin(form() == Form.CHRYSALIS ? Action.EMERGE : Action.INVERT);
        playSound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2, form() == Form.CHRYSALIS ? 1.15F : 0.7F);
    }

    private void begin(Action next) {
        getNavigation().stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        actionTick = 0;
        entityData.set(ACTION, next.ordinal());
        if (next.transforming()) {
            syncCast(new DreamreaverCast(position(), position(), getYRot(), level().getGameTime()));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        updateBar();
        // A saved, unfinished molt resumes from its beginning without replaying any attack.
        checkTransformation();
        Action active = action();
        if (active != Action.NONE) {
            actionTick++;
            if (active.transforming()) {
                if (actionTick == active.impact(0)) playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6F);
            } else {
                combat.tick((ServerLevel) level(), active, actionTick);
            }
            if (actionTick >= active.duration) {
                if (active.transforming()) {
                    entityData.set(FORM, form().ordinal() + 1);
                    nextAttack = 0;
                    updateBar();
                }
                entityData.set(ACTION, Action.NONE.ordinal());
                cooldown = active.transforming() ? 6 : 17 - form().ordinal() * 4;
            }
            return;
        }

        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();
        if (target == null || !canAttack(target)) {
            getNavigation().stop();
            return;
        }
        Vec3 delta = target.position().subtract(position());
        boolean visible = getSensing().hasLineOfSight(target);
        if (visible && cooldown == 0 && delta.lengthSqr() <= 24 * 24) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0);
            float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
            setYRot(Mth.approachDegrees(getYRot(), yaw, 10));
            setYHeadRot(getYRot());
            if (Math.abs(Mth.wrapDegrees(yaw - getYRot())) > 1) return;

            Action[] attacks = form().attacks;
            for (int i = 0; i < attacks.length; i++) {
                Action attack = attacks[nextAttack];
                nextAttack = (nextAttack + 1) % attacks.length;
                if (delta.lengthSqr() > attack.reach * attack.reach) continue;
                begin(attack);
                combat.prepare(attack, target);
                return;
            }
        }
        if (visible && delta.horizontalDistance() < 3) {
            getNavigation().stop();
        } else if (tickCount % 10 == 0) {
            getNavigation().moveTo(target, form() == Form.IMAGO ? 1.35 : 1);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "body", 0, this::animate));
    }

    private PlayState animate(AnimationState<Dreamreaver> state) {
        if (isDeadOrDying()) return state.setAndContinue(form().death);
        if (action() != Action.NONE) return state.setAndContinue(action().clip);
        return state.setAndContinue(state.isMoving() ? form().move : form().idle);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
