package com.tridevmc.teckle.common.network.messages;

import com.tridevmc.compound.network.message.Message;
import com.tridevmc.teckle.common.container.TeckleMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

public abstract class TeckleMessage extends Message {

    /**
     * Send to all players watching the given position, doesn't load the chunk.
     */
    public void sendToAllWatching(ServerLevel level, BlockPos pos) {
        ChunkPos chunk = ChunkPos.containing(pos);
        sendToMatching(player -> player.level() == level && player.getChunkTrackingView().contains(chunk));
    }

    @Nullable
    protected static BlockEntity getOpenTile(@Nullable Player player, BlockPos pos) {
        return player != null && player.containerMenu instanceof TeckleMenu<?> menu
                && menu.tile.getBlockPos().equals(pos) ? menu.tile : null;
    }
}
