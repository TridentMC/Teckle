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

package com.tridevmc.teckle.common.tile;

import com.tridevmc.teckle.common.tile.base.ITickingTile;
import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.container.ContainerFabricator;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TileFabricator extends BlockEntity implements MenuProvider, ITickingTile {

    private final AdvancedItemStackHandler stackHandler = new AdvancedItemStackHandler(9)
            .withChangeListener(slot -> setChanged());
    private final AdvancedItemStackHandler craftingGrid = new AdvancedItemStackHandler(9)
            .withChangeListener(slot -> setChanged());

    private final SimpleContainer templates = new SimpleContainer(9) {
        @Override
        public void setChanged() {
            super.setChanged();
            TileFabricator.this.setChanged();
        }
    };

    private final RecipeManager.CachedCheck<CraftingInput, CraftingRecipe> templateRecipe =
            RecipeManager.createCheck(RecipeType.CRAFTING);
    // Only used on the client, recipes are only on the server.
    private ItemStack clientResult = ItemStack.EMPTY;
    private int cooldown = 5;

    public TileFabricator(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileFabricator.get(), pos, state);
    }

    public AdvancedItemStackHandler getStackHandler() {
        return stackHandler;
    }

    public AdvancedItemStackHandler getCraftingGrid() {
        return craftingGrid;
    }

    public SimpleContainer getTemplates() {
        return templates;
    }

    public void setTemplateSlot(int index, ItemStack stack) {
        templates.setItem(index, stack);
    }

    public void setTemplates(List<ItemStack> stacks, ItemStack result) {
        for (int i = 0; i < stacks.size(); i++)
            templates.setItem(i, stacks.get(i));
        clientResult = result;
    }

    public ItemStack getClientResult() {
        return clientResult;
    }

    public ItemStack getTemplateResult(ServerLevel level) {
        CraftingInput templateInput = CraftingInput.of(3, 3, templates.getItems());
        return findTemplateRecipe(level, templateInput)
                .map(holder -> holder.value().assemble(templateInput))
                .orElse(ItemStack.EMPTY);
    }

    private Optional<RecipeHolder<CraftingRecipe>> findTemplateRecipe(ServerLevel level, CraftingInput templateInput) {
        if (templateInput.isEmpty())
            return Optional.empty();

        return templateRecipe.getRecipeFor(templateInput, level);
    }

    @Override
    public void tick() {
        if (cooldown <= 0) {
            pullFromNeighbours();
            craft((ServerLevel) level);
            cooldown = TeckleMod.CONFIG.fabricatorCooldown;
        }

        cooldown--;
    }

    /**
     * Attempts to craft items from the template.
     */
    public void craft(ServerLevel level) {
        Optional<RecipeHolder<CraftingRecipe>> recipe = findTemplateRecipe(level, CraftingInput.of(3, 3, templates.getItems()));
        if (recipe.isEmpty())
            return;

        List<ItemStack> gridStacks = IntStream.range(0, 9).mapToObj(craftingGrid::getStackInSlot).collect(Collectors.toList());
        CraftingInput.Positioned positioned = CraftingInput.ofPositioned(3, 3, gridStacks);
        CraftingInput input = positioned.input();
        if (!recipe.get().value().matches(input, level))
            return;

        ItemStack result = recipe.get().value().assemble(input);
        if (result.isEmpty())
            return;

        for (int i = 0; i < stackHandler.getSlots(); i++) {
            if (stackHandler.insertItem(i, result, true).isEmpty()) {
                List<ItemStack> remainingItems = recipe.get().value().getRemainingItems(input);
                consumeIngredients(positioned, remainingItems);
                stackHandler.insertItem(i, result, false);
                return;
            }
        }
    }

    private void consumeIngredients(CraftingInput.Positioned positioned, List<ItemStack> remainingItems) {
        for (int slot = 0; slot < 9; slot++) {
            if (!craftingGrid.getStackInSlot(slot).isEmpty())
                craftingGrid.setStackInSlot(slot, craftingGrid.getStackInSlot(slot).copyWithCount(craftingGrid.getStackInSlot(slot).getCount() - 1));
        }

        int width = positioned.input().width();
        for (int i = 0; i < remainingItems.size(); i++) {
            ItemStack remaining = remainingItems.get(i).copy();
            if (remaining.isEmpty())
                continue;

            // Put leftovers back in the grid if the template needs them, otherwise output them.
            int slot = positioned.left() + i % width + (positioned.top() + i / width) * 3;
            if (ItemStack.isSameItemSameComponents(remaining, templates.getItem(slot)))
                remaining = craftingGrid.insertItem(slot, remaining, false);
            if (!remaining.isEmpty())
                remaining = ItemHandlers.insert(stackHandler, remaining, false);
            if (!remaining.isEmpty())
                Block.popResource(level, worldPosition, remaining);
        }
    }

    /**
     * Pulls items matching the template grid from neighbours.
     */
    public void pullFromNeighbours() {
        for (Direction facing : Direction.values()) {
            ResourceHandler<ItemResource> source = ItemHandlers.get(level, worldPosition.relative(facing), facing.getOpposite());
            if (source == null)
                continue;

            for (int i = 0; i < craftingGrid.getSlots(); i++) {
                ItemStack templateStack = templates.getItem(i);
                ItemStack craftingStack = craftingGrid.getStackInSlot(i);
                if (templateStack.isEmpty() || (!craftingStack.isEmpty() && craftingStack.getCount() >= craftingStack.getMaxStackSize()))
                    continue;

                for (int slot = 0; slot < source.size(); slot++) {
                    ItemStack stackInSlot = ItemHandlers.getStack(source, slot);
                    if (!ItemStack.isSameItemSameComponents(stackInSlot, templateStack))
                        continue;

                    ItemStack extracted = ItemHandlers.extract(source, slot, 1, false);
                    if (!extracted.isEmpty()) {
                        ItemStack remaining = craftingGrid.insertItem(i, extracted, false);
                        if (!remaining.isEmpty())
                            Block.popResource(level, worldPosition, remaining);
                        break;
                    }
                }
            }
        }
    }

    public boolean isUsableByPlayer(Player player) {
        return level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerFabricator(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        for (AdvancedItemStackHandler handler : List.of(craftingGrid, stackHandler)) {
            handler.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> Block.popResource(level, pos, stack.copy()));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        craftingGrid.deserialize(input.childOrEmpty("craftingSupplies"));
        stackHandler.deserialize(input.childOrEmpty("stacks"));
        templates.getItems().clear();
        ContainerHelper.loadAllItems(input.childOrEmpty("templates"), templates.getItems());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        craftingGrid.serialize(output.child("craftingSupplies"));
        stackHandler.serialize(output.child("stacks"));
        ContainerHelper.saveAllItems(output.child("templates"), templates.getItems());
    }
}