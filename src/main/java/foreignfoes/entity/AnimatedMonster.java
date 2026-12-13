package foreignfoes.entity;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class AnimatedMonster extends Monster implements GeoEntity {
    protected static final String ATTACK_CONTROLLER = "attack";

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final String animationPrefix;
    private final RawAnimation idle;
    private final RawAnimation walk;
    private final RawAnimation run;
    private final List<Attack> attacks;

    public AnimatedMonster(EntityType<? extends AnimatedMonster> type, Level level, String entityId, List<Attack> attacks) {
        super(type, level);
        this.animationPrefix = "animation." + entityId + ".";
        this.idle = RawAnimation.begin().thenLoop(animationPrefix + "idle");
        this.walk = RawAnimation.begin().thenLoop(animationPrefix + "walk");
        this.run = RawAnimation.begin().thenLoop(animationPrefix + "run");
        this.attacks = attacks;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 5.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new AnimatedMeleeGoal());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "locomotion", 4, this::locomotion));

        AnimationController<AnimatedMonster> attackController =
                new AnimationController<>(this, ATTACK_CONTROLLER, 0, state -> PlayState.STOP);
        for (Attack attack : attacks) {
            attackController.triggerableAnim(attack.clip, RawAnimation.begin().thenPlay(animationPrefix + attack.clip));
        }
        controllers.add(attackController);
    }

    private PlayState locomotion(AnimationState<AnimatedMonster> state) {
        if (!state.isMoving()) {
            return state.setAndContinue(idle);
        }

        return state.setAndContinue(isAggressive() ? run : walk);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    // Hit ticks follow the impact poses. Duration is the exported clip length rounded up to ticks.
    public record Attack(String clip, int hitTick, int duration) {
    }

    private final class AnimatedMeleeGoal extends MeleeAttackGoal {
        private int nextAttack;
        private Attack activeAttack;
        private LivingEntity victim;
        private int attackTick;

        private AnimatedMeleeGoal() {
            super(AnimatedMonster.this, 1.25, true);
        }

        @Override
        public boolean canContinueToUse() {
            return activeAttack != null || super.canContinueToUse();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
            if (isTimeToAttack() && distanceSquared <= getAttackReachSqr(target)
                    && getSensing().hasLineOfSight(target)) {
                activeAttack = attacks.get(nextAttack);
                nextAttack = (nextAttack + 1) % attacks.size();
                victim = target;
                attackTick = 0;
                getNavigation().stop();
                triggerAnim(ATTACK_CONTROLLER, activeAttack.clip);
            }
        }

        @Override
        public void tick() {
            if (activeAttack == null) {
                super.tick();
                return;
            }

            if (++attackTick == activeAttack.hitTick && victim.isAlive() && canAttack(victim)
                    && distanceToSqr(victim) <= getAttackReachSqr(victim) && getSensing().hasLineOfSight(victim)) {
                doHurtTarget(victim);
            }

            if (attackTick >= activeAttack.duration) {
                activeAttack = null;
                victim = null;
                resetAttackCooldown();
            }
        }

        @Override
        public void stop() {
            if (activeAttack != null) {
                stopTriggeredAnimation(ATTACK_CONTROLLER, activeAttack.clip);
                activeAttack = null;
                victim = null;
            }

            super.stop();
        }
    }
}
