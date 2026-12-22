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

package com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode;

import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.SlotData;
import com.tridevmc.teckle.common.tile.sortingmachine.NetworkTileSortingMachineBase;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;
import java.util.Map;

public class SortModeAnyStack extends SortMode {

    public SortModeAnyStack(int id, String unlocalizedName, SortModeType type) {
        super(id, unlocalizedName, type);
    }

    public SortModeAnyStack() {
        super(SLOT_ANY_STACK, "sortmode.anystack", SortModeType.SLOT);
    }

    /**
     * @return how many items to try and push from a slot that matches the compartment stack.
     */
    protected int getMatchQuantity(ItemStack compartmentStack) {
        return compartmentStack.getCount();
    }

    /**
     * @return how many items to try and push from a slot sent down the default route.
     */
    protected int getDefaultQuantity(ItemStack sourceStack) {
        return sourceStack.getCount();
    }

    @Override
    public boolean pulse(TileSortingMachine sortingMachine, PullMode mode) {
        if (sortingMachine.getSource() == null)
            return false;

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty())
            return false;

        ResourceHandler<ItemResource> pushStackHandler = stacksToPush.get(0).itemHandler;

        for (int i = 0; i < stacksToPush.size(); i++) {
            ItemStack stackFromSource = stacksToPush.get(i).getStack();
            if (stackFromSource.isEmpty())
                continue;

            List<ResourceHandler<ItemResource>> compartments = sortingMachine.getCompartmentHandlers();
            for (int compartmentNumber = 0; compartmentNumber < compartments.size(); compartmentNumber++) {
                ResourceHandler<ItemResource> compartment = compartments.get(compartmentNumber);
                DyeColor compartmentColour = sortingMachine.colours[compartmentNumber];
                for (int slot = 0; slot < compartment.size(); slot++) {
                    ItemStack compartmentStack = ItemHandlers.getStack(compartment, slot);
                    if (!ItemHandlers.isItemEqual(compartmentStack, stackFromSource))
                        continue;

                    ItemStack result = sortingMachine.addToNetwork(pushStackHandler, i, getMatchQuantity(compartmentStack), compartmentColour == null ? Map.of()
                            : Map.of("colour", IntTag.valueOf(compartmentColour.getId())));

                    if (result.isEmpty())
                        return true;
                }
            }
        }

        if (!sortingMachine.defaultRoute.isBlocked()) {
            Map<String, Tag> data = !sortingMachine.defaultRoute.isColoured() ? Map.of()
                    : Map.of("colour", IntTag.valueOf(sortingMachine.defaultRoute.getColour().getId()));
            for (int sourceSlot = 0; sourceSlot < pushStackHandler.size(); sourceSlot++) {
                ItemStack sourceStack = ItemHandlers.getStack(pushStackHandler, sourceSlot);
                if (sourceStack.isEmpty())
                    continue;

                ItemStack result = sortingMachine.addToNetwork(pushStackHandler, sourceSlot, getDefaultQuantity(sourceStack), data);

                if (result.isEmpty())
                    return true;
            }
        }

        return false;
    }

    @Override
    public boolean canAcceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack acceptionResult = acceptTraveller(sortingMachine, traveller, true);
        return acceptionResult != null && acceptionResult.isEmpty();
    }

    @Override
    public int selectorPosition(TileSortingMachine sortingMachine) {
        return -1;
    }

    @Override
    public void onTick(TileSortingMachine sortingMachine) {
    }

    @Override
    public ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        return acceptTraveller(sortingMachine, traveller, false);
    }

    private ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, boolean simulate) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty())
            return null;

        CompoundTag data = traveller.data.copy();
        boolean setColour = false;
        List<ResourceHandler<ItemResource>> compartments = sortingMachine.getCompartmentHandlers();
        for (int compartmentNumber = 0; compartmentNumber < compartments.size() && !setColour; compartmentNumber++) {
            ResourceHandler<ItemResource> compartment = compartments.get(compartmentNumber);
            DyeColor compartmentColour = sortingMachine.getColours()[compartmentNumber];
            for (int slot = 0; slot < compartment.size(); slot++) {
                if (ItemHandlers.isItemEqual(travellerStack, ItemHandlers.getStack(compartment, slot))) {
                    if (compartmentColour != null) {
                        data.put("colour", IntTag.valueOf(compartmentColour.getId()));
                    } else {
                        data.remove("colour");
                    }
                    setColour = true;
                    break;
                }
            }
        }

        if (!setColour) {
            if (!sortingMachine.getDefaultRoute().isBlocked()) {
                applyDefaultRoute(sortingMachine, data);
                setColour = true;
            }
        }

        if (!setColour)
            return null;

        ItemStack result = insertIntoOutput(sortingMachine, travellerStack, data, false, simulate);

        if (!result.isEmpty() && !simulate) {
            if (result.getCount() != travellerStack.getCount())
                sortingMachine.setTriggered();
            traveller.setStack(result);
        } else if (!simulate) {
            sortingMachine.setTriggered();
        }

        return result;
    }
}