package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.retriever.TileRetriever;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class RetrieverSelectorModeChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public boolean useSelector;

    public RetrieverSelectorModeChangeMessage() {
    }

    public RetrieverSelectorModeChangeMessage(BlockPos pos, boolean useSelector) {
        this.pos = pos;
        this.useSelector = useSelector;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileRetriever retriever) {
            retriever.setUseSelector(useSelector);
            retriever.setChanged();
        }
    }
}
