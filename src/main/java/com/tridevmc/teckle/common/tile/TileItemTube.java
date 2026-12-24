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

import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileItemTube;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.List;

public class TileItemTube extends TileNetworkMember {

    private DyeColor colour = null;
    private NetworkTileItemTube networkTile;

    public TileItemTube(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileItemTube.get(), pos, state);
    }

    @Nullable
    public DyeColor getColour() {
        return colour;
    }

    public void setColour(@Nullable DyeColor colour) {
        this.colour = colour;
        getNetworkTile().setColour(colour);
        setChanged();
        if (level != null)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public NetworkTileItemTube getNetworkTile() {
        if (networkTile == null && level != null) {
            networkTile = new NetworkTileItemTube(level, worldPosition, null);
            networkTile.setColour(colour);
        }
        return networkTile;
    }

    @Override
    public WorldNetworkTile getNetworkTile(@Nullable Direction side) {
        return getNetworkTile();
    }

    @Override
    protected List<WorldNetworkTile> getNetworkTiles() {
        return List.of(getNetworkTile());
    }

    @Override
    protected boolean adoptNetworkTile(WorldNetworkTile tile) {
        if (!(tile instanceof NetworkTileItemTube tubeTile))
            return false;
        networkTile = tubeTile;
        networkTile.setColour(colour);
        return true;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        DyeColor previous = this.colour;
        this.colour = input.getInt("colour").map(DyeColor::byId).orElse(null);
        if (networkTile != null)
            networkTile.setColour(colour);
        if (previous != colour && level != null && level.isClientSide()) {
            // The colour is part of the model, so it needs to be redrawn.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (colour != null)
            output.putInt("colour", colour.getId());
    }

    @Override
    public String toString() {
        return "TileItemTube{" +
                "pos=" + worldPosition +
                ", colour=" + colour +
                ", networkTile=" + networkTile +
                '}';
    }
}