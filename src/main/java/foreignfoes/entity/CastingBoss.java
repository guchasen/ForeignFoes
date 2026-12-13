package foreignfoes.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class CastingBoss extends Monster {
    private static final EntityDataAccessor<CompoundTag> CAST =
            SynchedEntityData.defineId(CastingBoss.class, EntityDataSerializers.COMPOUND_TAG);
    private BossCast cast;

    public interface TimedAction {
        int duration();
        int waves();
        int impact(int wave);
    }

    protected CastingBoss(EntityType<? extends CastingBoss> type, Level level) {
        super(type, level);
    }

    public abstract TimedAction action();

    public final BossCast cast() {
        return cast;
    }

    protected final void startCast(Vec3 mark) {
        syncCast(new BossCast(position(), mark, getYRot(), level().getGameTime()));
    }

    final void syncCast(BossCast next) {
        cast = next;
        entityData.set(CAST, next.encode());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CAST, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CAST.equals(key) && level().isClientSide) cast = BossCast.decode(entityData.get(CAST));
    }
}
