package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public abstract class NetworkTileRetrieverBase extends WorldNetworkTile {

    public AdvancedStackHandlerEntry bufferData;
    public AdvancedStackHandlerEntry filterData;

    private NetworkTileRetrieverBase otherTile;

    public NetworkTileRetrieverBase(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    public List<PathNode> getSourceNodes() {
        return getInputTile().getSourceNodes();
    }

    public void setOtherTile(NetworkTileRetrieverBase otherTile) {
        this.otherTile = otherTile;
    }

    public void setTriggered() {
        TileRetriever retriever = getRetriever();
        if (retriever != null) {
            retriever.setTriggered();
        }
    }

    protected TileRetriever getRetriever() {
        if (getLevel().isLoaded(getPos()) && getLevel().getBlockEntity(getPos()) instanceof TileRetriever retriever) {
            return retriever;
        }

        return null;
    }

    public NetworkTileRetrieverOutput getOutputTile() {
        if (this instanceof NetworkTileRetrieverOutput output)
            return output;
        if (otherTile == null)
            findOtherTile();
        return (NetworkTileRetrieverOutput) otherTile;
    }

    public NetworkTileRetrieverInput getInputTile() {
        if (this instanceof NetworkTileRetrieverInput input)
            return input;
        if (otherTile == null)
            findOtherTile();
        return (NetworkTileRetrieverInput) otherTile;
    }

    private void findOtherTile() {
        Class<? extends NetworkTileRetrieverBase> searchFor =
                this instanceof NetworkTileRetrieverInput
                        ? NetworkTileRetrieverOutput.class
                        : NetworkTileRetrieverInput.class;

        otherTile = (NetworkTileRetrieverBase) WorldNetworkDatabase.getNetworkDB((ServerLevel) getLevel()).getPositionData(getPos())
                .allNodeContainers()
                .filter(nodeContainer -> nodeContainer.getNode() != getNode()
                        && nodeContainer.getFacing() == getCapabilityFace().getOpposite()
                        && searchFor.isInstance(nodeContainer.getNetworkTile()))
                .map(NodeContainer::getNetworkTile)
                .findFirst().orElseThrow();
    }

    @Nullable
    public DyeColor getColour() {
        return getOutputTile().getColour();
    }

    public void setColour(@Nullable DyeColor colour) {
        getOutputTile().setColour(colour);
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("buffer", UUIDUtil.CODEC, bufferData.getId());
        tag.store("filter", UUIDUtil.CODEC, filterData.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        UUID bufferID = tag.read("buffer", UUIDUtil.CODEC).orElse(null);
        UUID filterID = tag.read("filter", UUIDUtil.CODEC).orElse(null);
        AdvancedStackHandlerPool pool = AdvancedStackHandlerPool.getPool((ServerLevel) getLevel());
        this.bufferData = pool.getOrCreatePoolEntry(bufferID, getPos(), 32);
        this.filterData = pool.getOrCreatePoolEntry(filterID, getPos(), 48);
    }
}