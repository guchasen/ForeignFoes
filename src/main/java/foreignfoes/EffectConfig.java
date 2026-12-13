package foreignfoes;

import net.minecraftforge.common.ForgeConfigSpec;

public final class EffectConfig {
    public enum Quality { LOW, MEDIUM, HIGH }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<Quality> QUALITY;
    public static final ForgeConfigSpec.IntValue DISTANCE;
    public static final ForgeConfigSpec.DoubleValue SHAKE;
    public static final ForgeConfigSpec.BooleanValue SHADER;

    static {
        var builder = new ForgeConfigSpec.Builder();
        builder.push("effects");
        QUALITY = builder.comment("Mesh detail, trail length and decorative particle density. Warnings remain visible.")
                .defineEnum("quality", Quality.HIGH);
        DISTANCE = builder.comment("Maximum distance to the caster in blocks.")
                .defineInRange("distance", 64, 32, 128);
        SHAKE = builder.comment("Camera shake strength. Set to zero to disable.")
                .defineInRange("shake", 0.45, 0.0, 1.0);
        SHADER = builder.comment("Use the animated energy shader. Disable for the vanilla color shader.")
                .define("shader", true);
        builder.pop();
        SPEC = builder.build();
    }

    private EffectConfig() {}
}
