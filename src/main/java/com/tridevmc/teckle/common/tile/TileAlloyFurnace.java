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
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.block.BlockAlloyFurnace;
import com.tridevmc.teckle.common.container.ContainerAlloyFurnace;
import com.tridevmc.teckle.common.crafting.AlloyInput;
import com.tridevmc.teckle.common.crafting.AlloyRecipes;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TileAlloyFurnace extends BlockEntity implements MenuProvider, ITickingTile {

    public static final int INPUT_SLOTS = 9;
    public static final int FUEL_SLOT = 9;
    public static final int OUTPUT_SLOT = 10;
    public static final int COOK_TIME = 200;

    public int fuelBurnTime, currentFuelWorth, cookTime;

    // What's currently being smelted, its ingredients have already been taken.
    private ItemStack smelting = ItemStack.EMPTY;

    private final AdvancedItemStackHandler itemStackHandler = new AdvancedItemStackHandler(11)
            .withInsertCheck(this::canPutInSlot)
            .withChangeListener(slot -> setChanged());

    private final ResourceHandler<ItemResource> topInputHandler = itemStackHandler.subHandler(0, INPUT_SLOTS),
            sideHandler = itemStackHandler.subHandler(FUEL_SLOT, 1),
            bottomHandler = itemStackHandler.subHandler(OUTPUT_SLOT, 1);

    public TileAlloyFurnace(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileAlloyFurnace.get(), pos, state);
    }

    private boolean canPutInSlot(int slot, ItemStack stack) {
        if (slot == FUEL_SLOT)
            return stack.has(DataComponents.COOKING_FUEL);

        // Only the furnace itself puts things in the output slot.
        return slot != OUTPUT_SLOT;
    }

    public AdvancedItemStackHandler getItemHandler() {
        return itemStackHandler;
    }

    public ResourceHandler<ItemResource> getItemHandler(Direction side) {
        return switch (side) {
            case UP -> topInputHandler;
            case DOWN -> bottomHandler;
            default -> sideHandler;
        };
    }

    @Override
    public void tick() {
        if (!(level instanceof ServerLevel serverLevel))
            return;

        checkFuel(serverLevel);
        checkCookStatus(serverLevel);
    }

    private AlloyInput getInput() {
        List<ItemStack> inputs = IntStream.range(0, INPUT_SLOTS)
                .mapToObj(itemStackHandler::getStackInSlot)
                .collect(Collectors.toList());
        return new AlloyInput(inputs);
    }

    private void checkFuel(ServerLevel level) {
        if (fuelBurnTime <= 0) {
            boolean lit = false;
            ItemStack fuel = itemStackHandler.getStackInSlot(FUEL_SLOT);
            if (!fuel.isEmpty() && (!smelting.isEmpty() || AlloyRecipes.find(level, getInput()).isPresent())) {
                int fuelValue = getBurnDuration(level, fuel);
                if (fuelValue > 0) {
                    fuelBurnTime = fuelValue;
                    currentFuelWorth = fuelValue;
                    consumeFuel(fuel);
                    lit = true;
                }
            }
            setLit(lit);
        }

        if (fuelBurnTime > 0) {
            fuelBurnTime--;
            setChanged();
        }
    }

    private int getBurnDuration(ServerLevel level, ItemStack fuel) {
        LootContext context = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                .withParameter(LootContextParams.CONTAINER, new SimpleContainer(fuel.copy()))
                .create(LootContextParamSets.CONTAINER_PROCESS))
                .create(Optional.empty());
        return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
    }

    private void consumeFuel(ItemStack fuel) {
        ItemStackTemplate remainder = fuel.getCraftingRemainder();
        ItemStack left = fuel.copyWithCount(fuel.getCount() - 1);
        if (remainder != null) {
            if (left.isEmpty()) {
                left = remainder.create();
            } else {
                Block.popResource(level, worldPosition, remainder.create());
            }
        }
        itemStackHandler.setStackInSlot(FUEL_SLOT, left);
    }

    private void checkCookStatus(ServerLevel level) {
        if (fuelBurnTime <= 0)
            return;

        if (!smelting.isEmpty()) {
            if (cookTime > 0)
                cookTime--;

            // Waits here if the output slot has no room.
            if (cookTime <= 0 && canFitOutput(smelting)) {
                ItemStack output = itemStackHandler.getStackInSlot(OUTPUT_SLOT);
                itemStackHandler.setStackInSlot(OUTPUT_SLOT, smelting.copyWithCount(output.getCount() + smelting.getCount()));
                smelting = ItemStack.EMPTY;
            }
            setChanged();
            return;
        }

        AlloyRecipes.find(level, getInput())
                .filter(match -> canFitOutput(match.result()))
                .ifPresent(match -> {
                    for (int slot = 0; slot < INPUT_SLOTS; slot++) {
                        if (match.consumed()[slot] > 0)
                            itemStackHandler.extractItem(slot, match.consumed()[slot], false);
                    }
                    smelting = match.result().copy();
                    cookTime = COOK_TIME;
                    setChanged();
                });
    }

    private boolean canFitOutput(ItemStack result) {
        ItemStack output = itemStackHandler.getStackInSlot(OUTPUT_SLOT);
        return output.isEmpty() || (ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize());
    }

    private void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (state.getValue(BlockAlloyFurnace.LIT) != lit) {
            level.setBlockAndUpdate(worldPosition, state.setValue(BlockAlloyFurnace.LIT, lit));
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
        return new ContainerAlloyFurnace(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        itemStackHandler.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> Block.popResource(level, pos, stack.copy()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        itemStackHandler.deserialize(input.childOrEmpty("items"));
        fuelBurnTime = input.getIntOr("fuelBurnTime", 0);
        currentFuelWorth = input.getIntOr("currentFuelWorth", 0);
        cookTime = input.getIntOr("cookTime", 0);
        smelting = input.read("smelting", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        itemStackHandler.serialize(output.child("items"));
        output.putInt("fuelBurnTime", fuelBurnTime);
        output.putInt("currentFuelWorth", currentFuelWorth);
        output.putInt("cookTime", cookTime);
        output.store("smelting", ItemStack.OPTIONAL_CODEC, smelting);
    }
}