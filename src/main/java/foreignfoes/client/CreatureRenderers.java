package foreignfoes.client;

import foreignfoes.ForeignFoes;
import foreignfoes.entity.ShoulderReaper;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mod.EventBusSubscriber(modid = ForeignFoes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CreatureRenderers {
    private CreatureRenderers() {
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        register(event, ForeignFoes.THORNBACK_SERPENT, 0.65F);
        register(event, ForeignFoes.MOSSBACK_LIZARD, 0.5F);
        register(event, ForeignFoes.HITOTSUME_KASA, 0.45F);
        register(event, ForeignFoes.OBOROGARASU, 0.45F);
        event.registerEntityRenderer(ForeignFoes.SHOULDER_REAPER.get(),
                context -> new CreatureRenderer<>(context, new ShoulderReaperModel(), 0.5F));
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
