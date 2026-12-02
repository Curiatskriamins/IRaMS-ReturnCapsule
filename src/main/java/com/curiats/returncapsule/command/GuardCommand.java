package com.curiats.returncapsule.command;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;


import com.curiats.returncapsule.ReturnCapsuleMod;
import com.curiats.returncapsule.guard.position.ForcedDisplacementGuard;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ReturnCapsuleMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GuardCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("returncapsule")
                .then(Commands.literal("guard").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayer();
                    if (player == null) {
                        context.getSource().sendFailure(Component.literal("[returncapsule] player only"));
                        return 0;
                    }
                    return ForcedDisplacementGuard.report(context.getSource(), player);
                })));
    }

    private GuardCommand() {
    }
}
