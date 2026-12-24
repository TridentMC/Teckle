package com.tridevmc.teckle.common.helper;

import com.tridevmc.teckle.common.TeckleMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nullable;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Contains some helper methods for item handlers, so we can still simulate without dealing with transactions.
 */
public final class ItemHandlers {

    private ItemHandlers() {
    }

    public static boolean isItemHandler(Level level, BlockPos pos, @Nullable Direction face) {
        return get(level, pos, face) != null;
    }

    @Nullable
    public static ResourceHandler<ItemResource> get(Level level, BlockPos pos, @Nullable Direction face) {
        return level.getCapability(Capabilities.Item.BLOCK, pos, face);
    }

    @Nullable
    public static ResourceHandler<ItemResource> getTarget(Level level, BlockPos pos, @Nullable Direction face) {
        return TeckleMod.CONFIG.loadTargetChunks || level.isLoaded(pos) ? get(level, pos, face) : null;
    }

    public static boolean isItemEqual(ItemStack a, ItemStack b) {
        return !a.isEmpty() && ItemStack.isSameItem(a, b) && a.getDamageValue() == b.getDamageValue();
    }

    public static ItemStack getStack(ResourceHandler<ItemResource> handler, int slot) {
        return handler.getResource(slot).toStack(handler.getAmountAsInt(slot));
    }

    public static Stream<ItemStack> stream(ResourceHandler<ItemResource> handler) {
        return IntStream.range(0, handler.size()).mapToObj(slot -> getStack(handler, slot));
    }

    public static ItemStack insert(ResourceHandler<ItemResource> handler, int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;

        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = handler.insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
            if (!simulate)
                transaction.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    /**
     * @return the remaining stack that didn't fit.
     */
    public static ItemStack insert(ResourceHandler<ItemResource> handler, ItemStack stack, boolean simulate) {
        if (stack.isEmpty())
            return ItemStack.EMPTY;

        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = 0;
            for (int slot = 0; slot < handler.size() && inserted < stack.getCount(); slot++) {
                inserted += handler.insert(slot, ItemResource.of(stack), stack.getCount() - inserted, transaction);
            }
            if (!simulate)
                transaction.commit();
            return stack.copyWithCount(stack.getCount() - inserted);
        }
    }

    public static ItemStack extract(ResourceHandler<ItemResource> handler, int slot, int amount, boolean simulate) {
        ItemResource resource = handler.getResource(slot);
        if (resource.isEmpty() || amount <= 0)
            return ItemStack.EMPTY;

        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = handler.extract(slot, resource, Math.min(amount, resource.getMaxStackSize()), transaction);
            if (!simulate)
                transaction.commit();
            return resource.toStack(extracted);
        }
    }
}