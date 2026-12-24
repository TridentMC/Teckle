package com.tridevmc.teckle.common.util;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.item.BlueprintData;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Optional;

public class BlueprintUtil {

    public static void setInventoryOfBlueprint(ItemStack stack, List<ItemStack> inventory, ServerLevel level) {
        if (stack.isEmpty())
            return;

        CraftingInput input = CraftingInput.of(3, 3, inventory);
        Optional<ItemStackTemplate> result = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input))
                .filter(output -> !output.isEmpty())
                .map(ItemStackTemplate::fromNonEmptyStack);

        stack.set(TeckleObjects.blueprintData.get(), new BlueprintData(ItemContainerContents.fromItems(inventory), result));
    }

    public static NonNullList<ItemStack> getListFromBlueprint(ItemStack stack) {
        NonNullList<ItemStack> templates = NonNullList.withSize(9, ItemStack.EMPTY);
        BlueprintData data = stack.get(TeckleObjects.blueprintData.get());
        if (data != null)
            data.ingredients().copyInto(templates);

        return templates;
    }

    public static ItemStack getResultFromBlueprint(ItemStack stack) {
        BlueprintData data = stack.get(TeckleObjects.blueprintData.get());
        return data == null ? ItemStack.EMPTY : data.result().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    public static boolean isBlueprintValid(ItemStack stack) {
        return !stack.isEmpty() && stack.has(TeckleObjects.blueprintData.get());
    }
}