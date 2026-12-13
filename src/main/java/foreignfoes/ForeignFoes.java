package foreignfoes;

import foreignfoes.entity.AnimatedMonster;
import foreignfoes.entity.AnimatedMonster.Attack;
import foreignfoes.entity.Cacodemon;
import foreignfoes.entity.Cinderspine;
import foreignfoes.entity.Dreamreaver;
import foreignfoes.entity.Duskbell;
import foreignfoes.entity.MossbackLizard;
import foreignfoes.entity.ShoulderReaper;
import foreignfoes.entity.Soul;
import foreignfoes.entity.ThornbackSerpent;
import foreignfoes.item.BossRelicItem;
import foreignfoes.item.ConvergenceSealItem;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ForeignFoes.MOD_ID)
public final class ForeignFoes {
    public static final String MOD_ID = "foreignfoes";

    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<EntityType<ThornbackSerpent>> THORNBACK_SERPENT =
            registerEntity(ThornbackSerpent.ID, ThornbackSerpent::new, MobCategory.MONSTER, 1.35F, 1.55F);
    public static final RegistryObject<EntityType<MossbackLizard>> MOSSBACK_LIZARD =
            registerEntity("mossback_lizard", MossbackLizard::new, MobCategory.CREATURE, 1.1F, 0.95F);
    public static final RegistryObject<EntityType<AnimatedMonster>> HITOTSUME_KASA =
            registerMonster("hitotsume_kasa", 0.85F, 2.2F,
                    new Attack("attack_slash", 8, 22),
                    new Attack("attack_sweep", 10, 24),
                    new Attack("attack_thrust", 9, 20));
    public static final RegistryObject<EntityType<AnimatedMonster>> OBOROGARASU =
            registerMonster("oborogarasu", 0.9F, 1.95F,
                    new Attack("attack_hook_sweep", 10, 26),
                    new Attack("attack_overhead", 13, 26),
                    new Attack("attack_leap_slash", 12, 25));
    public static final RegistryObject<EntityType<ShoulderReaper>> SHOULDER_REAPER =
            registerEntity(ShoulderReaper.ID, ShoulderReaper::new, MobCategory.MONSTER, 1.0F, 1.95F);
    public static final RegistryObject<EntityType<Duskbell>> DUSKBELL =
            registerEntity(Duskbell.ID, Duskbell::new, MobCategory.MONSTER, 2.5F, 4.25F);
    public static final RegistryObject<EntityType<Cinderspine>> CINDERSPINE =
            registerEntity(Cinderspine.ID, Cinderspine::new, MobCategory.MONSTER, 4.25F, 2.65F);
    public static final RegistryObject<EntityType<AnimatedMonster>> LEAPER =
            registerMonster("leaper", 1.4F, 1.0F,
                    new Attack("attack_pounce", 13, 28),
                    new Attack("attack_claw_rake", 9, 28),
                    new Attack("attack_tail_sweep", 14, 31));
    public static final RegistryObject<EntityType<Cacodemon>> CACODEMON =
            registerEntity(Cacodemon.ID, Cacodemon::new, MobCategory.MONSTER, 1.65F, 2.25F);
    public static final RegistryObject<EntityType<Dreamreaver>> DREAMREAVER =
            registerEntity(Dreamreaver.ID, Dreamreaver::new, MobCategory.MONSTER, 2.25F, 3.85F);
    public static final RegistryObject<EntityType<Soul>> SOUL =
            registerEntity(Soul.ID, Soul::new, MobCategory.MONSTER, 1.12F, 3.12F);

    private static final RegistryObject<Item> THORNBACK_SERPENT_EGG = registerEgg(THORNBACK_SERPENT, 0x48553D, 0xC18144);
    private static final RegistryObject<Item> MOSSBACK_LIZARD_EGG = registerEgg(MOSSBACK_LIZARD, 0x496134, 0xB4C478);
    private static final RegistryObject<Item> HITOTSUME_KASA_EGG = registerEgg(HITOTSUME_KASA, 0xA98750, 0xD2C9A2);
    private static final RegistryObject<Item> OBOROGARASU_EGG = registerEgg(OBOROGARASU, 0x302A49, 0x6B8BBA);
    private static final RegistryObject<Item> SHOULDER_REAPER_EGG = registerEgg(SHOULDER_REAPER, 0x512A2D, 0xCC8B55);
    private static final RegistryObject<Item> DUSKBELL_EGG = registerEgg(DUSKBELL, 0x20435A, 0xECB85E);
    private static final RegistryObject<Item> CINDERSPINE_EGG = registerEgg(CINDERSPINE, 0x342D48, 0xFF6816);
    private static final RegistryObject<Item> LEAPER_EGG = registerEgg(LEAPER, 0x684244, 0x9E7062);
    private static final RegistryObject<Item> CACODEMON_EGG = registerEgg(CACODEMON, 0x801B2B, 0x92DE3A);
    private static final RegistryObject<Item> DREAMREAVER_EGG = registerEgg(DREAMREAVER, 0x66215E, 0xD0FC41);
    private static final RegistryObject<Item> SOUL_EGG = registerEgg(SOUL, 0x1C1D28, 0xCB253B);

    public static final RegistryObject<Item> CONVERGENCE_SEAL =
            ITEMS.register("convergence_seal", ConvergenceSealItem::new);
    private static final RegistryObject<Item> ECHO_BELL =
            ITEMS.register("echo_bell", () -> new BossRelicItem(BossRelicItem.Power.RESONANCE));
    private static final RegistryObject<Item> CINDER_HEART =
            ITEMS.register("cinder_heart", () -> new BossRelicItem(BossRelicItem.Power.CARAPACE));
    private static final RegistryObject<Item> DREAM_BROOCH =
            ITEMS.register("dream_brooch", () -> new BossRelicItem(BossRelicItem.Power.ASCENT));
    private static final RegistryObject<Item> WIND_KNOT =
            ITEMS.register("wind_knot", () -> new BossRelicItem(BossRelicItem.Power.WINDSTEP));

    static {
        CREATIVE_TABS.register("creatures", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.foreignfoes.creatures"))
                .icon(() -> THORNBACK_SERPENT_EGG.get().getDefaultInstance())
                .displayItems((parameters, output) -> {
                    output.accept(THORNBACK_SERPENT_EGG.get());
                    output.accept(MOSSBACK_LIZARD_EGG.get());
                    output.accept(HITOTSUME_KASA_EGG.get());
                    output.accept(OBOROGARASU_EGG.get());
                    output.accept(SHOULDER_REAPER_EGG.get());
                    output.accept(DUSKBELL_EGG.get());
                    output.accept(CINDERSPINE_EGG.get());
                    output.accept(LEAPER_EGG.get());
                    output.accept(CACODEMON_EGG.get());
                    output.accept(DREAMREAVER_EGG.get());
                    output.accept(SOUL_EGG.get());
                    output.accept(CONVERGENCE_SEAL.get());
                    output.accept(ECHO_BELL.get());
                    output.accept(CINDER_HEART.get());
                    output.accept(DREAM_BROOCH.get());
                    output.accept(WIND_KNOT.get());
                })
                .build());
    }

    public ForeignFoes(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, EffectConfig.SPEC);
        var modEventBus = context.getModEventBus();
        ENTITY_TYPES.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(this::registerEntityAttributes);
        modEventBus.addListener(this::registerSpawnPlacements);
    }

    private static <T extends Mob> RegistryObject<EntityType<T>> registerEntity(
            String id, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder.of(factory, category)
                .sized(width, height)
                .build(MOD_ID + ":" + id));
    }

    private static RegistryObject<EntityType<AnimatedMonster>> registerMonster(
            String id, float width, float height, Attack... attacks) {
        List<Attack> attackList = List.of(attacks);
        return registerEntity(id, (type, level) -> new AnimatedMonster(type, level, id, attackList),
                MobCategory.MONSTER, width, height);
    }

    private static RegistryObject<Item> registerEgg(RegistryObject<? extends EntityType<? extends Mob>> entity,
                                                    int baseColor, int spotColor) {
        return ITEMS.register(entity.getId().getPath() + "_spawn_egg",
                () -> new ForgeSpawnEggItem(entity, baseColor, spotColor, new Item.Properties()));
    }

    private void registerSpawnPlacements(SpawnPlacementRegisterEvent event) {
        for (EntityType<? extends Monster> type : List.of(THORNBACK_SERPENT.get(), HITOTSUME_KASA.get(),
                OBOROGARASU.get(), SHOULDER_REAPER.get(), LEAPER.get(), CACODEMON.get())) {
            event.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
        }

        // MossbackLizard is a PathfinderMob, so it cannot use Animal::checkAnimalSpawnRules directly.
        event.register(MOSSBACK_LIZARD.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON)
                        && level.getRawBrightness(pos, 0) > 8,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private void registerEntityAttributes(EntityAttributeCreationEvent event) {
        var monsterAttributes = AnimatedMonster.createAttributes().build();
        event.put(THORNBACK_SERPENT.get(), monsterAttributes);
        event.put(HITOTSUME_KASA.get(), monsterAttributes);
        event.put(OBOROGARASU.get(), monsterAttributes);
        event.put(SHOULDER_REAPER.get(), monsterAttributes);
        event.put(DUSKBELL.get(), Duskbell.createAttributes().build());
        event.put(CINDERSPINE.get(), Cinderspine.createAttributes().build());
        event.put(LEAPER.get(), monsterAttributes);
        event.put(CACODEMON.get(), Cacodemon.createAttributes().build());
        event.put(DREAMREAVER.get(), Dreamreaver.createAttributes().build());
        event.put(SOUL.get(), Soul.createAttributes().build());
        event.put(MOSSBACK_LIZARD.get(), MossbackLizard.createAttributes().build());
    }
}
