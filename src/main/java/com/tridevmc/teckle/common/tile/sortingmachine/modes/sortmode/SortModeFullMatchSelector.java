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
import net.minecraft.nbt.IntTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SortModeFullMatchSelector extends SortModeFullMatchBase {

    public SortModeFullMatchSelector() {
        super(COMPARTMENT_FULL_MATCH_SELECTOR, "sortmode.fullmatchselector", SortModeType.COMPARTMENT);
    }

    @Override
    public boolean pulse(TileSortingMachine sortingMachine, PullMode mode) {
        if (sortingMachine.getSource() == null)
            return false;

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty())
            return false;

        if (stacksToPush.get(0).itemHandler == sortingMachine.getBufferData().getHandler()) {
            genStacksToSatisfy(sortingMachine.getBufferData().getHandler(), sortingMachine.getCompartmentHandlers());
            if (stacksLeftToSatisfy.isEmpty()) {
                sortingMachine.getPullMode().pause();
                return false;
            }
        }

        changeCompartment(sortingMachine);
        genStacksToSatisfy(sortingMachine.getBufferData().getHandler(), sortingMachine.getCompartmentHandlers());
        if (stacksLeftToSatisfy.isEmpty()) {
            sortingMachine.getPullMode().pause();
            return true;
        } else {
            stacksToPush = sortingMachine.getStacksToPush(true);
        }

        if (gatherRequiredStacks(sortingMachine, stacksToPush)) return false;

        if (stacksLeftToSatisfy.isEmpty()) {
            sortingMachine.getPullMode().pause();
        }
        return true;
    }

    @Override
    public void onTick(TileSortingMachine sortingMachine) {
        if (coolDown > 0) {
            coolDown--;
            return;
        }
        coolDown = 5;

        if (!sortingMachine.getPullMode().isPaused())
            return;

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty() || stacksToPush.stream().allMatch(SlotData::isEmpty)) {
            sortingMachine.getPullMode().unpause();
            return;
        }

        ResourceHandler<ItemResource> bufferHandler = stacksToPush.get(0).itemHandler;
        if (bufferHandler != sortingMachine.getBufferData().getHandler()) {
            sortingMachine.getPullMode().unpause();
            return;
        }

        ResourceHandler<ItemResource> compartmentHandler = sortingMachine.getCompartmentHandlers().get(selectorPosition);
        DyeColor compartmentColour = sortingMachine.colours[selectorPosition];

        Selection selection = selectCompartmentSlot(sortingMachine, compartmentHandler, bufferHandler);
        if (selection == null)
            return;

        sortingMachine.addToNetwork(selection.slot().itemHandler, selection.slot().slot, selection.count(),
                compartmentColour != null ? Map.of("colour", IntTag.valueOf(compartmentColour.getId())) : Map.of());

        // If the buffer has been emptied move the selector.
        List<ItemStack> compartmentStacks = getCompartmentStacks(compartmentHandler);
        if (ItemHandlers.stream(bufferHandler).allMatch(stack -> stack.isEmpty() ||
                compartmentStacks.stream().noneMatch(tStack -> ItemHandlers.isItemEqual(tStack, stack)))) {
            sortingMachine.getPullMode().unpause();
            compartmentSlot = 0;
            selectorPosition = nextCompartment(sortingMachine.getCompartmentHandlers(), selectorPosition + 1);
        }
    }

    private void changeCompartment(TileSortingMachine sortingMachine) {
        List<ResourceHandler<ItemResource>> compartments = sortingMachine.getCompartmentHandlers();
        if (getCompartmentStacks(compartments.get(selectorPosition)).isEmpty()) {
            selectorPosition = nextCompartment(compartments, selectorPosition + 1);
        }
    }

    @Override
    public boolean canAcceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return false;
        }

        genStacksToSatisfy(sortingMachine.getBuffer(), sortingMachine.getCompartmentHandlers());
        if (stacksLeftToSatisfy.stream().anyMatch(stack -> ItemHandlers.isItemEqual(stack, travellerStack))) {
            return sortingMachine.getBuffer().canInsertItem(travellerStack);
        }

        return canDefaultRoute(sortingMachine, traveller, travellerStack, !sortingMachine.isLoaded());
    }

    @Override
    public ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return null;
        }

        genStacksToSatisfy(sortingMachine.getBuffer(), sortingMachine.getCompartmentHandlers());
        Optional<ItemStack> matchingStack = stacksLeftToSatisfy.stream()
                .filter(stack -> ItemHandlers.isItemEqual(stack, travellerStack)).findFirst();
        ItemStack handledStack = handleAcceptedTraveller(sortingMachine, traveller, travellerStack, matchingStack);
        if (handledStack != null) return handledStack;
        if (stacksLeftToSatisfy.isEmpty()) {
            sortingMachine.getPullMode().pause();
        }

        return null;
    }
}