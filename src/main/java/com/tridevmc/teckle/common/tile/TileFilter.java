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

import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.container.ContainerFilter;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileFilter;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileTransposer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

public class TileFilter extends TileTransposer implements MenuProvider {

    public DyeColor colour = null;
    private UUID filterID;
    private AdvancedStackHandlerEntry filterData;

    public TileFilter(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileFilter.get(), pos, state);
    }

    public AdvancedStackHandlerEntry getFilterData() {
        if (filterData == null) {
            filterData = getPoolEntry(filterID, 9);
            filterID = filterData.getId();
        }
        return filterData;
    }

    @Override
    protected NetworkTileTransposer createNetworkTile() {
        return new NetworkTileFilter(level, worldPosition, null);
    }

    @Override
    protected void fillNetworkTile(NetworkTileTransposer tile) {
        super.fillNetworkTile(tile);
        ((NetworkTileFilter) tile).filterData = getFilterData();
    }

    @Override
    protected int getPushCooldown() {
        return TeckleMod.CONFIG.filterCooldown;
    }

    @Override
    protected Map<String, Tag> getTravellerData() {
        return colour == null ? Map.of() : Map.of("colour", IntTag.valueOf(colour.getId()));
    }

    @Override
    protected int getExtractionCount() {
        return 8;
    }

    @Override
    protected ItemStack extractFrom(ResourceHandler<ItemResource> source) {
        boolean filtered = getFilterData().getHandler().stream().anyMatch(stack -> !stack.isEmpty());

        if (!filtered) {
            for (int slot = 0; slot < source.size(); slot++) {
                ItemStack extracted = ItemHandlers.extract(source, slot, 64, false);
                if (!extracted.isEmpty())
                    return extracted;
            }
            return ItemStack.EMPTY;
        }

        for (ItemStack stack : getFilterData().getHandler().getStacks()) {
            if (stack.isEmpty())
                continue;

            int countToExtract = stack.getCount() > 1 ? stack.getCount() : stack.getMaxStackSize();
            for (int slot = 0; slot < source.size(); slot++) {
                ItemStack extractTest = ItemHandlers.extract(source, slot, countToExtract, true);
                if (ItemHandlers.isItemEqual(extractTest, stack)) {
                    return ItemHandlers.extract(source, slot, countToExtract, false);
                }
            }
        }

        return ItemStack.EMPTY;
    }

    public void setColour(@Nullable DyeColor colour) {
        this.colour = colour;
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerFilter(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        removePoolEntry(getFilterData());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.colour = input.getInt("colour").map(DyeColor::byId).orElse(null);
        this.filterID = input.read("filter", UUIDUtil.CODEC).orElse(this.filterID);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (colour != null)
            output.putInt("colour", colour.getId());
        if (filterID != null)
            output.store("filter", UUIDUtil.CODEC, filterID);
    }
}