package com.tridevmc.teckle.common.tile.inv;

import com.tridevmc.teckle.common.helper.ItemHandlers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * A wrapper for items in handlers, reduces the need for use of tuples in a lot of places.
 */
public class SlotData {

    public final ResourceHandler<ItemResource> itemHandler;
    public final int slot;

    public SlotData(ResourceHandler<ItemResource> itemHandler, int slot) {
        this.itemHandler = itemHandler;
        this.slot = slot;
    }

    public ItemStack getStack() {
        return ItemHandlers.getStack(itemHandler, slot);
    }

    public int getCount() {
        return getStack().getCount();
    }

    public boolean isEmpty() {
        return getStack().isEmpty();
    }

    public boolean isItemEqual(ItemStack other) {
        return ItemHandlers.isItemEqual(getStack(), other);
    }

    public boolean canExtractCount(int count) {
        return extract(count, true).getCount() == count;
    }

    public ItemStack extract(int count, boolean simulate) {
        return ItemHandlers.extract(itemHandler, slot, count, simulate);
    }
}