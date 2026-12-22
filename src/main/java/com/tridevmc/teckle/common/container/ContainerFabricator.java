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
import com.tridevmc.teckle.common.tile.TileFabricator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ContainerFabricator extends TeckleMenu<TileFabricator> {

    private static final int GRID_SLOTS = 9;

    private final SimpleContainer preview = new SimpleContainer(1);
    private final int firstTemplateSlot;

    public ContainerFabricator(int containerId, Inventory inventory, TileFabricator tile) {
        super(TeckleObjects.menuFabricator.get(), containerId, inventory, tile);

        // The crafting grid, items can only be taken out of it.
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addSlot(new net.neoforged.neoforge.transfer.item.ResourceHandlerSlot(tile.getCraftingGrid(), tile.getCraftingGrid()::set,
                        j + i * 3, 8 + j * 18, 17 + i * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }

        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.getStackHandler(), j + i * 3, 116 + j * 18, 17 + i * 18);
            }
        }

        addPlayerSlots(inventory, 84);

        // Hidden slots that sync the template and its result to the client.
        this.firstTemplateSlot = slots.size();
        for (int i = 0; i < GRID_SLOTS; i++) {
            addSlot(hiddenSlot(tile.getTemplates(), i));
        }
        addSlot(hiddenSlot(preview, 0));
    }

    private static Slot hiddenSlot(Container container, int index) {
        return new Slot(container, index, 0, 0) {
            @Override
            public boolean isActive() {
                return false;
            }
        };
    }

    public ItemStack getTemplate(int index) {
        return slots.get(firstTemplateSlot + index).getItem();
    }

    public ItemStack getResult() {
        return slots.get(firstTemplateSlot + GRID_SLOTS).getItem();
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        // Left clicking an empty slot of the grid sets the template to whatever's held.
        boolean leftClick = buttonNum == 0
                && (containerInput == ContainerInput.PICKUP || containerInput == ContainerInput.QUICK_MOVE);
        if (leftClick && slotIndex >= 0 && slotIndex < GRID_SLOTS && !slots.get(slotIndex).hasItem()) {
            tile.setTemplateSlot(slotIndex, getCarried().isEmpty() ? ItemStack.EMPTY : getCarried().copyWithCount(1));
            return;
        }

        super.clicked(slotIndex, buttonNum, containerInput, player);
    }

    @Override
    public void broadcastChanges() {
        if (player.level() instanceof ServerLevel level)
            preview.setItem(0, tile.getTemplateResult(level));

        super.broadcastChanges();
    }

    @Override
    protected boolean moveIntoMachine(ItemStack stack) {
        // Only tops up what's already in the grid, nothing can be placed there.
        return moveItemStackTo(stack, 0, GRID_SLOTS, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}