package com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode;

import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import com.tridevmc.teckle.common.tile.inv.SlotData;
import com.tridevmc.teckle.common.tile.sortingmachine.NetworkTileSortingMachineBase;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.*;
import java.util.stream.Collectors;

public abstract class SortModeFullMatchBase extends SortMode {

    public int selectorPosition = 0;
    public int compartmentSlot = 0;
    public int coolDown = 5;
    public List<ItemStack> stacksLeftToSatisfy = new ArrayList<>();

    public SortModeFullMatchBase(int id, String unlocalizedName, SortModeType type) {
        super(id, unlocalizedName, type);
    }

    /**
     * @return the non empty stacks of the given compartment.
     */
    protected static List<ItemStack> getCompartmentStacks(ResourceHandler<ItemResource> compartment) {
        return ItemHandlers.stream(compartment).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    protected ItemStack handleAcceptedTraveller(NetworkTileSortingMachineBase sortingMachine,
                                                WorldNetworkTraveller traveller, ItemStack travellerStack,
                                                Optional<ItemStack> matchingStack) {
        if (matchingStack.isPresent()) {
            ItemStack toInsert = travellerStack.copyWithCount(Math.min(travellerStack.getCount(), matchingStack.get().getCount()));
            ItemStack leftover = sortingMachine.getBuffer().insertItem(toInsert, false);
            int remaining = travellerStack.getCount() - toInsert.getCount() + leftover.getCount();
            matchingStack.get().shrink(toInsert.getCount() - leftover.getCount());
            stacksLeftToSatisfy.removeIf(ItemStack::isEmpty);
            if (stacksLeftToSatisfy.isEmpty())
                sortingMachine.getPullMode().pause();

            return remaining > 0 ? travellerStack.copyWithCount(remaining) : ItemStack.EMPTY;
        } else if (!sortingMachine.getDefaultRoute().isBlocked()) {
            return defaultRouteStack(sortingMachine, traveller, travellerStack);
        }
        return null;
    }

    protected void genStacksToSatisfy(AdvancedItemStackHandler buffer, List<ResourceHandler<ItemResource>> compartmentHandlers) {
        if (stacksLeftToSatisfy.isEmpty()) {
            stacksLeftToSatisfy = getCompartmentStacks(compartmentHandlers.get(selectorPosition));

            // Don't satisfy things in the buffer. Duh.
            removeSatisfied(stacksLeftToSatisfy, buffer);
        }
    }

    protected static void removeSatisfied(List<ItemStack> stacksToSatisfy, AdvancedItemStackHandler buffer) {
        for (int i = 0; i < buffer.getSlots(); i++) {
            ItemStack bufferStack = buffer.getStackInSlot(i).copy();
            for (ItemStack stackToSatisfy : stacksToSatisfy) {
                if (bufferStack.isEmpty())
                    break;

                if (ItemHandlers.isItemEqual(stackToSatisfy, bufferStack)) {
                    int satisfied = Math.min(stackToSatisfy.getCount(), bufferStack.getCount());
                    stackToSatisfy.shrink(satisfied);
                    bufferStack.shrink(satisfied);
                }
            }
        }
        stacksToSatisfy.removeIf(ItemStack::isEmpty);
    }

    /**
     * @return true if any of the stacks left to satisfy can't be gathered.
     */
    protected boolean gatherRequiredStacks(TileSortingMachine sortingMachine, List<SlotData> stacksToPush) {
        AdvancedItemStackHandler buffer = sortingMachine.getBufferData().getHandler();
        Map<SlotData, ItemStack> slotsToExtract = new LinkedHashMap<>();
        for (ItemStack stackToSatisfy : stacksLeftToSatisfy) {
            Optional<SlotData> matchingSlotData = stacksToPush.stream()
                    .filter(slotData -> slotData.isItemEqual(stackToSatisfy)).findFirst();

            if (matchingSlotData.isPresent() && buffer.canInsertItem(matchingSlotData.get().getStack())) {
                slotsToExtract.put(matchingSlotData.get(), stackToSatisfy);
                continue;
            }

            return true;
        }

        for (Map.Entry<SlotData, ItemStack> slotCountEntry : slotsToExtract.entrySet()) {
            SlotData slotData = slotCountEntry.getKey();
            ItemStack satisfyStack = slotCountEntry.getValue();
            ItemStack extracted = slotData.extract(Math.min(satisfyStack.getCount(), slotData.getCount()), false);
            int extractedCount = extracted.getCount();
            ItemStack remaining = buffer.insertItem(extracted, false);
            satisfyStack.shrink(extractedCount - remaining.getCount());
            if (!remaining.isEmpty()) {
                remaining = ItemHandlers.insert(slotData.itemHandler, slotData.slot, remaining, false);
                if (!remaining.isEmpty())
                    Block.popResource(sortingMachine.getLevel(), sortingMachine.getBlockPos(), remaining);
            }
        }

        stacksLeftToSatisfy.removeIf(ItemStack::isEmpty);
        return false;
    }

    /**
     * Picks the next stack to push out of the buffer for the current compartment.
     *
     * @return the slot and count to push, or null if there's nothing to push.
     */
    protected Selection selectCompartmentSlot(TileSortingMachine sortingMachine,
                                              ResourceHandler<ItemResource> compartmentHandler,
                                              ResourceHandler<ItemResource> pushStackHandler) {
        ItemStack selectedCompartmentStack = ItemStack.EMPTY;
        for (int slot = compartmentSlot; slot < compartmentHandler.size(); slot++) {
            selectedCompartmentStack = ItemHandlers.getStack(compartmentHandler, slot);
            if (!selectedCompartmentStack.isEmpty()) {
                compartmentSlot = slot;
                break;
            }
        }

        if (selectedCompartmentStack.isEmpty()) {
            compartmentSlot = 0;
            sortingMachine.getPullMode().unpause();
            return null;
        }

        for (int slot = 0; slot < pushStackHandler.size(); slot++) {
            ItemStack stackInSlot = ItemHandlers.getStack(pushStackHandler, slot);
            if (ItemHandlers.isItemEqual(selectedCompartmentStack, stackInSlot)
                    && selectedCompartmentStack.getCount() <= stackInSlot.getCount()) {
                compartmentSlot++;
                return new Selection(new SlotData(pushStackHandler, slot), selectedCompartmentStack.getCount());
            }
        }

        return null;
    }

    @Override
    public int selectorPosition(TileSortingMachine sortingMachine) {
        return selectorPosition;
    }

    @Override
    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("selectorPosition", selectorPosition);
        tag.putInt("compartmentSlot", compartmentSlot);
        tag.putInt("cooldown", coolDown);

        ListTag stacks = new ListTag();
        for (ItemStack stack : stacksLeftToSatisfy) {
            if (stack.isEmpty())
                continue;
            CompoundTag stackTag = new CompoundTag();
            WorldNetworkTraveller.setStack(stackTag, stack, registries);
            stacks.add(stackTag);
        }
        tag.put("stacksLeftToSatisfy", stacks);
    }

    @Override
    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        selectorPosition = tag.getIntOr("selectorPosition", selectorPosition);
        compartmentSlot = tag.getIntOr("compartmentSlot", 0);
        coolDown = tag.getIntOr("cooldown", coolDown);

        stacksLeftToSatisfy = new ArrayList<>();
        ListTag stacks = tag.getListOrEmpty("stacksLeftToSatisfy");
        for (int i = 0; i < stacks.size(); i++) {
            stacksLeftToSatisfy.add(WorldNetworkTraveller.getStack(stacks.getCompoundOrEmpty(i), registries));
        }
    }

    protected record Selection(SlotData slot, int count) {
    }
}