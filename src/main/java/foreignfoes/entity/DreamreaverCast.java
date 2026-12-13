package foreignfoes.entity;

import foreignfoes.entity.Dreamreaver.Action;
import net.minecraft.world.phys.Vec3;

public final class DreamreaverCast {
    private DreamreaverCast() {}

    public static final double BEAM_LENGTH = 25;
    public static final double BEAM_RADIUS = 0.48;
    public static final double SEED_RADIUS = 2;
    public static final double POLLEN_RADIUS = 2.2;
    public static final double FEAST_RADIUS = 5;
    public static final double CROSS_LENGTH = 8;
    public static final double CROSS_RADIUS = 0.95;
    public static final double BAND_WIDTH = 4;

    public static double halfAngle(Action action) {
        return Math.toRadians(action == Action.SQUALL ? 55 : 65);
    }

    public static Vec3 eye(BossCast cast, Action action) {
        return cast.origin().add(0, action == Action.PRISM ? 2.9 : 2.1, 0);
    }

    public static Vec3[] rays(BossCast cast, Action action) {
        Vec3 aim = cast.mark().add(0, 0.9, 0).subtract(eye(cast, action)).normalize();
        return action == Action.PRISM ? new Vec3[]{aim.yRot(-0.42F), aim, aim.yRot(0.42F)} : new Vec3[]{aim};
    }

    public static Vec3 pollen(BossCast cast, int index) {
        return cast.mark().add(cast.forward().yRot((float) Math.PI / 2).scale(index * 4.5));
    }

    public static Vec3 crossAxis(BossCast cast, int wave) {
        return cast.forward().yRot(wave * (float) Math.PI / 4);
    }
}
