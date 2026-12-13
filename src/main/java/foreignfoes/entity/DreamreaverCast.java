package foreignfoes.entity;

import foreignfoes.entity.Dreamreaver.Action;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

// Only the cast and subsequent retargets travel over the network. Both sides derive the same shapes.
public record DreamreaverCast(Vec3 origin, Vec3 mark, float yaw, long start, Vec3 previousMark) {
    public static final double BEAM_LENGTH = 25;
    public static final double BEAM_RADIUS = 0.48;
    public static final double SEED_RADIUS = 2;
    public static final double POLLEN_RADIUS = 2.2;
    public static final double FEAST_RADIUS = 5;
    public static final double CROSS_LENGTH = 8;
    public static final double CROSS_RADIUS = 0.95;
    public static final double BAND_WIDTH = 4;

    DreamreaverCast(Vec3 origin, Vec3 mark, float yaw, long start) {
        this(origin, mark, yaw, start, null);
    }

    DreamreaverCast retarget(Vec3 target) {
        return new DreamreaverCast(origin, target, yaw, start, mark);
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0, yaw);
    }

    public static double halfAngle(Action action) {
        return Math.toRadians(action == Action.SQUALL ? 55 : 65);
    }

    public Vec3 eye(Action action) {
        return origin.add(0, action == Action.PRISM ? 2.9 : 2.1, 0);
    }

    public Vec3[] rays(Action action) {
        Vec3 aim = mark.add(0, 0.9, 0).subtract(eye(action)).normalize();
        return action == Action.PRISM ? new Vec3[]{aim.yRot(-0.42F), aim, aim.yRot(0.42F)} : new Vec3[]{aim};
    }

    public Vec3 pollen(int index) {
        return mark.add(forward().yRot((float) Math.PI / 2).scale(index * 4.5));
    }

    public Vec3 crossAxis(int wave) {
        return forward().yRot(wave * (float) Math.PI / 4);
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

    static DreamreaverCast decode(CompoundTag data) {
        Vec3 origin = new Vec3(data.getDouble("x"), data.getDouble("y"), data.getDouble("z"));
        Vec3 mark = new Vec3(data.getDouble("tx"), data.getDouble("ty"), data.getDouble("tz"));
        Vec3 previous = data.contains("px")
                ? new Vec3(data.getDouble("px"), data.getDouble("py"), data.getDouble("pz")) : null;
        return new DreamreaverCast(origin, mark, data.getFloat("yaw"), data.getLong("start"), previous);
    }
}
