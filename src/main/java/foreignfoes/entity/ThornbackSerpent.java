package foreignfoes.entity;

import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public final class ThornbackSerpent extends AnimatedMonster {
    public static final String ID = "thornback_serpent";
    private static final List<Attack> ATTACKS = List.of(
            new Attack("attack_bite", 9, 23),
            new Attack("attack_tail_sweep", 11, 28),
            new Attack("attack_pounce", 12, 28));

    public ThornbackSerpent(EntityType<? extends ThornbackSerpent> type, Level level) {
        super(type, level, ID, ATTACKS);
    }
}
