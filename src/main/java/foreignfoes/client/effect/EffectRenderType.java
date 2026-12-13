package foreignfoes.client.effect;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import foreignfoes.EffectConfig;
import foreignfoes.ForeignFoes;
import java.io.IOException;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ForeignFoes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EffectRenderType extends RenderType {
    private static ShaderInstance energy;
    static final RenderType BASIC = layer("foreignfoes_color", DefaultVertexFormat.POSITION_COLOR, POSITION_COLOR_SHADER);
    static final RenderType ENERGY = layer("foreignfoes_energy", DefaultVertexFormat.POSITION_COLOR_TEX,
            new ShaderStateShard(() -> energy));

    private EffectRenderType() {
        super("foreignfoes", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
                256, false, false, () -> {}, () -> {});
    }

    private static RenderType layer(String name, VertexFormat format, ShaderStateShard shader) {
        return create(name, format, VertexFormat.Mode.QUADS, 65536, false, false,
                CompositeState.builder().setShaderState(shader)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }

    @SubscribeEvent
    public static void registerShaders(RegisterShadersEvent event) {
        energy = null;
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    ResourceLocation.fromNamespaceAndPath(ForeignFoes.MOD_ID, "energy"),
                    DefaultVertexFormat.POSITION_COLOR_TEX), shader -> energy = shader);
        } catch (IOException | RuntimeException ex) {
            LogUtils.getLogger().warn("Could not load the energy shader. Using the basic effect renderer.", ex);
        }
    }

    static RenderType current() {
        return energy != null && EffectConfig.SHADER.get() ? ENERGY : BASIC;
    }
}
