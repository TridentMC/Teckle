package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

/**
 * Handles any changes in the pull mode of a sorting machine on the server.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class SortingMachinePullModeChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public PullMode pullMode;

    public SortingMachinePullModeChangeMessage() {
    }

    public SortingMachinePullModeChangeMessage(BlockPos pos, PullMode pullMode) {
        this.pos = pos;
        this.pullMode = pullMode;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileSortingMachine sortingMachine) {
            sortingMachine.setPullMode(pullMode);
        }
    }
}
