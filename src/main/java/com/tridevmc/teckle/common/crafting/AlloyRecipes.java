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

package com.tridevmc.teckle.common.crafting;

import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import java.util.Optional;

public final class AlloyRecipes {

    private AlloyRecipes() {
    }

    /**
     * Finds what an alloy furnace can make from the given input, alloying recipes take priority over furnace recipes.
     */
    public static Optional<Match> find(ServerLevel level, AlloyInput input) {
        if (input.isEmpty())
            return Optional.empty();

        Optional<Match> alloy = level.recipeAccess().getRecipeFor(TeckleObjects.alloyingType.get(), input, level)
                .map(holder -> new Match(holder.value().assemble(input), holder.value().getConsumption(input)));

        if (alloy.isPresent() || !TeckleMod.CONFIG.importFurnaceRecipes)
            return alloy;

        return findSmelting(level, input);
    }

    /**
     * Furnace recipes only work with a single occupied slot.
     */
    private static Optional<Match> findSmelting(ServerLevel level, AlloyInput input) {
        int occupiedSlot = -1;
        for (int slot = 0; slot < input.size(); slot++) {
            if (input.getItem(slot).isEmpty())
                continue;
            if (occupiedSlot != -1)
                return Optional.empty();
            occupiedSlot = slot;
        }

        int[] consumed = new int[input.size()];
        consumed[occupiedSlot] = 1;
        SingleRecipeInput smeltingInput = new SingleRecipeInput(input.getItem(occupiedSlot));
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, smeltingInput, level)
                .map(holder -> new Match(holder.value().assemble(smeltingInput), consumed));
    }

    public record Match(ItemStack result, int[] consumed) {
    }
}