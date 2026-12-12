package foreignfoes.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class ShoulderReaper extends AnimatedMonster {
    public static final String ID = "shoulder_reaper";
    private static final List<Attack> ATTACKS = List.of(
            new Attack("attack_cross_sweep", 10, 27),
            new Attack("attack_double_slam", 13, 27),
            new Attack("attack_rush_cut", 10, 26));

    private static final String SEVER_CONTROLLER = "sever_blade";
    private static final String LEFT_CLIP = "sever_left_blade";
    private static final String RIGHT_CLIP = "sever_right_blade";
    private static final int SEVER_TICKS = 23;
    private static final EntityDataAccessor<Integer> SEVERED_BLADES =
            SynchedEntityData.defineId(ShoulderReaper.class, EntityDataSerializers.INT);

    public ShoulderReaper(EntityType<? extends ShoulderReaper> type, Level level) {
        super(type, level, ID, ATTACKS);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SeverBladeGoal());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SEVERED_BLADES, 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SeveredBlades", entityData.get(SEVERED_BLADES));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(SEVERED_BLADES, Mth.clamp(tag.getInt("SeveredBlades"), 0, 2));
    }

    public boolean isLeftBladeSevered() {
        return entityData.get(SEVERED_BLADES) >= 1;
    }

    public boolean isRightBladeSevered() {
        return entityData.get(SEVERED_BLADES) >= 2;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, SEVER_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim(LEFT_CLIP, severAnimation(LEFT_CLIP))
                .triggerableAnim(RIGHT_CLIP, severAnimation(RIGHT_CLIP)));
    }

    private static RawAnimation severAnimation(String clip) {
        // The saved blade state keeps the mesh hidden after the one-shot reaction finishes.
        return RawAnimation.begin().then("animation." + ID + "." + clip, Animation.LoopType.PLAY_ONCE);
    }

    private final class SeverBladeGoal extends Goal {
        private int ticksRemaining;

        private SeverBladeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            int severed = entityData.get(SEVERED_BLADES);
            return severed < 2 && getHealth() <= getMaxHealth() * (2 - severed) / 3.0F;
        }

        @Override
        public boolean canContinueToUse() {
            return ticksRemaining > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticksRemaining = SEVER_TICKS;
            getNavigation().stop();
            triggerAnim(SEVER_CONTROLLER, isLeftBladeSevered() ? RIGHT_CLIP : LEFT_CLIP);
        }

        @Override
        public void tick() {
            if (--ticksRemaining == 0) {
                entityData.set(SEVERED_BLADES, entityData.get(SEVERED_BLADES) + 1);
            }
        }
    }
}
