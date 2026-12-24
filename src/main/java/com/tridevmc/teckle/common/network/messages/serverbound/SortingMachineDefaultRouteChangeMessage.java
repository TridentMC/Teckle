package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine.DefaultRoute;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

/**
 * Handles any change of the default route colour for the sorting machine on the server.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class SortingMachineDefaultRouteChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public DefaultRoute defaultRoute;

    public SortingMachineDefaultRouteChangeMessage() {
    }

    public SortingMachineDefaultRouteChangeMessage(BlockPos pos, DefaultRoute defaultRoute) {
        this.pos = pos;
        this.defaultRoute = defaultRoute;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileSortingMachine sortingMachine) {
            sortingMachine.defaultRoute = defaultRoute;
            sortingMachine.setChanged();
        }
    }
}
