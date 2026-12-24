package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

import java.util.stream.IntStream;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class ChangeQuarryBoundsMessage extends TeckleMessage {

    public BlockPos pos;
    public int left, right, forward;

    public ChangeQuarryBoundsMessage() {
    }

    public ChangeQuarryBoundsMessage(BlockPos pos, int left, int right, int forward) {
        this.pos = pos;
        this.left = left;
        this.right = right;
        this.forward = forward;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (IntStream.of(left, right, forward).anyMatch(i -> i > TileBeamQuarry.MAX_BOUND || i < 1))
            return;

        if (getOpenTile(player, pos) instanceof TileBeamQuarry quarry && !quarry.isActive())
            quarry.setDimensions(left, right, forward);
    }
}
