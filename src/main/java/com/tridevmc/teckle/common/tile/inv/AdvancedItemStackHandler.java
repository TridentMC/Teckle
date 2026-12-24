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

package com.tridevmc.teckle.common.tile.inv;

import com.tridevmc.teckle.common.helper.ItemHandlers;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

import java.util.function.BiPredicate;
import java.util.stream.Stream;

public class AdvancedItemStackHandler extends ItemStacksResourceHandler {

    public BiPredicate<Integer, ItemStack> insertCheck = (integer, stack) -> true;
    public IContentChangeListener changeListener = slot -> {/*NOOP*/};
    public ISlotLimit slotLimit = slot -> 64;

    public AdvancedItemStackHandler(int size) {
        super(size);
    }

    /**
     * Resets this handler to default settings, also clears all stacks.
     *
     * @param size the new size.
     * @return this handler.
     */
    public AdvancedItemStackHandler reset(int size) {
        this.setStacks(NonNullList.withSize(size, ItemStack.EMPTY));
        this.changeListener = slot -> {/*NOOP*/};
        this.slotLimit = slot -> 64;
        this.insertCheck = (integer, stack) -> true;
        return this;
    }

    public AdvancedItemStackHandler withChangeListener(IContentChangeListener changeListener) {
        this.changeListener = changeListener;
        return this;
    }

    public AdvancedItemStackHandler withInsertCheck(BiPredicate<Integer, ItemStack> canPutInSlot) {
        this.insertCheck = canPutInSlot;
        return this;
    }

    public AdvancedItemStackHandler withSlotLimit(ISlotLimit slotLimit) {
        this.slotLimit = slotLimit;
        return this;
    }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return this.insertCheck.test(index, resource.toStack());
    }

    @Override
    protected int getCapacity(int index, ItemResource resource) {
        int limit = this.slotLimit.slotLimit(index);
        return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
    }

    @Override
    protected void onContentsChanged(int index, ItemStack previousContents) {
        this.changeListener.onContentChange(index);
    }

    public int getSlots() {
        return this.size();
    }

    /**
     * Get the actual stack in the slot and not a copy, call setStackInSlot if you change it.
     */
    public ItemStack getStackInSlot(int slot) {
        return this.stacks.get(slot);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        this.set(slot, ItemResource.of(stack), stack.getCount());
    }

    public int getSlotLimit(int slot) {
        return this.slotLimit.slotLimit(slot);
    }

    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return ItemHandlers.insert(this, slot, stack, simulate);
    }

    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemHandlers.extract(this, slot, amount, simulate);
    }

    public boolean canInsertItem(ItemStack stack) {
        for (int i = 0; i < this.getSlots(); i++) {
            if (this.insertItem(i, stack, true).isEmpty())
                return true;
        }
        return false;
    }

    /**
     * Attempt to insert all of the items provided and no less, if it's unable to fit everything the original stack will be returned.
     * <p>
     * Parameters are the same as normal insertItem.
     */
    public ItemStack insertItem(ItemStack stack, boolean simulate) {
        ItemStack remaining = ItemHandlers.insert(this, stack, true);
        if (remaining.isEmpty() && !simulate) {
            remaining = ItemHandlers.insert(this, stack, false);
        }

        return remaining;
    }

    public ResourceHandler<ItemResource> subHandler(int startSlot, int size) {
        return RangedResourceHandler.of(this, startSlot, startSlot + size);
    }

    public Stream<ItemStack> stream() {
        return this.stacks.stream();
    }

    public NonNullList<ItemStack> getStacks() {
        return this.stacks;
    }

    public AdvancedItemStackHandler copy() {
        AdvancedItemStackHandler advancedItemStackHandler = new AdvancedItemStackHandler(this.getSlots());
        for (int i = 0; i < this.getSlots(); i++) {
            advancedItemStackHandler.setStackInSlot(i, this.getStackInSlot(i).copy());
        }

        return advancedItemStackHandler;
    }

    public interface IContentChangeListener {
        void onContentChange(int slot);
    }

    public interface ISlotLimit {
        int slotLimit(int slot);
    }
}