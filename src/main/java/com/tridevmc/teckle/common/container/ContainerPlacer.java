package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.TilePlacer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

public class ContainerPlacer extends TeckleMenu<TilePlacer> {

    public ContainerPlacer(int containerId, Inventory inventory, TilePlacer tile) {
        super(TeckleObjects.menuPlacer.get(), containerId, inventory, tile);

        addHandlerSlots(tile.getStackHandler(), 9);
        addPlayerSlots(inventory);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}
