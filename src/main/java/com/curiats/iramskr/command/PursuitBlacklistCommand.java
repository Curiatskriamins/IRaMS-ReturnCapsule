package com.curiats.iramskr.command;

import com.curiats.iramskr.IramskrMod;
import com.curiats.iramskr.util.MaliciousDamageTypes;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IramskrMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PursuitBlacklistCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("iramskr")
                .then(Commands.literal("pursuit")
                        .then(Commands.literal("blacklist")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                                .executes(context -> {
                                                    MinecraftServer server = context.getSource().getServer();
                                                    String id = StringArgumentType.getString(context, "id");
                                                    if (!MaliciousDamageTypes.add(server, id)) {
                                                        context.getSource().sendFailure(
                                                                Component.literal("[iramskr] invalid or existing blacklist entry"));
                                                        return 0;
                                                    }
                                                    context.getSource().sendSuccess(
                                                            () -> Component.literal("[iramskr] blacklisted " + id), true);
                                                    return 1;
                                                })))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                                .executes(context -> {
                                                    MinecraftServer server = context.getSource().getServer();
                                                    String id = StringArgumentType.getString(context, "id");
                                                    if (!MaliciousDamageTypes.remove(server, id)) {
                                                        context.getSource().sendFailure(
                                                                Component.literal("[iramskr] blacklist entry not found"));
                                                        return 0;
                                                    }
                                                    context.getSource().sendSuccess(
                                                            () -> Component.literal("[iramskr] removed " + id), true);
                                                    return 1;
                                                })))
                                .then(Commands.literal("list").executes(context -> {
                                    MinecraftServer server = context.getSource().getServer();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("[iramskr] " + String.join(", ",
                                                    MaliciousDamageTypes.list(server))), false);
                                    return 1;
                                })))));
    }

    private PursuitBlacklistCommand() {
    }
}
