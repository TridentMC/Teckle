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

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tridevmc.teckle.common.TeckleObjects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Shapeless recipe that considers item stack size.
 */
public class AlloyRecipe implements Recipe<AlloyInput> {

    public static final MapCodec<AlloyRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SizedIngredient.NESTED_CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(r -> r.ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result)
    ).apply(i, AlloyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AlloyRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), r -> r.ingredients,
            ItemStackTemplate.STREAM_CODEC, r -> r.result,
            AlloyRecipe::new);

    private final List<SizedIngredient> ingredients;
    private final ItemStackTemplate result;

    public AlloyRecipe(List<SizedIngredient> ingredients, ItemStackTemplate result) {
        this.ingredients = ingredients;
        this.result = result;
    }

    /**
     * @return the amount to take from each slot, null if the recipe doesn't match.
     */
    @Nullable
    public int[] getConsumption(AlloyInput input) {
        var required = new ArrayList<>(ingredients);
        var consumed = new int[input.size()];
        for (int slot = 0; slot < input.size(); slot++) {
            var stack = input.getItem(slot);
            if (stack.isEmpty())
                continue;

            var match = required.stream().filter(ingredient -> ingredient.test(stack)).findFirst();
            if (match.isEmpty())
                return null; // This item isn't part of the recipe.

            consumed[slot] = match.get().count();
            required.remove(match.get());
        }

        if (!required.isEmpty())
            return null; // Some ingredients are missing.

        return consumed;
    }

    @Override
    public boolean matches(AlloyInput input, Level level) {
        return getConsumption(input) != null;
    }

    @Override
    public ItemStack assemble(AlloyInput input) {
        return result.create();
    }

    @Override
    public boolean isSpecial() {
        // Hide it from the recipe book.
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<AlloyRecipe> getSerializer() {
        return TeckleObjects.alloyingSerializer.get();
    }

    @Override
    public RecipeType<AlloyRecipe> getType() {
        return TeckleObjects.alloyingType.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}