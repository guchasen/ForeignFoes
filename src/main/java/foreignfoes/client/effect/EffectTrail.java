package foreignfoes.client.effect;

import java.util.ArrayDeque;
import net.minecraft.world.phys.Vec3;

import static foreignfoes.client.effect.EffectMesh.*;

final class EffectTrail {
    private record Sample(Vec3 pos, double time) {}
    private final ArrayDeque<Sample> samples = new ArrayDeque<>();

    void sample(Vec3 pos, double time) {
        Sample last = samples.peekLast();
        if (last != null) {
            if (time < last.time || time - last.time > 2 || last.pos.distanceToSqr(pos) > 36) samples.clear();
            else if (time - last.time < 0.25) return;
        }
        samples.addLast(new Sample(pos, time));
        while (samples.size() > 21) samples.removeFirst();
    }

    void draw(EffectMesh mesh, double time, int rgb) {
        double duration = 2 + mesh.detail;
        while (!samples.isEmpty() && time - samples.getFirst().time > duration) samples.removeFirst();
        Sample prev = null;
        for (Sample s : samples) {
            double fade = 1 - (time - s.time) / duration;
            if (prev != null) {
                mesh.ribbon(prev.pos, s.pos, 0.24 * fade, tint(rgb, fade * 0.45), tint(rgb, fade * 0.8), s.time);
                mesh.ribbon(prev.pos, s.pos, 0.055 * fade, tint(rgb, fade), tint(LIGHT, fade), s.time);
            }
            prev = s;
        }
        if (prev != null) mesh.star(prev.pos, 0.27, rgb, 1 - (time - prev.time) / duration);
    }
}
