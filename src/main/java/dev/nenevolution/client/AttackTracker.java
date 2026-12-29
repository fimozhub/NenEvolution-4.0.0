package dev.nenevolution.client;

import dev.nenevolution.ClientState;
import dev.nenevolution.NenMod;
import dev.nenevolution.entity.NenCharacter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/** Notices when a player in the combat stance strikes and picks the next move of the combo. */
@EventBusSubscriber(modid = NenMod.ID, value = Dist.CLIENT)
public final class AttackTracker {
    private AttackTracker() {}

    private static final class State {
        boolean swinging;
        int swingTime, combo;
        long start = -100;
    }

    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        for (AbstractClientPlayer p : mc.level.players()) {
            State s = STATES.computeIfAbsent(p, k -> new State());
            boolean began = p.swinging && (!s.swinging || p.swingTime < s.swingTime);
            s.swinging = p.swinging;
            s.swingTime = p.swingTime;
            // Digging also swings the arm; that is not an attack.
            boolean digging = p == mc.player && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK;
            if (began && !digging && ClientState.combat(p.getId()) && now - s.start >= 5) {
                s.combo = now - s.start < 24 ? s.combo + 1 : 0;
                s.start = now;
            }
        }
    }

    /** The current attack frame of a player or character, or null. */
    static float[] frame(LivingEntity entity, float partial) {
        if (entity instanceof NenCharacter c) {
            float[][] move = switch (c.action()) {
                case NenCharacter.PUNCH_RIGHT -> Anim.CROSS;
                case NenCharacter.PUNCH_LEFT -> Anim.JAB;
                case NenCharacter.KICK -> Anim.KICK;
                case NenCharacter.UPPERCUT -> Anim.UPPERCUT;
                default -> null;
            };
            // Characters' blows land two ticks later than players', so their wind-up is longer.
            return move == null ? null : Anim.sample(move, c.tickCount + partial - c.actionStart - 2);
        }
        if (!(entity instanceof AbstractClientPlayer p) || !ClientState.combat(p.getId())) return null;
        State s = STATES.get(p);
        if (s == null) return null;
        float[][][] set = p.getMainHandItem().isEmpty() ? Anim.FISTS : Anim.WEAPON;
        return Anim.sample(set[s.combo % set.length], p.level().getGameTime() - s.start + partial);
    }
}
