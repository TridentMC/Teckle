package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

/**
 * Handles any changes to a sorting machine sort mode on the server.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class SortingMachineSortModeChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public SortMode sortMode;

    public SortingMachineSortModeChangeMessage() {
    }

    public SortingMachineSortModeChangeMessage(BlockPos pos, SortMode sortMode) {
        this.pos = pos;
        this.sortMode = sortMode;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileSortingMachine sortingMachine) {
            sortingMachine.setSortMode(sortMode);
        }
    }
}
