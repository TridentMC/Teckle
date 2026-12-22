package com.tridevmc.teckle.common.tile.networktiles;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.tile.TileItemTube;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class NetworkTileItemTube extends WorldNetworkTile {

    private DyeColor cachedColour = null;

    public NetworkTileItemTube(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public boolean isValidNetworkMember(IWorldNetwork network, Direction side) {
        return true;
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new WorldNetworkNode(network, pos, null);
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        DyeColor travellerColour = WorldNetworkTraveller.getColour(traveller.data);
        return this.getColour() == null || travellerColour == null || this.getColour() == travellerColour;
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return true;
    }

    @Nullable
    public DyeColor getColour() {
        if (getLevel() != null && getLevel().isLoaded(getPos()) && getLevel().getBlockEntity(getPos()) instanceof TileItemTube tube) {
            this.cachedColour = tube.getColour();
        }

        return this.cachedColour;
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        if (getColour() != null)
            tag.putInt("colour", getColour().getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        this.cachedColour = tag.getInt("colour").map(DyeColor::byId).orElse(null);
    }

    @Override
    public String toString() {
        return "NetworkTileItemTube{" +
                "cachedColour=" + cachedColour +
                ", node=" + getNode() +
                '}';
    }
}