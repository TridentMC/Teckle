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
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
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

import java.util.*;
import java.util.stream.Collectors;

/**
 * Full match sort mode without a slider, will accept only if all items in a given compartment are available.
 */
public class SortModeFullMatch extends SortModeFullMatchBase {

    public SortModeFullMatch() {
        super(COMPARTMENT_FULL_MATCH, "sortmode.fullmatch", SortModeType.COMPARTMENT);
        selectorPosition = -1;
    }

    @Override
    public boolean pulse(TileSortingMachine sortingMachine, PullMode mode) {
        if (sortingMachine.getSource() == null)
            return false;

        if (sortingMachine.getStacksToPush(false).isEmpty())
            return false;

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(true);
        AdvancedItemStackHandler buffer = sortingMachine.getBufferData().getHandler();

        if (selectorPosition != -1) {
            genStacksToSatisfy(buffer, sortingMachine.getCompartmentHandlers());
        }

        if (stacksLeftToSatisfy.isEmpty()) {
            int selectedCompartment = -1;
            Map<ItemStack, List<SlotData>> matchingDataBySlot = new LinkedHashMap<>();

            for (int compartment = 0; compartment < 8 && selectedCompartment == -1; compartment++) {
                List<ItemStack> required = getRequiredTotals(sortingMachine.getCompartmentHandlers().get(compartment));
                if (required.isEmpty())
                    continue;

                matchingDataBySlot.clear();
                for (ItemStack requiredStack : required) {
                    List<SlotData> matchingData = stacksToPush.stream().filter(slotData -> slotData.isItemEqual(requiredStack)).collect(Collectors.toList());
                    if (matchingData.stream().mapToInt(SlotData::getCount).sum() >= requiredStack.getCount()) {
                        matchingDataBySlot.put(requiredStack, matchingData);
                    }
                }

                if (matchingDataBySlot.size() == required.size()) {
                    selectedCompartment = compartment;
                }
            }

            if (selectedCompartment != -1) {
                AdvancedItemStackHandler bufferCopy = buffer.copy();
                boolean canFit = matchingDataBySlot.keySet().stream().allMatch(s -> bufferCopy.insertItem(s, false).isEmpty());

                // Odds are this won't ever happen but this is just in case we can't fit all the items into the buffer to be pushed.
                if (!canFit) {
                    selectorPosition = -1;
                    return false;
                }

                // Inserts all the matching items into the buffer.
                for (Map.Entry<ItemStack, List<SlotData>> itemStackListEntry : matchingDataBySlot.entrySet()) {
                    ItemStack stack = itemStackListEntry.getKey();
                    for (SlotData matchingSlot : itemStackListEntry.getValue()) {
                        ItemStack extractedStack;
                        while (!stack.isEmpty() && !(extractedStack = matchingSlot.extract(stack.getCount(), false)).isEmpty()) {
                            stack.shrink(extractedStack.getCount());
                            buffer.insertItem(extractedStack, false);
                        }
                    }
                }
            }
            selectorPosition = selectedCompartment;
        } else {
            // Gather information to shove in the buffer, as well as confirm that it will all fit.
            if (gatherRequiredStacks(sortingMachine, stacksToPush)) return false;
        }

        if (selectorPosition != -1) {
            genStacksToSatisfy(buffer, sortingMachine.getCompartmentHandlers());
        }
        if (stacksLeftToSatisfy.isEmpty()) {
            sortingMachine.getPullMode().pause();
            return true;
        }

        return false;
    }

    private List<ItemStack> getRequiredTotals(ResourceHandler<ItemResource> compartment) {
        List<ItemStack> totals = new ArrayList<>();
        for (ItemStack stack : getCompartmentStacks(compartment)) {
            totals.stream().filter(total -> ItemHandlers.isItemEqual(total, stack)).findFirst()
                    .ifPresentOrElse(total -> total.grow(stack.getCount()), () -> totals.add(stack));
        }
        return totals;
    }

    @Override
    public boolean canAcceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return false;
        }
        List<ResourceHandler<ItemResource>> compartments = sortingMachine.getCompartmentHandlers();

        // choose the compartment...
        if (selectorPosition == -1) {
            for (int compartment = 0; compartment < compartments.size(); compartment++) {
                boolean matches = getCompartmentStacks(compartments.get(compartment)).stream()
                        .anyMatch(s -> ItemHandlers.isItemEqual(s, travellerStack) && travellerStack.getCount() >= s.getCount());
                if (matches) {
                    selectorPosition = compartment;
                    break;
                }
            }

            if (selectorPosition == -1)
                return !sortingMachine.getDefaultRoute().isBlocked() && sortingMachine.getBuffer().canInsertItem(travellerStack);
        }

        List<ItemStack> stacksToSatisfy = stacksLeftToSatisfy.stream().map(ItemStack::copy).collect(Collectors.toList());
        if (stacksToSatisfy.isEmpty()) {
            for (ResourceHandler<ItemResource> compartment : compartments) {
                stacksToSatisfy = getCompartmentStacks(compartment);
                if (stacksToSatisfy.stream().anyMatch(stack -> ItemHandlers.isItemEqual(stack, travellerStack)))
                    break;
            }

            removeSatisfied(stacksToSatisfy, sortingMachine.getBuffer());
        }

        if (stacksToSatisfy.stream().anyMatch(stack -> ItemHandlers.isItemEqual(stack, travellerStack))) {
            return sortingMachine.getBuffer().canInsertItem(travellerStack);
        }

        return canDefaultRoute(sortingMachine, traveller, travellerStack, false);
    }

    @Override
    public ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return null;
        }

        if (stacksLeftToSatisfy.isEmpty()) {
            sortingMachine.getPullMode().pause();

            List<ResourceHandler<ItemResource>> compartments = sortingMachine.getCompartmentHandlers();
            for (int i = 0; i < compartments.size(); i++) {
                List<ItemStack> stacks = getCompartmentStacks(compartments.get(i));
                if (stacks.stream().anyMatch(stack -> ItemHandlers.isItemEqual(stack, travellerStack))) {
                    selectorPosition = i;
                    stacksLeftToSatisfy = stacks;
                    break;
                }
            }

            removeSatisfied(stacksLeftToSatisfy, sortingMachine.getBuffer());
        }

        Optional<ItemStack> matchingStack = stacksLeftToSatisfy.stream()
                .filter(stack -> ItemHandlers.isItemEqual(stack, travellerStack)).findFirst();
        return handleAcceptedTraveller(sortingMachine, traveller, travellerStack, matchingStack);
    }

    @Override
    public void onTick(TileSortingMachine sortingMachine) {
        if (coolDown > 0) {
            coolDown--;
            return;
        }
        coolDown = 5;

        if (!sortingMachine.getPullMode().isPaused()) {
            return;
        } else if (selectorPosition < 0) {
            sortingMachine.getPullMode().unpause();
            return;
        }

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty()) {
            sortingMachine.getPullMode().unpause();
            return;
        }

        ResourceHandler<ItemResource> pushStackHandler = stacksToPush.get(0).itemHandler;
        if (pushStackHandler != sortingMachine.getBufferData().getHandler()) {
            return;
        }

        ResourceHandler<ItemResource> compartmentHandler = sortingMachine.getCompartmentHandlers().get(selectorPosition);
        DyeColor compartmentColour = sortingMachine.colours[selectorPosition];

        Selection selection = selectCompartmentSlot(sortingMachine, compartmentHandler, pushStackHandler);
        if (selection == null)
            return;

        sortingMachine.addToNetwork(selection.slot().itemHandler, selection.slot().slot, selection.count(),
                compartmentColour != null ? Map.of("colour", IntTag.valueOf(compartmentColour.getId())) : Map.of());

        // If the buffer has been emptied move the selector.
        if (ItemHandlers.stream(pushStackHandler).allMatch(ItemStack::isEmpty)) {
            compartmentSlot = 0;
            selectorPosition = -1;
            sortingMachine.getPullMode().unpause();
        }
    }
}