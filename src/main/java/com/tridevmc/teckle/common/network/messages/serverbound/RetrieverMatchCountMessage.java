package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.retriever.TileRetriever;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class RetrieverMatchCountMessage extends TeckleMessage {

    public BlockPos pos;
    public boolean matchCount;

    public RetrieverMatchCountMessage() {
    }

    public RetrieverMatchCountMessage(BlockPos pos, boolean matchCount) {
        this.pos = pos;
        this.matchCount = matchCount;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileRetriever retriever) {
            retriever.setMatchCount(matchCount);
            retriever.setChanged();
        }
    }
}
