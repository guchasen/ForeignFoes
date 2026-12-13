package foreignfoes.client.effect;

import com.mojang.blaze3d.vertex.BufferBuilder;
import foreignfoes.EffectConfig;
import foreignfoes.ForeignFoes;
import foreignfoes.entity.BossCast;
import foreignfoes.entity.CastingBoss;
import foreignfoes.entity.Cinderspine;
import foreignfoes.entity.Dreamreaver;
import foreignfoes.entity.Dreamreaver.Action;
import foreignfoes.entity.Duskbell;
import foreignfoes.entity.Soul;
import foreignfoes.entity.SoulMove;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;

@Mod.EventBusSubscriber(modid = ForeignFoes.MOD_ID, value = Dist.CLIENT)
public final class BossEffects {
    private static final Map<CastingBoss, History> TRACKED = new WeakHashMap<>();
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new BufferBuilder(65536));

    // Keep only transient visual history. Essential warnings can be reconstructed on late tracking.
    private static final class History {
        BossCast cast;
        EffectTrail left;
        EffectTrail right;

        void update(BossCast next) {
            if (cast == next) return;
            if (cast == null || next.start() != cast.start()) {
                left = new EffectTrail();
                right = new EffectTrail();
            }
            cast = next;
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof CastingBoss boss)
            TRACKED.put(boss, new History());
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof CastingBoss boss) TRACKED.remove(boss);
    }

    private static boolean visible(CastingBoss boss, Vec3 camera) {
        return boss.level() == Minecraft.getInstance().level && boss.isAlive() && !boss.isRemoved()
                && boss.action().duration() > 0 && boss.cast() != null
                && camera.distanceToSqr(boss.position()) <= Mth.square(EffectConfig.DISTANCE.get());
    }

    private static double age(CastingBoss boss, double partial) {
        return (boss.level().getGameTime() - boss.cast().start()) + partial;
    }

    public static Vec3 tipOffset(CastingBoss.TimedAction action, String bone) {
        if (action instanceof Duskbell.Action bell && bell != Duskbell.Action.NONE)
            return tip(bone, "left_bell", "right_bell", 1, -20, -1);
        if (action instanceof SoulMove move) return SoulEffects.tip(move, bone);
        if (!(action instanceof Action moth)) return null;
        return switch (moth) {
            case LASH -> tip(bone, "thread_l", "thread_r", 6, -30, -12);
            case SQUALL, PRISM -> tip(bone, "sail_l", "sail_r", 73, 46, 2);
            case FEAST -> tip(bone, "hook_l", "hook_r", 38, -37, -35);
            default -> null;
        };
    }

    private static Vec3 tip(String name, String left, String right, int x, int y, int z) {
        if (!name.equals(left) && !name.equals(right)) return null;
        return new Vec3(name.equals(left) ? -x : x, y, z).scale(1.0 / 16);
    }

    public static void sample(CastingBoss boss, GeoBone bone, Vec3 offset, float partial) {
        History history = TRACKED.get(boss);
        if (history == null || boss.cast() == null) return;
        history.update(boss.cast());
        Vector3f point = bone.getLocalSpaceMatrix().transformPosition(offset.toVector3f());
        Vec3 pos = boss.getPosition(partial).add(new Vec3(point));
        boolean left = boss instanceof Soul ? bone.getName().endsWith("_l") : offset.x < 0;
        (left ? history.left : history.right).sample(pos, age(boss, partial));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || TRACKED.isEmpty()) return;
        EffectMesh mesh = null;
        try {
            for (var entry : TRACKED.entrySet()) {
                CastingBoss boss = entry.getKey();
                if (!visible(boss, event.getCamera().getPosition())) continue;
                double time = age(boss, event.getPartialTick());
                if (time < 0 || time >= boss.action().duration()) continue;
                if (mesh == null) mesh = new EffectMesh(Minecraft.getInstance().level, event.getCamera(),
                        event.getPoseStack().last().pose(), BUFFERS);
                History history = entry.getValue();
                history.update(boss.cast());
                int accent;
                if (boss instanceof Dreamreaver moth) {
                    var effects = new DreamreaverEffects(mesh, moth, time);
                    effects.draw();
                    accent = effects.accent;
                } else if (boss instanceof Duskbell bell) {
                    var effects = new DuskbellEffects(mesh, bell, time, event.getPartialTick());
                    effects.draw();
                    accent = effects.accent;
                } else if (boss instanceof Cinderspine scorpion) {
                    new CinderspineEffects(mesh, scorpion, time, event.getPartialTick()).draw(history.left, history.right);
                    continue;
                } else if (boss instanceof Soul soul) {
                    var effects = new SoulEffects(mesh, soul, time, event.getPartialTick());
                    effects.draw();
                    accent = effects.accent;
                } else continue;
                history.left.draw(mesh, time, accent);
                history.right.draw(mesh, time, accent);
            }
        } finally {
            if (mesh != null) BUFFERS.endBatch();
        }
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        if (TRACKED.isEmpty() || EffectConfig.SHAKE.get() == 0) return;
        Vec3 camera = event.getCamera().getPosition();
        double pitch = 0, roll = 0;
        for (CastingBoss boss : TRACKED.keySet()) {
            if (!visible(boss, camera)) continue;
            var action = boss.action();
            Vec3 center = boss.position();
            double power = 1;
            if (boss instanceof Dreamreaver moth) {
                center = switch (moth.action()) {
                    case SEEDS, POLLEN, CROSS -> boss.cast().mark();
                    default -> boss.cast().origin();
                };
                if (moth.action().transforming()) power = 1.7;
            } else if (boss instanceof Duskbell bell) {
                if (bell.action().toll()) center = boss.cast().mark();
                if (action == Duskbell.Action.AWAKEN) power = 1.5;
            } else if (boss instanceof Cinderspine scorpion) {
                center = scorpion.attackCenter(scorpion.position());
                power = switch (scorpion.action()) {
                    case LEFT_CRUSH, RIGHT_CRUSH, STAGGER -> 1.6;
                    case VENOM, BITE -> 0.62;
                    default -> 1;
                };
            }
            if (boss instanceof Soul soul) {
                center = soul.action().center(center, soul.cast().forward());
                power = switch (soul.action()) {
                    case SUNDERING, FALLING_STAR, PALM -> 1.2;
                    case CHAIN, RAIN -> 0.32;
                    default -> 0.65;
                };
            }
            double time = age(boss, event.getPartialTick());
            for (int i = 0; i < action.waves(); i++) {
                double dt = time - action.impact(i);
                if (dt < 0 || dt >= 6) continue;
                Vec3 point = i == 0 && boss.cast().previousMark() != null ? boss.cast().previousMark() : center;
                double strength = power * Math.max(0, 1 - point.distanceTo(camera) / 23) * Mth.square(1 - dt / 6);
                pitch += Math.sin(dt * 3) * strength;
                roll += Math.sin(dt * 4.3) * strength;
            }
        }
        float scale = EffectConfig.SHAKE.get().floatValue();
        event.setPitch(event.getPitch() + scale * (float) Mth.clamp(pitch, -1, 1));
        event.setRoll(event.getRoll() + scale * (float) Mth.clamp(roll, -1, 1));
    }
}
