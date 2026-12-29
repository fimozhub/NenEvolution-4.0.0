package dev.nenevolution;

import java.util.HashMap;
import java.util.Map;

/** What the server last told this client. Holds no client-only classes. */
public final class ClientState {
    private ClientState() {}

    /** Entity id to Mode ordinal, for drawing other players' aura. */
    public static final Map<Integer, Integer> MODES = new HashMap<>();
    /** Entity id to the flags of the State packet. */
    public static final Map<Integer, Integer> FLAGS = new HashMap<>();
    /** Caster entity id to the technique it is performing. */
    public static final Map<Integer, Casting> CASTS = new HashMap<>();
    public static int stage, mode, progress, aura = 100, selected, pressure;
    public static boolean lesson, combat, meditating;

    public record Casting(int ability, int targetId, long start) {}

    static void accept(Net.State s, boolean self) {
        MODES.put(s.entityId(), s.mode());
        FLAGS.put(s.entityId(), s.flags());
        if (self) {
            stage = s.stage();
            mode = s.mode();
            progress = s.progress();
            aura = s.aura();
            lesson = (s.flags() & 1) != 0;
            combat = (s.flags() & 2) != 0;
            meditating = (s.flags() & 4) != 0;
            selected = (s.flags() >> 6) & 7;
            pressure = (s.flags() >> 9) & 3;
        }
    }

    static void accept(Net.Cast c, long time) {
        CASTS.put(c.casterId(), new Casting(c.ability(), c.targetId(), time));
    }

    public static int type(int entityId) {
        return ((FLAGS.getOrDefault(entityId, 0) >> 3) & 7) - 1;
    }

    public static boolean combat(int entityId) {
        return (FLAGS.getOrDefault(entityId, 0) & 2) != 0;
    }

    public static boolean meditating(int entityId) {
        return (FLAGS.getOrDefault(entityId, 0) & 4) != 0;
    }

    public static void clear() {
        MODES.clear();
        FLAGS.clear();
        CASTS.clear();
        stage = mode = progress = selected = pressure = 0;
        aura = 100;
        lesson = combat = meditating = false;
    }
}
