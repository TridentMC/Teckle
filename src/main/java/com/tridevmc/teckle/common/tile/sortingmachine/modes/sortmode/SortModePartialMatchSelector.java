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
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.*;

public class SortModePartialMatchSelector extends SortMode {

    public int selectorPosition = 0;
    public int compartmentSlot = 0;
    public int coolDown = 5;

    public SortModePartialMatchSelector() {
        super(COMPARTMENT_PARTIAL_MATCH_SELECTOR, "sortmode.partialmatchselector", SortModeType.COMPARTMENT);
    }

    @Override
    public boolean pulse(TileSortingMachine sortingMachine, PullMode mode) {
        if (sortingMachine.getSource() == null)
            return false;

        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty())
            return false;

        AdvancedItemStackHandler buffer = sortingMachine.getBufferData().getHandler();
        if (stacksToPush.get(0).itemHandler == buffer) {
            return false;
        }

        ResourceHandler<ItemResource> compartmentHandler = sortingMachine.getCompartmentHandlers().get(selectorPosition);
        Map<SlotData, Integer> slotsToExtract = new LinkedHashMap<>();
        // Gather information to shove in the buffer, as well as confirm that it will all fit.
        for (int i = 0; i < compartmentHandler.size(); i++) {
            ItemStack compartmentStack = ItemHandlers.getStack(compartmentHandler, i);
            if (compartmentStack.isEmpty())
                continue;

            Optional<SlotData> matchingSlotData = stacksToPush.stream().filter(slotData -> matches(slotData.getStack(), compartmentStack)).findFirst();

            if (matchingSlotData.isPresent() && matchingSlotData.get().canExtractCount(compartmentStack.getCount())
                    && buffer.canInsertItem(compartmentStack)) {
                slotsToExtract.put(matchingSlotData.get(), compartmentStack.getCount());
            }
        }
        AdvancedItemStackHandler bufferClone = buffer.copy();
        // Confirm the buffer can fit everything before attempting actual insertion into the real thing.
        for (Map.Entry<SlotData, Integer> slotCountEntry : slotsToExtract.entrySet()) {
            // If it didn't fit, return false.
            if (!bufferClone.insertItem(slotCountEntry.getKey().extract(slotCountEntry.getValue(), true), false).isEmpty()) {
                return false;
            }
        }

        for (Map.Entry<SlotData, Integer> slotCountEntry : slotsToExtract.entrySet()) {
            buffer.insertItem(slotCountEntry.getKey().extract(slotCountEntry.getValue(), false), false);
        }

        sortingMachine.getPullMode().pause();
        return true;
    }

    /**
     * @return true if there's enough of the compartment stack's item in the given stack.
     */
    private static boolean matches(ItemStack stack, ItemStack compartmentStack) {
        return ItemHandlers.isItemEqual(stack, compartmentStack) && stack.getCount() >= compartmentStack.getCount();
    }

    private Optional<ItemStack> findMatch(ResourceHandler<ItemResource> compartment, ItemStack stack) {
        return ItemHandlers.stream(compartment).filter(s -> !s.isEmpty() && matches(stack, s)).findFirst();
    }

    @Override
    public boolean canAcceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return false;
        }

        Optional<ItemStack> matchingStack = findMatch(sortingMachine.getCompartmentHandlers().get(selectorPosition), travellerStack);
        if (matchingStack.isPresent() && !sortingMachine.getPullMode().isPaused()) {
            return sortingMachine.getBuffer().canInsertItem(travellerStack);
        }

        return canDefaultRoute(sortingMachine, traveller, travellerStack, false);
    }

    @Override
    public int selectorPosition(TileSortingMachine sortingMachine) {
        return selectorPosition;
    }

    @Override
    public void onTick(TileSortingMachine sortingMachine) {
        if (coolDown > 0) {
            coolDown--;
            return;
        }
        coolDown = 5;

        // Do some checks to see if this tick should actually perform anything.
        if (!sortingMachine.getPullMode().isPaused())
            return;
        List<SlotData> stacksToPush = sortingMachine.getStacksToPush(false);
        if (stacksToPush.isEmpty()) {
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

        // Stick with the current compartment slot if it still works, otherwise find another one that does.
        ItemStack selectedCompartmentStack = ItemStack.EMPTY;
        SlotData selectedSlotData = null;
        for (int i = -1; i < compartmentHandler.size() && selectedSlotData == null; i++) {
            int slot = i < 0 ? compartmentSlot : i;
            ItemStack compartmentStack = ItemHandlers.getStack(compartmentHandler, slot);
            if (compartmentStack.isEmpty())
                continue;

            selectedSlotData = stacksToPush.stream().filter(slotData -> matches(slotData.getStack(), compartmentStack)).findFirst().orElse(null);
            if (selectedSlotData != null) {
                compartmentSlot = slot;
                selectedCompartmentStack = compartmentStack;
            }
        }

        // If nothing was found then reset the compartment slot, unpause the pull mode, and choose a new selector position.
        if (selectedSlotData == null) {
            compartmentSlot = 0;
            sortingMachine.getPullMode().unpause();
            selectorPosition = nextCompartment(sortingMachine.getCompartmentHandlers(), selectorPosition + 1);
            return;
        }

        // Add what we found to the network.
        sortingMachine.addToNetwork(selectedSlotData.itemHandler, selectedSlotData.slot, selectedCompartmentStack.getCount(),
                compartmentColour == null ? Map.of() : Map.of("colour", IntTag.valueOf(compartmentColour.getId())));

        // If the buffer has been emptied move the selector.
        if (ItemHandlers.stream(bufferHandler).allMatch(stack -> stack.isEmpty() ||
                ItemHandlers.stream(compartmentHandler).noneMatch(tStack -> ItemHandlers.isItemEqual(tStack, stack)))) {
            selectorPosition = nextCompartment(sortingMachine.getCompartmentHandlers(), selectorPosition + 1);
            sortingMachine.getPullMode().unpause();
        }
    }

    @Override
    public ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from) {
        ItemStack travellerStack = traveller.getStack();
        if (travellerStack.isEmpty()) {
            return null;
        }

        Optional<ItemStack> matchingStack = findMatch(sortingMachine.getCompartmentHandlers().get(selectorPosition), travellerStack);
        if (matchingStack.isPresent() && !sortingMachine.getPullMode().isPaused()) {
            ItemStack toInsert = travellerStack.copyWithCount(matchingStack.get().getCount());
            ItemStack leftover = sortingMachine.getBuffer().insertItem(toInsert, false);
            int remaining = travellerStack.getCount() - toInsert.getCount() + leftover.getCount();
            sortingMachine.getPullMode().pause();
            return remaining > 0 ? travellerStack.copyWithCount(remaining) : ItemStack.EMPTY;
        } else if (!sortingMachine.getDefaultRoute().isBlocked()) {
            return defaultRouteStack(sortingMachine, traveller, travellerStack);
        }

        return null;
    }

    @Override
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("selectorPosition", selectorPosition);
        tag.putInt("compartmentSlot", compartmentSlot);
        tag.putInt("cooldown", coolDown);
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        selectorPosition = tag.getIntOr("selectorPosition", 0);
        compartmentSlot = tag.getIntOr("compartmentSlot", 0);
        coolDown = tag.getIntOr("cooldown", coolDown);
    }
}