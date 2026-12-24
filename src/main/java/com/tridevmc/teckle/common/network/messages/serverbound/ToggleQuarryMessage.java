package com.tridevmc.teckle.common.network.messages.serverbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;
import org.jspecify.annotations.Nullable;

@RegisteredMessage(channel = "network", destination = LogicalSide.SERVER)
public class ToggleQuarryMessage extends TeckleMessage {

    public BlockPos pos;
    public boolean active;

    public ToggleQuarryMessage() {
    }

    public ToggleQuarryMessage(BlockPos pos, boolean active) {
        this.pos = pos;
        this.active = active;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (getOpenTile(player, pos) instanceof TileBeamQuarry quarry)
            quarry.setActive(active);
    }
}
