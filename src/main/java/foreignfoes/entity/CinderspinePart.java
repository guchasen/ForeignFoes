package foreignfoes.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.entity.PartEntity;

public final class CinderspinePart extends PartEntity<Cinderspine> {
    private final String bone;
    private final EntityDimensions size;
    private final EntityDataAccessor<Float> durability;
    private final int maximum;

    CinderspinePart(Cinderspine parent, String bone, float width, float height,
                    EntityDataAccessor<Float> durability, int maximum) {
        super(parent);
        this.bone = bone;
        this.size = EntityDimensions.fixed(width, height);
        this.durability = durability;
        this.maximum = maximum;
        refreshDimensions();
    }

    public String bone() {
        return bone;
    }

    // The head extends beyond the main collision box but cannot be severed.
    public boolean isBroken() {
        return durability != null && getParent().getEntityData().get(durability) <= 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Cinderspine boss = getParent();
        if (!isPickable() || isInvulnerableTo(source)) return false;

        float before = boss.getHealth();
        if (!boss.hurt(source, amount)) return false;

        // Only count damage that actually penetrated armor and vanilla damage immunity.
        float damage = before - boss.getHealth();
        if (durability != null && damage > 0 && boss.isAlive()) {
            float remaining = Math.max(0, boss.getEntityData().get(durability) - damage);
            boss.getEntityData().set(durability, remaining);
            Component name = Component.translatable("part.foreignfoes." + bone);
            if (remaining == 0) {
                boss.breakPart(this, name);
            } else if (source.getEntity() instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.foreignfoes.part_health",
                        name, Mth.ceil(remaining), maximum), true);
            }
        }
        return true;
    }

    void saveDurability(CompoundTag tag) {
        if (durability != null) tag.putFloat(bone, getParent().getEntityData().get(durability));
    }

    void loadDurability(CompoundTag tag) {
        if (durability != null && tag.contains(bone)) {
            getParent().getEntityData().set(durability, Mth.clamp(tag.getFloat(bone), 0, maximum));
        }
    }

    @Override
    public boolean isPickable() {
        return getParent().isAlive() && !isBroken();
    }

    @Override
    public boolean is(Entity other) {
        return this == other || getParent() == other;
    }

    @Override
    public ItemStack getPickResult() {
        return getParent().getPickResult();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
