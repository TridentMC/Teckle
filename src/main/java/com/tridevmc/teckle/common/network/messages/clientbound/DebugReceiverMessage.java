package com.tridevmc.teckle.common.network.messages.clientbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;

/**
 * Handles debug messages for developers, currently just for me.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.CLIENT)
public class DebugReceiverMessage extends TeckleMessage {

    public String message = "";

    public DebugReceiverMessage() {
    }

    public DebugReceiverMessage(String message) {
        this.message = message;
    }

    @Override
    public void handle(@Nullable Player receiver) {
        if (receiver != null && TeckleLog.isDeveloper(receiver) && TeckleLog.debugChatActive) {
            receiver.sendSystemMessage(Component.literal(message));
        }
    }
}