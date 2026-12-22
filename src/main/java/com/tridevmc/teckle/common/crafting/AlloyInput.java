package com.tridevmc.teckle.common.crafting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/**
 * The contents of an alloy furnace's input slots.
 */
public record AlloyInput(List<ItemStack> stacks) implements RecipeInput {

    @Override
    public ItemStack getItem(int index) {
        return stacks.get(index);
    }

    @Override
    public int size() {
        return stacks.size();
    }
}