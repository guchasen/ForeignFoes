package foreignfoes.item;

import foreignfoes.ForeignFoes;
import foreignfoes.entity.CastingBoss;
import foreignfoes.entity.Dreamreaver;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

public final class ConvergenceSealItem extends Item {
    private static final String TARGET = "SealTarget";
    private static final String PREFIX = "item.foreignfoes.convergence_seal.";

    public enum Target {
        BELL(ForeignFoes.DUSKBELL, ChatFormatting.AQUA),
        SCORPION(ForeignFoes.CINDERSPINE, ChatFormatting.GOLD),
        MOTH(ForeignFoes.DREAMREAVER, ChatFormatting.LIGHT_PURPLE),
        SOUL(ForeignFoes.SOUL, ChatFormatting.RED);

        final Supplier<? extends EntityType<? extends CastingBoss>> type;
        final ChatFormatting color;

        Target(Supplier<? extends EntityType<? extends CastingBoss>> type, ChatFormatting color) {
            this.type = type;
            this.color = color;
        }

        Component label() {
            return Component.translatable(PREFIX + "target", type.get().getDescription()).withStyle(color);
        }
    }

    private static final Target[] TARGETS = Target.values();

    public ConvergenceSealItem() {
        super(new Properties().stacksTo(16).rarity(Rarity.RARE));
    }

    public static Target target(ItemStack stack) {
        int mode = stack.hasTag() ? stack.getTag().getInt(TARGET) : 0;
        return mode >= 0 && mode < TARGETS.length ? TARGETS[mode] : Target.BELL;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(target(stack).label());
        lines.add(Component.translatable(PREFIX + "switch").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(PREFIX + "use").withStyle(ChatFormatting.GRAY));
    }

    private InteractionResult cycle(Player player, ItemStack stack) {
        if (!player.level().isClientSide) {
            int next = (target(stack).ordinal() + 1) % TARGETS.length;
            if (next == 0) stack.removeTagKey(TARGET);
            else stack.getOrCreateTag().putInt(TARGET, next);
            player.displayClientMessage(TARGETS[next].label(), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.85F, 0.8F + next * 0.24F);
            player.getCooldowns().addCooldown(this, 5);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) return new InteractionResultHolder<>(cycle(player, stack), stack);
        if (!level.isClientSide) player.displayClientMessage(Component.translatable(PREFIX + "use"), true);
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        if (context.isSecondaryUseActive()) return cycle(player, stack);
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;

        BlockPos base = context.getClickedPos();
        BlockPos pos = base.above();
        if (level.getDifficulty() == Difficulty.PEACEFUL) return reject(player, "peaceful");
        if (context.getClickedFace() != Direction.UP || !level.getBlockState(base).isFaceSturdy(level, base, Direction.UP))
            return reject(player, "ground");
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, stack))
            return reject(player, "blocked");

        CastingBoss boss = target(stack).type.get().create(level);
        if (boss == null) return reject(player, "blocked");
        Vec3 center = Vec3.atBottomCenterOf(pos);
        Vec3 toPlayer = player.position().subtract(center);
        float yaw = (float) Math.toDegrees(Math.atan2(-toPlayer.x, toPlayer.z));
        boss.moveTo(center.x, center.y, center.z, yaw, 0);
        boss.setYBodyRot(yaw);
        boss.setYHeadRot(yaw);
        // Leave room for the largest form even when the newly summoned chrysalis is small.
        AABB box = boss instanceof Dreamreaver
                ? new AABB(center, center.add(0, 5.5, 0)).inflate(2.1, 0, 2.1)
                : boss.getBoundingBox();
        var border = level.getWorldBorder();
        if (box.minY < level.getMinBuildHeight() || box.maxY > level.getMaxBuildHeight()
                || !border.isWithinBounds(box.minX, box.minZ) || !border.isWithinBounds(box.maxX, box.maxZ)
                || !level.noCollision(boss, box) || level.containsAnyLiquid(box)
                || !level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e.isAlive() && !e.isSpectator()).isEmpty())
            return reject(player, "space");

        ForgeEventFactory.onFinalizeSpawn(boss, level, level.getCurrentDifficultyAt(pos),
                MobSpawnType.MOB_SUMMONED, null, null);
        if (!level.addFreshEntity(boss)) return reject(player, "blocked");
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.getCooldowns().addCooldown(this, 30);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.6F, 0.65F);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult reject(Player player, String reason) {
        player.displayClientMessage(Component.translatable(PREFIX + reason).withStyle(ChatFormatting.RED), true);
        return InteractionResult.FAIL;
    }
}
