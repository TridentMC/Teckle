package com.tridevmc.teckle.common.network.messages;

import com.tridevmc.compound.network.message.Message;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

public abstract class TeckleMessage extends Message {

    /**
     * Send to all players watching the given position, doesn't load the chunk.
     */
    public void sendToAllWatching(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = ChunkPos.containing(pos);
        sendToMatching(player -> player.level() == level && player.getChunkTrackingView().contains(chunk));
    }
}