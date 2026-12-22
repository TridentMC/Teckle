package com.tridevmc.teckle.common.network.messages;

import com.tridevmc.compound.network.message.Message;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public abstract class TeckleMessage extends Message {

    /**
     * Sends to the players that have the chunk at the position, without loading it.
     */
    public void sendToAllWatching(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = ChunkPos.containing(pos);
        sendToMatching(player -> player.level() == level && player.getChunkTrackingView().contains(chunk));
    }
}