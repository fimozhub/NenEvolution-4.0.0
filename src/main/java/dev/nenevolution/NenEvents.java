package dev.nenevolution;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.nenevolution.core.Ability;
import dev.nenevolution.core.Nen;
import dev.nenevolution.core.Pressure;
import dev.nenevolution.entity.NenCharacter;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Server side of the player's Nen. */
public final class NenEvents {
    private NenEvents() {}

    public static NenData data(ServerPlayer p) {
        return p.getData(NenMod.NEN);
    }

    private static Net.State state(ServerPlayer p) {
        Nen n = data(p).nen;
        int flags = (n.lesson ? 1 : 0) | (n.combat ? 2 : 0) | (n.meditating ? 4 : 0) | ((n.type + 1) << 3)
                | (n.selected << 6) | (n.pressure << 9);
        return new Net.State(p.getId(), n.stage.ordinal(), n.mode.ordinal(), n.progress, (int) n.aura, flags);
    }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, state(p));
    }

    static void toggle(ServerPlayer p, int request) {
        if (p.isSpectator()) return;
        Nen n = data(p).nen;
        if (request == Net.COMBAT) {
            if (n.stage == Nen.Stage.NONE) {
                p.displayClientMessage(Component.translatable("message.nenevolution.locked"), true);
                return;
            }
            n.toggleCombat();
            p.displayClientMessage(Component.translatable("message.nenevolution.combat_" + (n.combat ? "on" : "off")), true);
        } else if (request == Net.MEDITATE) {
            n.toggleMeditation();
            p.displayClientMessage(Component.translatable("message.nenevolution.meditate_" + (n.meditating ? "on" : "off")), true);
        } else if (request == Net.NEXT) {
            if (n.type < 0) return;
            n.nextAbility();
        } else if (request == Net.CAST) {
            double power = n.use();
            if (power <= 0) {
                p.displayClientMessage(Component.translatable("message.nenevolution.cannot_cast"), true);
                return;
            }
            Hatsu.cast(p, Hatsu.aim(p), Ability.values()[n.selected], power);
        } else if (request < 0 || request >= Nen.Mode.values().length) {
            return;
        } else if (!n.toggle(Nen.Mode.values()[request])) {
            p.displayClientMessage(Component.translatable(
                    n.combat ? "message.nenevolution.locked" : "message.nenevolution.need_combat"), true);
            return;
        }
        sync(p);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        NenData d = data(p);
        Nen n = d.nen;
        Nen.Mode before = n.mode;
        // Player movement is decided by the client, so compare positions rather than velocity.
        double dx = p.getX() - d.lastX, dz = p.getZ() - d.lastZ;
        d.lastX = p.getX();
        d.lastZ = p.getZ();
        boolean wasMeditating = n.meditating;
        boolean awakened = n.tick(dx * dx + dz * dz < 1.0E-4);
        if (awakened) {
            p.sendSystemMessage(Component.translatable("message.nenevolution.awakened").withStyle(ChatFormatting.AQUA));
        }
        if (p.tickCount % 10 == 0) pressure(p, n);
        if (p.isSprinting() && d.career.sprinted(Math.sqrt(dx * dx + dz * dz))) {
            p.sendSystemMessage(Component.translatable("exam.nenevolution.run_done").withStyle(ChatFormatting.GOLD));
        }
        if (awakened || before != n.mode || wasMeditating != n.meditating || p.tickCount % 10 == 0) sync(p);
    }

    /** Angry characters press on the player; a player in Ren intimidates monsters. */
    private static void pressure(ServerPlayer p, Nen n) {
        int tier = 0;
        NenCharacter source = null;
        if (!p.isCreative() && !p.isSpectator()) {
            for (NenCharacter c : p.serverLevel().getEntitiesOfClass(NenCharacter.class,
                    p.getBoundingBox().inflate(Pressure.RANGE), c -> c.getTarget() != null)) {
                int t = Pressure.tier(c.persona.power(), n.power(), n.mode, c.distanceTo(p));
                if (t > tier) {
                    tier = t;
                    source = c;
                }
            }
        }
        if (tier != n.pressure) {
            n.pressure = tier;
            sync(p);
        }
        if (tier > 0) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, tier - 1, false, false));
            if (tier >= 2) p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, tier - 2, false, false));
            if (tier == 3 && p.tickCount % 40 == 0) p.hurt(p.damageSources().indirectMagic(source, source), 2);
        }
        if (n.combat && n.mode == Nen.Mode.REN) {
            for (Monster m : p.serverLevel().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(6))) {
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            }
        }
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.GENERIC_KILL) || event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) return;
        float amount = event.getAmount();
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getEntity() instanceof ServerPlayer a) {
            amount *= (float) data(a).nen.attack();
        }
        if (event.getEntity() instanceof ServerPlayer p) {
            amount *= (float) data(p).nen.defence();
        }
        // Characters never die, and their sparring never kills. Applied after all multipliers.
        if (event.getEntity() instanceof NenCharacter c) {
            amount = Math.min(amount, Math.max(0, c.getHealth() - 1));
        }
        if (event.getSource().getEntity() instanceof NenCharacter && event.getEntity() instanceof ServerPlayer p) {
            amount = Math.min(amount, Math.max(0, p.getHealth() - 2));
        }
        event.setAmount(amount);
        // A blow breaks the concentration.
        if (event.getEntity() instanceof ServerPlayer p && amount > 0 && data(p).nen.meditating) {
            data(p).nen.meditating = false;
            sync(p);
        }
    }

    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && data(p).nen.mode == Nen.Mode.ZETSU) {
            event.modifyVisibility(0.35);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        NenData d = data(p);
        if (!d.metMentor) {
            d.metMentor = true;
            summonMentor(p);
            p.sendSystemMessage(Component.translatable("message.nenevolution.welcome").withStyle(ChatFormatting.YELLOW));
        }
        sync(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void onTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer seen && event.getEntity() instanceof ServerPlayer viewer) {
            PacketDistributor.sendToPlayer(viewer, state(seen));
        }
    }

    /** Brings the nearby mentor to the player, or creates one if there is none around. */
    private static void summonMentor(ServerPlayer p) {
        summon(p, Persona.WING);
    }

    /** Brings the nearby character of this kind to the player, or creates one. */
    private static void summon(ServerPlayer p, Persona persona) {
        BlockPos pos = p.blockPosition().relative(p.getDirection(), 2);
        if (!p.serverLevel().getBlockState(pos).getCollisionShape(p.serverLevel(), pos).isEmpty()) {
            pos = p.blockPosition();
        }
        List<NenCharacter> near = p.serverLevel().getEntitiesOfClass(NenCharacter.class,
                p.getBoundingBox().inflate(64), c -> c.persona == persona);
        if (near.isEmpty()) {
            NenMod.CHARACTERS.get(persona).get().spawn(p.serverLevel(), pos, MobSpawnType.EVENT);
        } else {
            near.get(0).teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nen")
                .then(Commands.literal("wing").executes(c -> {
                    summonMentor(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("exam").executes(c -> {
                    summon(c.getSource().getPlayerOrException(), Persona.EXAMINER);
                    return 1;
                }))
                .then(Commands.literal("arena").executes(c -> {
                    summon(c.getSource().getPlayerOrException(), Persona.RECEPTIONIST);
                    return 1;
                }))
                .then(Commands.literal("info").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    var career = data(p).career;
                    p.sendSystemMessage(Component.translatable("message.nenevolution.info", career.jenny, career.floor,
                            Component.translatable("exam.nenevolution.status." + career.exam)));
                    return 1;
                }))
                .then(Commands.literal("all").requires(s -> s.hasPermission(2))
                        .executes(c -> setStage(c, Nen.Stage.REN)))
                .then(Commands.literal("type").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, 6)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            Nen n = data(p).nen;
                            n.type = IntegerArgumentType.getInteger(c, "number") - 1;
                            n.selected = n.typeAbility();
                            sync(p);
                            return 1;
                        })))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .executes(c -> setStage(c, Nen.Stage.NONE))));
    }

    private static int setStage(CommandContext<CommandSourceStack> c, Nen.Stage stage) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        Nen n = data(p).nen;
        n.stage = stage;
        n.mode = Nen.Mode.NONE;
        n.lesson = false;
        n.combat = stage == Nen.Stage.REN;
        n.meditating = false;
        n.cooldown = 0;
        if (stage == Nen.Stage.REN && n.type < 0) {
            n.type = p.getRandom().nextInt(6);
            n.selected = n.typeAbility();
        }
        if (stage == Nen.Stage.NONE) n.type = -1;
        n.progress = 0;
        n.aura = Nen.MAX_AURA;
        sync(p);
        return 1;
    }
}
