package foreignfoes.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

// Only the cast and subsequent retargets travel over the network. Both sides derive the same shapes.
public record BossCast(Vec3 origin, Vec3 mark, float yaw, long start, Vec3 previousMark) {
    BossCast(Vec3 origin, Vec3 mark, float yaw, long start) {
        this(origin, mark, yaw, start, null);
    }

    BossCast retarget(Vec3 target) {
        return new BossCast(origin, target, yaw, start, mark);
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0, yaw);
    }

    CompoundTag encode() {
        CompoundTag data = new CompoundTag();
        data.putLong("start", start);
        data.putFloat("yaw", yaw);
        data.putDouble("x", origin.x);
        data.putDouble("y", origin.y);
        data.putDouble("z", origin.z);
        data.putDouble("tx", mark.x);
        data.putDouble("ty", mark.y);
        data.putDouble("tz", mark.z);
        if (previousMark != null) {
            data.putDouble("px", previousMark.x);
            data.putDouble("py", previousMark.y);
            data.putDouble("pz", previousMark.z);
        }
        return data;
    }

    static BossCast decode(CompoundTag data) {
        Vec3 origin = new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z"));
        Vec3 mark = new Vec3(data.getDouble("tx"), data.getDouble("ty"), data.getDouble("tz"));
        Vec3 previous = data.contains("px")
                ? new Vec3(data.getDouble("px"), data.getDouble("py"), data.getDouble("pz")) : null;
        return new BossCast(origin, mark, data.getFloat("yaw"), data.getLong("start"), previous);
    }
}
