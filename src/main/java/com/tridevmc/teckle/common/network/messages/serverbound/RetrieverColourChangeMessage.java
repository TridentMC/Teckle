package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.retriever.TileRetriever;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class RetrieverColourChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public @Nullable DyeColor colour;

    public RetrieverColourChangeMessage() {
    }

    public RetrieverColourChangeMessage(BlockPos pos, @Nullable DyeColor colour) {
        this.pos = pos;
        this.colour = colour;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileRetriever retriever)
            retriever.setColour(colour);
    }
}
