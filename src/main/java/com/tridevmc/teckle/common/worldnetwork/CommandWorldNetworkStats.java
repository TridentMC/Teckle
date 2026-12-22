package com.tridevmc.teckle.common.worldnetwork;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class CommandWorldNetworkStats {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("tecklenetwork")
                .requires(Commands.hasPermission(Commands.LEVEL_OWNERS))
                .executes(context -> 0));
    }
}