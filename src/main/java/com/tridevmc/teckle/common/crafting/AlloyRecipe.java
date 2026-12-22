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
 * A shapeless recipe for the alloy furnace, every occupied input slot has to satisfy one of the ingredients.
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
     * @return how much to take from each of the given slots, or null if the recipe doesn't match.
     */
    @Nullable
    public int[] getConsumption(AlloyInput input) {
        List<SizedIngredient> required = new ArrayList<>(ingredients);
        int[] consumed = new int[input.size()];
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty())
                continue;

            SizedIngredient match = required.stream().filter(ingredient -> ingredient.test(stack)).findFirst().orElse(null);
            if (match == null)
                return null;

            consumed[slot] = match.count();
            required.remove(match);
        }

        return required.isEmpty() ? consumed : null;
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
        // Keeps it out of the recipe book.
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