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
import com.tridevmc.teckle.common.network.messages.clientbound.FabricatorTemplateMessage;
import com.tridevmc.teckle.common.tile.TileFabricator;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ContainerFabricator extends TeckleMenu<TileFabricator> {

    private static final int GRID_SLOTS = 9;

    // The template followed by its result, clients get this from the server.
    private List<ItemStack> template = NonNullList.withSize(GRID_SLOTS + 1, ItemStack.EMPTY);

    public ContainerFabricator(int containerId, Inventory inventory, TileFabricator tile) {
        super(TeckleObjects.menuFabricator.get(), containerId, inventory, tile);

        // slots for the grid, items can only be taken out.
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
    }

    public void setTemplate(List<ItemStack> template) {
        this.template = template;
    }

    public ItemStack getTemplate(int index) {
        return template.get(index);
    }

    public ItemStack getResult() {
        return template.getLast();
    }

    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        // Set the template if an empty slot in the grid was left clicked.
        boolean leftClick = buttonNum == 0
                && (containerInput == ContainerInput.PICKUP || containerInput == ContainerInput.QUICK_MOVE);
        if (leftClick && slotIndex >= 0 && slotIndex < GRID_SLOTS && !slots.get(slotIndex).hasItem()) {
            if (!player.level().isClientSide())
                tile.setTemplateSlot(slotIndex, getCarried().isEmpty() ? ItemStack.EMPTY : getCarried().copyWithCount(1));
            return;
        }

        super.clicked(slotIndex, buttonNum, containerInput, player);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();

        if (!(player instanceof ServerPlayer serverPlayer))
            return;

        List<ItemStack> current = new ArrayList<>(tile.getTemplates().getItems());
        current.add(tile.getTemplateResult(serverPlayer.level()));
        if (!ItemStack.listMatches(template, current)) {
            template = current;
            new FabricatorTemplateMessage(containerId, template, serverPlayer.registryAccess()).sendTo(serverPlayer);
        }
    }

    @Override
    protected boolean moveIntoMachine(ItemStack stack) {
        // Only add to stacks that are already in the grid.
        return moveItemStackTo(stack, 0, GRID_SLOTS, false);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}