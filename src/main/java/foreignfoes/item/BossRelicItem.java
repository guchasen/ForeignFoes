package foreignfoes.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BossRelicItem extends Item {
    public enum Power {
        RESONANCE(8, 35, SoundEvents.BELL_RESONATE),
        CARAPACE(25, 45, SoundEvents.FIRE_EXTINGUISH),
        ASCENT(7, 24, SoundEvents.PHANTOM_FLAP),
        WINDSTEP(6, 20, SoundEvents.PLAYER_ATTACK_SWEEP);

        final int seconds;
        final int cooldown;
        final SoundEvent sound;

        Power(int seconds, int cooldown, SoundEvent sound) {
            this.seconds = seconds;
            this.cooldown = cooldown;
            this.sound = sound;
        }
    }

    private final Power power;

    public BossRelicItem(Power power) {
        super(new Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
        this.power = power;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".use", power.seconds).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.foreignfoes.relic.cooldown", power.cooldown).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (!level.isClientSide) {
            int duration = power.seconds * 20;
            switch (power) {
                case RESONANCE -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, duration, 1));
                case CARAPACE -> {
                    player.removeEffect(MobEffects.POISON);
                    player.clearFire();
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, duration));
                }
                case WINDSTEP -> {
                    Vec3 step = Vec3.directionFromRotation(0, player.getYRot()).scale(1.55);
                    player.setDeltaMovement(step.x, player.onGround() ? 0.14 : player.getDeltaMovement().y, step.z);
                    player.hurtMarked = true;
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, duration, 1));
                }
                case ASCENT -> {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration));
                    player.fallDistance = 0;
                    Vec3 direction = Vec3.directionFromRotation(0, player.getYRot());
                    player.setDeltaMovement(direction.scale(0.55).add(0, 0.95, 0));
                    player.hurtMarked = true;
                }
            }
            player.getCooldowns().addCooldown(this, power.cooldown * 20);
            level.playSound(null, player.blockPosition(), power.sound, SoundSource.PLAYERS, 1.1F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
