package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class SortingMachineColourChangeMessage extends TeckleMessage {

    public BlockPos pos;
    public int compartment;
    public @Nullable DyeColor colour;

    public SortingMachineColourChangeMessage() {
    }

    public SortingMachineColourChangeMessage(BlockPos pos, int compartment, @Nullable DyeColor colour) {
        this.pos = pos;
        this.compartment = compartment;
        this.colour = colour;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileSortingMachine sortingMachine
                && compartment >= 0 && compartment < sortingMachine.colours.length) {
            sortingMachine.colours[compartment] = colour;
            sortingMachine.setChanged();
        }
    }
}
