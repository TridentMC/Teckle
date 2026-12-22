/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.TileAlloyFurnace;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;

public class ContainerAlloyFurnace extends TeckleMenu<TileAlloyFurnace> {

    public final IntSupplier fuelBurnTime, cookTime, currentFuelWorth;

    public ContainerAlloyFurnace(int containerId, Inventory inventory, TileAlloyFurnace tile) {
        super(TeckleObjects.menuAlloyFurnace.get(), containerId, inventory, tile);

        // slots for recipe area.
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.getItemHandler(), j + i * 3, 44 + j * 18, 15 + i * 18);
            }
        }
        addHandlerSlot(tile.getItemHandler(), TileAlloyFurnace.FUEL_SLOT, 18, 51);
        addHandlerSlot(tile.getItemHandler(), TileAlloyFurnace.OUTPUT_SLOT, 146, 33);
        addPlayerSlots(inventory, 84);

        this.fuelBurnTime = sync(() -> tile.fuelBurnTime);
        this.cookTime = sync(() -> tile.cookTime);
        this.currentFuelWorth = sync(() -> tile.currentFuelWorth);
    }

    @Override
    protected boolean moveIntoMachine(ItemStack stack) {
        // Fuel goes in the fuel slot before the recipe slots.
        return moveItemStackTo(stack, TileAlloyFurnace.FUEL_SLOT, TileAlloyFurnace.FUEL_SLOT + 1, false)
                || moveItemStackTo(stack, 0, TileAlloyFurnace.INPUT_SLOTS, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}