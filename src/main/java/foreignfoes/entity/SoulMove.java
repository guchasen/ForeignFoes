package foreignfoes.entity;

import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.core.animation.RawAnimation;

import static foreignfoes.entity.SoulMove.Shape.*;

// One clock for the exported clips, server movement, hit tests and client warnings (20 ticks/s).
public enum SoulMove implements CastingBoss.TimedAction {
    NONE("dao_idle", 0),
    ARRIVAL("arrival", 47, 8),
    DRAW("draw_jian", 62, 12, 35, 46),
    RELEASE("release_jian", 56, 17, 46),

    CRESCENT("dao_crescent", 44, ARC, 4.3, 76, 6, 15, 7, 20),
    SUNDERING("dao_sundering", 52, SLAM, 2.9, 0, 7, 20, 9, 28),
    WHEEL("dao_wheel", 50, CIRCLE, 4.1, 0, 5, 16, 7, 23),
    REVERSE("dao_reverse", 51, ARC, 4, 62, 5, 15, 5, 20, 33),

    PIERCE("jian_pierce", 40, LINE, 5.5, 0.92, 9, 15, 7, 20),
    RAIN("jian_rain", 52, LINE, 4.8, 1.15, 6, 12, 4, 17, 24, 33),
    FALLING_STAR("jian_falling_star", 59, SLAM, 3.3, 0, 10, 22, 9, 35),
    CROSS("jian_cross", 51, ARC, 4.4, 68, 5, 15, 5, 19, 31),

    CHAIN("fist_chain", 54, ARC, 2.9, 54, 4, 11, 3, 15, 21, 28, 36),
    BAJI("fist_baji", 48, ARC, 3.1, 48, 7, 15, 6, 20, 34),
    WHIRLWIND("fist_whirlwind", 53, CIRCLE, 3.5, 0, 6, 14, 5, 21, 32),
    PALM("fist_palm", 50, ARC, 6, 38, 4, 22, 8, 26);

    public enum Shape { PASSIVE, ARC, LINE, CIRCLE, SLAM }

    final RawAnimation clip;
    private final int duration;
    public final Shape shape;
    public final double reach;
    public final double halfAngle;
    public final double halfWidth;
    public final double travel;
    public final int dashStart;
    final float damage;
    private final int[] hits;

    SoulMove(String name, int duration, int... cues) {
        this(name, duration, PASSIVE, 0, 0, 0, 0, 0, cues);
    }

    SoulMove(String name, int duration, Shape shape, double reach, double spread, double travel,
             int dashStart, float damage, int... hits) {
        this.clip = RawAnimation.begin().thenPlayAndHold("animation.soul." + name);
        this.duration = duration;
        this.shape = shape;
        this.reach = reach;
        this.halfAngle = shape == ARC ? Math.toRadians(spread) : Math.PI;
        this.halfWidth = shape == LINE ? spread : 0;
        this.travel = travel;
        this.dashStart = dashStart;
        this.damage = damage;
        this.hits = hits;
    }

    @Override public int duration() { return duration; }
    @Override public int waves() { return hits.length; }
    @Override public int impact(int wave) { return hits[wave]; }

    public boolean attacking() {
        return shape != PASSIVE;
    }

    public Vec3 center(Vec3 feet, Vec3 forward) {
        return shape == SLAM ? feet.add(forward.scale(1.7)) : feet;
    }

    boolean contains(Vec3 offset, Vec3 forward) {
        double along = offset.dot(forward);
        if (shape == LINE) {
            return along >= 0 && along <= reach && Math.abs(offset.x * forward.z - offset.z * forward.x) <= halfWidth;
        }
        double distance = offset.horizontalDistance();
        return distance <= reach && (shape != ARC || along >= distance * Math.cos(halfAngle));
    }
}
