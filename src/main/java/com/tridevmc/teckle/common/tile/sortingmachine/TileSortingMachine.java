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

package com.tridevmc.teckle.common.tile.sortingmachine;

import com.tridevmc.teckle.api.capabilities.CapabilityWorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.container.ContainerSortingMachine;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.TileLitNetworkMember;
import com.tridevmc.teckle.common.tile.inv.SlotData;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.*;

public class TileSortingMachine extends TileLitNetworkMember implements MenuProvider {

    private AdvancedStackHandlerEntry bufferData, filterData;
    private UUID bufferID, filterID;
    public DefaultRoute defaultRoute = DefaultRoute.NONE;

    public DyeColor[] colours = new DyeColor[8];

    private NetworkTileSortingMachineOutput outputTile;
    private NetworkTileSortingMachineInput inputTile;

    public TileSortingMachine(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileSortingMachine.get(), pos, state);
    }

    public AdvancedStackHandlerEntry getBufferData() {
        if (bufferData == null) {
            bufferData = getPoolEntry(bufferID, 32);
            bufferID = bufferData.getId();
        }
        return bufferData;
    }

    public AdvancedStackHandlerEntry getFilterData() {
        if (filterData == null) {
            filterData = getPoolEntry(filterID, 48);
            filterID = filterData.getId();
        }
        return filterData;
    }

    public NetworkTileSortingMachineOutput getOutputTile() {
        if (outputTile == null && level != null) {
            outputTile = new NetworkTileSortingMachineOutput(level, worldPosition, getFacing());
            link();
        }
        return outputTile;
    }

    public NetworkTileSortingMachineInput getInputTile() {
        if (inputTile == null && level != null) {
            inputTile = new NetworkTileSortingMachineInput(level, worldPosition, getFacing().getOpposite());
            link();
        }
        return inputTile;
    }

    private void link() {
        for (NetworkTileSortingMachineBase tile : new NetworkTileSortingMachineBase[]{inputTile, outputTile}) {
            if (tile == null)
                continue;
            tile.bufferData = getBufferData();
            tile.filterData = getFilterData();
        }
        if (inputTile != null && outputTile != null) {
            inputTile.setOtherTile(outputTile);
            outputTile.setOtherTile(inputTile);
        }
    }

    @Override
    protected List<WorldNetworkTile> getNetworkTiles() {
        return List.of(getInputTile(), getOutputTile());
    }

    @Override
    protected boolean adoptNetworkTile(WorldNetworkTile tile) {
        if (tile instanceof NetworkTileSortingMachineInput input) {
            inputTile = input;
        } else if (tile instanceof NetworkTileSortingMachineOutput output) {
            outputTile = output;
        } else {
            return false;
        }
        link();
        return true;
    }

    @Override
    @Nullable
    public WorldNetworkTile getNetworkTile(@Nullable Direction side) {
        if (side == null)
            return null;
        if (side == getFacing())
            return getOutputTile();
        if (side == getFacing().getOpposite())
            return getInputTile();
        return null;
    }

    @Override
    public void tick() {
        super.tick();

        if (getOutputTile().getNode() == null)
            return;

        if (!getReturnedTravellers().isEmpty()) {
            retryReturnedTraveller();
            return;
        }

        if (getSource() != null)
            getPullMode().onTick(this);

        getSortMode().onTick(this);
    }

    private void retryReturnedTraveller() {
        WorldNetworkTraveller traveller = getReturnedTravellers().get(0);
        BlockPos outputPos = worldPosition.relative(getFacing());
        if (!CapabilityWorldNetworkTile.isPositionNetworkTile(level, outputPos, getFacing().getOpposite()))
            return;

        ItemStack stackToInsert = WorldNetworkTraveller.getStack(traveller.data, level.registryAccess());
        ItemStack result = getNetworkAssistant(ItemStack.class).insertData((WorldNetworkEntryPoint) getOutputTile().getNode(),
                outputPos, stackToInsert.copy(), WorldNetworkTraveller.getExtraData(traveller.data), false, false);

        if (result.isEmpty()) {
            getReturnedTravellers().remove(0);
        } else {
            WorldNetworkTraveller.setStack(traveller.data, result, level.registryAccess());
        }

        if (result.getCount() != stackToInsert.getCount()) {
            setTriggered();
        }
    }

    @Nullable
    public ResourceHandler<ItemResource> getSource() {
        return ItemHandlers.get(level, worldPosition.relative(getFacing().getOpposite()), getFacing());
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.getValue(BlockStateProperties.FACING);
    }

    public ItemStack addToNetwork(ResourceHandler<ItemResource> source, int slot, int quantity, Map<String, Tag> additionalData) {
        ItemStack remaining = ItemHandlers.extract(source, slot, quantity, false);
        IWorldNetworkAssistant<ItemStack> networkAssistant = getNetworkAssistant(ItemStack.class);
        remaining = networkAssistant.insertData((WorldNetworkEntryPoint) getOutputTile().getNode(), worldPosition.relative(getFacing()), remaining, additionalData, false, false);
        if (!remaining.isEmpty()) {
            if (remaining.getCount() != quantity) {
                setTriggered();
            }

            for (int i = 0; i < getBufferData().getHandler().getSlots() && !remaining.isEmpty(); i++) {
                remaining = getBufferData().getHandler().insertItem(i, remaining, false);
            }

            if (!remaining.isEmpty()) {
                Block.popResource(level, worldPosition, remaining);
            }
        } else {
            setTriggered();
        }

        return remaining;
    }

    /**
     * Get a list of stacks that can be sorted from the source.
     *
     * @param skipBuffer skip checking the buffer data
     * @return the list of all itemstacks available for sorting.
     */
    public List<SlotData> getStacksToPush(boolean skipBuffer) {
        List<SlotData> stacks = new ArrayList<>();
        ResourceHandler<ItemResource> handler = getBufferData().getHandler();

        if (skipBuffer || getBufferData().getHandler().stream().allMatch(ItemStack::isEmpty)) {
            handler = getSource();
        }

        if (handler != null) {
            for (int i = 0; i < handler.size(); i++) {
                stacks.add(new SlotData(handler, i));
            }
        }

        return stacks;
    }

    public PullMode getPullMode() {
        return getOutputTile().getPullMode();
    }

    public void setPullMode(PullMode pullMode) {
        this.getOutputTile().setPullMode(pullMode);
        setChanged();
    }

    public SortMode getSortMode() {
        return getOutputTile().getSortMode();
    }

    public void setSortMode(SortMode sortMode) {
        this.getOutputTile().setSortMode(sortMode);
        setChanged();

        if (this.getPullMode().isPaused()) {
            this.getPullMode().unpause();
        }
    }

    public List<WorldNetworkTraveller> getReturnedTravellers() {
        return getOutputTile().returnedTravellers;
    }

    public List<ResourceHandler<ItemResource>> getCompartmentHandlers() {
        List<ResourceHandler<ItemResource>> handlers = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            handlers.add(getFilterData().getHandler().subHandler(i * 6, 6));
        }

        return handlers;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerSortingMachine(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        List<WorldNetworkTraveller> returned = List.copyOf(getReturnedTravellers());
        super.preRemoveSideEffects(pos, state);

        returned.forEach(traveller -> {
            ItemStack stack = WorldNetworkTraveller.getStack(traveller.data, level.registryAccess());
            if (!stack.isEmpty())
                Block.popResource(level, pos, stack);
        });
        removePoolEntry(getFilterData());
        removePoolEntry(getBufferData());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.defaultRoute = DefaultRoute.byMetadata(input.getIntOr("defaultRoute", DefaultRoute.NONE.getMetadata()));
        int[] savedColours = input.getIntArray("colours").orElse(new int[0]);
        for (int i = 0; i < colours.length; i++) {
            this.colours[i] = i < savedColours.length && savedColours[i] > -1 ? DyeColor.byId(savedColours[i]) : null;
        }
        this.bufferID = input.read("buffer", UUIDUtil.CODEC).orElse(this.bufferID);
        this.filterID = input.read("filter", UUIDUtil.CODEC).orElse(this.filterID);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("defaultRoute", this.defaultRoute.getMetadata());
        output.putIntArray("colours", Arrays.stream(this.colours).mapToInt(c -> c == null ? -1 : c.getId()).toArray());
        if (bufferID != null)
            output.store("buffer", UUIDUtil.CODEC, bufferID);
        if (filterID != null)
            output.store("filter", UUIDUtil.CODEC, filterID);
    }

    public enum DefaultRoute {
        WHITE("white", DyeColor.WHITE),
        ORANGE("orange", DyeColor.ORANGE),
        MAGENTA("magenta", DyeColor.MAGENTA),
        LIGHT_BLUE("light_blue", DyeColor.LIGHT_BLUE),
        YELLOW("yellow", DyeColor.YELLOW),
        LIME("lime", DyeColor.LIME),
        PINK("pink", DyeColor.PINK),
        GRAY("gray", DyeColor.GRAY),
        LIGHT_GRAY("light_gray", DyeColor.LIGHT_GRAY),
        CYAN("cyan", DyeColor.CYAN),
        PURPLE("purple", DyeColor.PURPLE),
        BLUE("blue", DyeColor.BLUE),
        BROWN("brown", DyeColor.BROWN),
        GREEN("green", DyeColor.GREEN),
        RED("red", DyeColor.RED),
        BLACK("black", DyeColor.BLACK),
        NONE("none", null),
        BLOCKED("blocked", null);

        private final String name;
        private final DyeColor colour;

        DefaultRoute(String name, DyeColor colour) {
            this.name = name;
            this.colour = colour;
        }

        public static DefaultRoute byMetadata(int meta) {
            if (meta < 0 || meta >= values().length) {
                meta = 0;
            }

            return values()[meta];
        }

        public int getMetadata() {
            return this.ordinal();
        }

        public String getName() {
            return "defaultroute." + this.name;
        }

        public DyeColor getColour() {
            return colour;
        }

        public boolean isBlocked() {
            return this == BLOCKED;
        }

        public boolean isColoured() {
            return this != BLOCKED && this != NONE;
        }
    }
}