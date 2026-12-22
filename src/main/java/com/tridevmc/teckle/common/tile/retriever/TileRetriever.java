package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.container.ContainerRetriever;
import com.tridevmc.teckle.common.tile.TileLitNetworkMember;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class TileRetriever extends TileLitNetworkMember implements MenuProvider {

    private NetworkTileRetrieverOutput outputTile;
    private NetworkTileRetrieverInput inputTile;

    private AdvancedStackHandlerEntry bufferData, filterData;
    private UUID bufferID, filterID;

    public TileRetriever(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileRetriever.get(), pos, state);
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

    public NetworkTileRetrieverOutput getOutputTile() {
        if (outputTile == null && level != null) {
            outputTile = new NetworkTileRetrieverOutput(level, worldPosition, getFacing());
            link();
        }
        return outputTile;
    }

    public NetworkTileRetrieverInput getInputTile() {
        if (inputTile == null && level != null) {
            inputTile = new NetworkTileRetrieverInput(level, worldPosition, getFacing().getOpposite());
            link();
        }
        return inputTile;
    }

    private void link() {
        for (NetworkTileRetrieverBase tile : new NetworkTileRetrieverBase[]{inputTile, outputTile}) {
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
        if (tile instanceof NetworkTileRetrieverInput input) {
            inputTile = input;
        } else if (tile instanceof NetworkTileRetrieverOutput output) {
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

    public Direction getFacing() {
        return getBlockState().getValue(BlockStateProperties.FACING);
    }

    public void onPulse() {
        // Both halves need to have joined a network before there's anything to retrieve.
        if (getOutputTile().getNode() != null && getInputTile().getNode() != null)
            getOutputTile().onPulse();
    }

    @Nullable
    public DyeColor getColour() {
        return getOutputTile().getColour();
    }

    public void setColour(@Nullable DyeColor colour) {
        getOutputTile().setColour(colour);
    }

    public boolean useSelector() {
        return getOutputTile().useSelector();
    }

    public void setUseSelector(boolean useSelector) {
        getOutputTile().useSelector = useSelector;
    }

    public boolean matchCount() {
        return getOutputTile().matchCount;
    }

    public void setMatchCount(boolean matchCount) {
        getOutputTile().matchCount = matchCount;
    }

    public int getSelectorPosition() {
        return getOutputTile().selectorPosition;
    }

    public void setSelectorPos(int selectorPos) {
        getOutputTile().selectorPosition = selectorPos;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerRetriever(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        removePoolEntry(getFilterData());
        removePoolEntry(getBufferData());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.bufferID = input.read("buffer", UUIDUtil.CODEC).orElse(this.bufferID);
        this.filterID = input.read("filter", UUIDUtil.CODEC).orElse(this.filterID);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (bufferID != null)
            output.store("buffer", UUIDUtil.CODEC, bufferID);
        if (filterID != null)
            output.store("filter", UUIDUtil.CODEC, filterID);
    }
}