package foreignfoes.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import foreignfoes.ForeignFoes;
import foreignfoes.client.effect.BossEffects;
import foreignfoes.entity.Cacodemon;
import foreignfoes.entity.CastingBoss;
import foreignfoes.entity.Cinderspine;
import foreignfoes.entity.Dreamreaver;
import foreignfoes.entity.Duskbell;
import foreignfoes.entity.ShoulderReaper;
import foreignfoes.entity.Soul;
import foreignfoes.item.ConvergenceSealItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

@Mod.EventBusSubscriber(modid = ForeignFoes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreatureRenderers {
    private CreatureRenderers() {
    }

    @SubscribeEvent
    public static void setupItems(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ForeignFoes.CONVERGENCE_SEAL.get(),
                ResourceLocation.fromNamespaceAndPath(ForeignFoes.MOD_ID, "seal_target"),
                (stack, level, owner, seed) -> ConvergenceSealItem.target(stack).ordinal() * 0.25F));
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        register(event, ForeignFoes.THORNBACK_SERPENT, 0.65F);
        register(event, ForeignFoes.MOSSBACK_LIZARD, 0.5F);
        register(event, ForeignFoes.HITOTSUME_KASA, 0.45F);
        register(event, ForeignFoes.OBOROGARASU, 0.45F);
        event.registerEntityRenderer(ForeignFoes.SHOULDER_REAPER.get(),
                context -> new CreatureRenderer<>(context, new ShoulderReaperModel(), 0.5F));
        event.registerEntityRenderer(ForeignFoes.DUSKBELL.get(), DuskbellRenderer::new);
        event.registerEntityRenderer(ForeignFoes.CINDERSPINE.get(), CinderspineRenderer::new);
        register(event, ForeignFoes.LEAPER, 0.7F);
        event.registerEntityRenderer(ForeignFoes.CACODEMON.get(), CacodemonRenderer::new);
        event.registerEntityRenderer(ForeignFoes.DREAMREAVER.get(), DreamreaverRenderer::new);
        event.registerEntityRenderer(ForeignFoes.SOUL.get(), SoulRenderer::new);
    }

    private static <T extends Mob & GeoEntity> void register(EntityRenderersEvent.RegisterRenderers event,
                                                              RegistryObject<EntityType<T>> entity, float shadowRadius) {
        event.registerEntityRenderer(entity.get(),
                context -> new CreatureRenderer<>(context, new DefaultedEntityGeoModel<T>(entity.getId()), shadowRadius));
    }

    private static final class CreatureRenderer<T extends Mob & GeoEntity> extends GeoEntityRenderer<T> {
        private CreatureRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float shadowRadius) {
            super(context, model);
            this.shadowRadius = shadowRadius;
        }
    }

    private abstract static class BossRenderer<T extends CastingBoss & GeoEntity> extends GeoEntityRenderer<T> {
        BossRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float radius) {
            super(context, model);
            shadowRadius = radius;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        public void renderRecursively(PoseStack pose, T boss, GeoBone bone, RenderType type,
                                      MultiBufferSource buffers, VertexConsumer vertices, boolean repeat, float partial,
                                      int light, int overlay, float red, float green, float blue, float alpha) {
            var tip = repeat ? null : BossEffects.tipOffset(boss.action(), bone.getName());
            if (tip != null) bone.setTrackingMatrices(true);
            super.renderRecursively(pose, boss, bone, type, buffers, vertices, repeat, partial,
                    light, overlay, red, green, blue, alpha);
            if (tip != null) BossEffects.sample(boss, bone, tip, partial);
        }

        @Override
        protected float getDeathMaxRotation(T boss) {
            return 0;
        }
    }

    private static final class SoulRenderer extends BossRenderer<Soul> {
        private SoulRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(ForeignFoes.SOUL.getId()), 0.65F);
        }
    }

    private static final class DreamreaverRenderer extends BossRenderer<Dreamreaver> {
        private DreamreaverRenderer(EntityRendererProvider.Context context) {
            super(context, new DreamreaverModel(), 1.2F);
        }
    }

    private static final class DreamreaverModel extends DefaultedEntityGeoModel<Dreamreaver> {
        private DreamreaverModel() {
            super(ForeignFoes.DREAMREAVER.getId());
        }

        @Override
        public void setCustomAnimations(Dreamreaver boss, long instanceId, AnimationState<Dreamreaver> state) {
            super.setCustomAnimations(boss, instanceId, state);
            for (Dreamreaver.Form form : Dreamreaver.Form.values()) {
                getBone(form.bone()).ifPresent(bone -> bone.setHidden(!boss.shows(form)));
            }
        }
    }

    private static final class CacodemonRenderer extends GeoEntityRenderer<Cacodemon> {
        private CacodemonRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(ForeignFoes.CACODEMON.getId()));
            shadowRadius = 0.8F;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }
    }

    private static final class CinderspineRenderer extends GeoEntityRenderer<Cinderspine> {
        private CinderspineRenderer(EntityRendererProvider.Context context) {
            super(context, new CinderspineModel());
            shadowRadius = 2.4F;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        protected float getDeathMaxRotation(Cinderspine boss) {
            return 0;
        }
    }

    private static final class CinderspineModel extends DefaultedEntityGeoModel<Cinderspine> {
        private CinderspineModel() {
            super(ForeignFoes.CINDERSPINE.getId());
        }

        @Override
        public void setCustomAnimations(Cinderspine boss, long instanceId, AnimationState<Cinderspine> state) {
            super.setCustomAnimations(boss, instanceId, state);
            for (var part : boss.getParts()) {
                getBone(part.bone()).ifPresent(bone -> bone.setHidden(part.isBroken()));
            }
        }
    }

    private static final class DuskbellRenderer extends BossRenderer<Duskbell> {
        private DuskbellRenderer(EntityRendererProvider.Context context) {
            super(context, new DuskbellModel(), 1.25F);
        }
    }

    private static final class DuskbellModel extends DefaultedEntityGeoModel<Duskbell> {
        private final ResourceLocation emberTexture = buildFormattedTexturePath(
                ForeignFoes.DUSKBELL.getId().withSuffix("_ember"));

        private DuskbellModel() {
            super(ForeignFoes.DUSKBELL.getId());
        }

        @Override
        public ResourceLocation getTextureResource(Duskbell boss) {
            return boss.isAwakened() ? emberTexture : super.getTextureResource(boss);
        }
    }

    private static final class ShoulderReaperModel extends DefaultedEntityGeoModel<ShoulderReaper> {
        private ShoulderReaperModel() {
            super(ForeignFoes.SHOULDER_REAPER.getId());
        }

        @Override
        public void setCustomAnimations(ShoulderReaper reaper, long instanceId, AnimationState<ShoulderReaper> state) {
            super.setCustomAnimations(reaper, instanceId, state);
            getBone("left_scythe_blade").ifPresent(bone -> bone.setHidden(reaper.isLeftBladeSevered()));
            getBone("right_scythe_blade").ifPresent(bone -> bone.setHidden(reaper.isRightBladeSevered()));
        }
    }
}
