package com.tridevmc.teckle.common.tile.sortingmachine;

import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.*;

public abstract class NetworkTileSortingMachineBase extends WorldNetworkTile {

    public AdvancedStackHandlerEntry bufferData;
    public AdvancedStackHandlerEntry filterData;

    private TileSortingMachine.DefaultRoute cachedDefaultRoute = TileSortingMachine.DefaultRoute.NONE;
    private final DyeColor[] cachedColours = new DyeColor[8];

    private NetworkTileSortingMachineBase otherTile;

    public NetworkTileSortingMachineBase(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    public AdvancedItemStackHandler getBuffer() {
        return bufferData.getHandler();
    }

    public TileSortingMachine.DefaultRoute getDefaultRoute() {
        TileSortingMachine sortingMachine = getSortingMachine();
        if (sortingMachine != null) {
            cachedDefaultRoute = sortingMachine.defaultRoute;
        }

        return cachedDefaultRoute;
    }

    protected TileSortingMachine getSortingMachine() {
        if (getLevel().isLoaded(getPos()) && getLevel().getBlockEntity(getPos()) instanceof TileSortingMachine sortingMachine) {
            return sortingMachine;
        }

        return null;
    }

    /**
     * @return the facing of the machine, or null if it isn't loaded.
     */
    protected Direction getMachineFacing() {
        if (getLevel() != null && getLevel().isLoaded(getPos())) {
            BlockState state = getLevel().getBlockState(getPos());
            if (state.hasProperty(BlockStateProperties.FACING))
                return state.getValue(BlockStateProperties.FACING);
        }

        return null;
    }

    public List<ResourceHandler<ItemResource>> getCompartmentHandlers() {
        List<ResourceHandler<ItemResource>> handlers = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            handlers.add(filterData.getHandler().subHandler(i * 6, 6));
        }

        return handlers;
    }

    public void setOtherTile(NetworkTileSortingMachineBase otherTile) {
        this.otherTile = otherTile;
    }

    public NetworkTileSortingMachineOutput getOutputTile() {
        if (this instanceof NetworkTileSortingMachineOutput output)
            return output;
        if (otherTile == null)
            findOtherTile();
        return (NetworkTileSortingMachineOutput) otherTile;
    }

    public NetworkTileSortingMachineInput getInputTile() {
        if (this instanceof NetworkTileSortingMachineInput input)
            return input;
        if (otherTile == null)
            findOtherTile();
        return (NetworkTileSortingMachineInput) otherTile;
    }

    private void findOtherTile() {
        Class<? extends NetworkTileSortingMachineBase> searchFor =
                this instanceof NetworkTileSortingMachineInput
                        ? NetworkTileSortingMachineOutput.class
                        : NetworkTileSortingMachineInput.class;

        otherTile = (NetworkTileSortingMachineBase) WorldNetworkDatabase.getNetworkDB((ServerLevel) getLevel()).getPositionData(getPos())
                .allNodeContainers()
                .filter(nodeContainer -> nodeContainer.getNode() != getNode()
                        && nodeContainer.getFacing() == getCapabilityFace().getOpposite()
                        && searchFor.isInstance(nodeContainer.getNetworkTile()))
                .map(NodeContainer::getNetworkTile)
                .findFirst().orElseThrow();
    }

    public boolean isLoaded() {
        return getLevel().isLoaded(getPos());
    }

    public abstract SortMode getSortMode();

    public abstract PullMode getPullMode();

    public void setTriggered() {
        TileSortingMachine sortingMachine = getSortingMachine();
        if (sortingMachine != null) {
            sortingMachine.setTriggered();
        }
    }

    public DyeColor[] getColours() {
        TileSortingMachine sortingMachine = getSortingMachine();
        if (sortingMachine != null) {
            System.arraycopy(sortingMachine.colours, 0, cachedColours, 0, cachedColours.length);
        }

        return cachedColours;
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("colours", Arrays.stream(getColours()).mapToInt(c -> c == null ? -1 : c.getId()).toArray());
        tag.putInt("defaultRoute", getDefaultRoute().getMetadata());
        tag.store("buffer", UUIDUtil.CODEC, bufferData.getId());
        tag.store("filter", UUIDUtil.CODEC, filterData.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        this.cachedDefaultRoute = TileSortingMachine.DefaultRoute.byMetadata(tag.getIntOr("defaultRoute", TileSortingMachine.DefaultRoute.NONE.getMetadata()));
        int[] colours = tag.getIntArray("colours").orElse(new int[0]);
        for (int i = 0; i < 8; i++) {
            cachedColours[i] = i < colours.length && colours[i] > -1 ? DyeColor.byId(colours[i]) : null;
        }

        UUID bufferID = tag.read("buffer", UUIDUtil.CODEC).orElse(null);
        UUID filterID = tag.read("filter", UUIDUtil.CODEC).orElse(null);
        AdvancedStackHandlerPool pool = AdvancedStackHandlerPool.getPool((ServerLevel) getLevel());
        this.bufferData = pool.getOrCreatePoolEntry(bufferID, getPos(), 32);
        this.filterData = pool.getOrCreatePoolEntry(filterID, getPos(), 48);
    }
}