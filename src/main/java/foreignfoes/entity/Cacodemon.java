package foreignfoes.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Cacodemon extends AnimatedMonster {
    public static final String ID = "cacodemon";
    private static final Attack BITE = new Attack("attack_bite", 10, 25);
    private static final Attack SPIT = new Attack("attack_spit", 14, 32);
    private static final Attack DIVE = new Attack("attack_dive", 17, 32);
    private static final double MELEE_REACH = 2.5;

    public Cacodemon(EntityType<? extends Cacodemon> type, Level level) {
        super(type, level, ID, List.of(BITE, SPIT, DIVE));
        moveControl = new FlyingMoveControl(this, 20, true);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AnimatedMonster.createAttributes().add(Attributes.FLYING_SPEED, 0.32);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new FlyingPathNavigation(this, level);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FlyingAttackGoal());
        goalSelector.addGoal(2, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private void spitAt(LivingEntity target) {
        LlamaSpit spit = new LlamaSpit(EntityType.LLAMA_SPIT, level());
        spit.setOwner(this);
        spit.setPos(getX(), getY(0.55), getZ());
        Vec3 aim = target.getBoundingBox().getCenter().subtract(spit.position());
        spit.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.1, aim.z, 1.5F, 1.0F);
        level().addFreshEntity(spit);
        playSound(SoundEvents.LLAMA_SPIT, 1.0F, 0.7F);
    }

    private final class FlyingAttackGoal extends Goal {
        private LivingEntity victim;
        private Attack attack;
        private int attackTick;
        private int cooldown;
        private int nextSpit;

        private FlyingAttackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && canAttack(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == victim && canAttack(victim);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            victim = getTarget();
            setAggressive(true);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(victim, 30, 30);
            double distance = distanceTo(victim);
            boolean visible = getSensing().hasLineOfSight(victim);
            if (attack != null) {
                tickAttack(distance, visible);
                return;
            }

            if (cooldown > 0) {
                cooldown--;
            } else if (visible) {
                if (distance <= MELEE_REACH) {
                    attack = BITE;
                } else if (distance <= 5) {
                    attack = DIVE;
                } else if (distance <= 14 && tickCount >= nextSpit) {
                    attack = SPIT;
                }
            }

            if (attack != null) {
                getNavigation().stop();
                setDeltaMovement(Vec3.ZERO);
                attackTick = 0;
                triggerAnim(ATTACK_CONTROLLER, attack.clip());
            } else if (visible) {
                getNavigation().stop();
                if (distance > MELEE_REACH) {
                    moveControl.setWantedPosition(victim.getX(), victim.getY() + 0.5, victim.getZ(), 1.0);
                }
            } else if (tickCount % 10 == 0) {
                getNavigation().moveTo(victim, 1.0);
            }
        }

        private void tickAttack(double distance, boolean visible) {
            attackTick++;
            // Launch at the top of the wind-up, then coast toward the locked position.
            if (attack == DIVE && attackTick == 10 && visible) {
                Vec3 offset = victim.position().subtract(position());
                setDeltaMovement(offset.normalize().scale(Mth.clamp((distance - 1.5) / 5.0, 0, 0.65)));
            }
            if (attackTick == attack.hitTick()) {
                if (attack == DIVE) {
                    setDeltaMovement(Vec3.ZERO);
                }
                if (visible && attack == SPIT) {
                    spitAt(victim);
                    nextSpit = tickCount + 80;
                } else if (visible && distance <= MELEE_REACH) {
                    doHurtTarget(victim);
                }
            }
            if (attackTick >= attack.duration()) {
                attack = null;
                cooldown = 15;
            }
        }

        @Override
        public void stop() {
            if (attack == DIVE) {
                setDeltaMovement(Vec3.ZERO);
            }
            if (attack != null) {
                stopTriggeredAnimation(ATTACK_CONTROLLER, attack.clip());
                attack = null;
            }
            victim = null;
            getNavigation().stop();
            setAggressive(false);
        }
    }
}
