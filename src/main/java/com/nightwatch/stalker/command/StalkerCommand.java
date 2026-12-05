package com.nightwatch.stalker.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.nightwatch.stalker.StalkerMod;
import com.nightwatch.stalker.entity.StalkerEntity;
import com.nightwatch.stalker.network.ModNetwork;
import com.nightwatch.stalker.network.ScareType;
import com.nightwatch.stalker.server.StalkerDirector;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /stalker spawn|remove|hunt|reset|status|scare   (operator level 2) */
@Mod.EventBusSubscriber(modid = StalkerMod.MODID)
public class StalkerCommand {

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("stalker").requires(s -> s.hasPermission(2))
                .then(Commands.literal("spawn")
                        .executes(c -> spawn(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> spawn(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("remove")
                        .executes(c -> remove(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> remove(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("hunt")
                        .executes(c -> hunt(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> hunt(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("reset")
                        .executes(c -> reset(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("status")
                        .executes(c -> status(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> status(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("scare")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                                new String[]{"full", "sting", "static", "tremor"}, b))
                                        .executes(c -> scare(c.getSource(), EntityArgument.getPlayer(c, "player"),
                                                StringArgumentType.getString(c, "type")))))));
    }

    private static int spawn(CommandSourceStack src, ServerPlayer p) {
        if (StalkerDirector.spawnFor(p)) {
            src.sendSuccess(() -> Component.literal("A stalker is now watching " + p.getName().getString()), true);
            return 1;
        }
        src.sendFailure(Component.literal("Could not spawn (already has one, or no valid spot nearby)."));
        return 0;
    }

    private static int remove(CommandSourceStack src, ServerPlayer p) {
        StalkerDirector.discardFor(p.getUUID());
        src.sendSuccess(() -> Component.literal("Removed the stalker of " + p.getName().getString()), true);
        return 1;
    }

    private static int hunt(CommandSourceStack src, ServerPlayer p) {
        StalkerEntity s = StalkerDirector.getActive(p.getUUID());
        if (s == null) {
            src.sendFailure(Component.literal("That player has no stalker. Use /stalker spawn first."));
            return 0;
        }
        s.forceHunt(p);
        src.sendSuccess(() -> Component.literal("The hunt begins for " + p.getName().getString()), true);
        return 1;
    }

    private static int reset(CommandSourceStack src, ServerPlayer p) {
        StalkerDirector.resetEncounters(p);
        src.sendSuccess(() -> Component.literal("Escalation reset for " + p.getName().getString()), true);
        return 1;
    }

    private static int status(CommandSourceStack src, ServerPlayer p) {
        StalkerEntity s = StalkerDirector.getActive(p.getUUID());
        String info = (s == null) ? "no active stalker" : "phase " + s.getPhase() + ", distance "
                + String.format("%.1f", s.distanceTo(p)) + " blocks, health " + String.format("%.0f", s.getHealth());
        int enc = StalkerDirector.getEncounters(p);
        src.sendSuccess(() -> Component.literal(p.getName().getString() + ": " + info + " | encounters: " + enc), false);
        return 1;
    }

    private static int scare(CommandSourceStack src, ServerPlayer p, String type) {
        final ScareType t = parseType(type);
        if (t == null) {
            src.sendFailure(Component.literal("Unknown scare type. Use full, sting, static or tremor."));
            return 0;
        }
        ModNetwork.sendScare(p, t, -1, t == ScareType.FULL ? 50 : 20, 1.0F);
        src.sendSuccess(() -> Component.literal("Scared " + p.getName().getString() + " (" + t + ")"), true);
        return 1;
    }

    private static ScareType parseType(String type) {
        for (ScareType t : ScareType.values()) {
            if (t.name().equalsIgnoreCase(type)) return t;
        }
        return null;
    }
}
