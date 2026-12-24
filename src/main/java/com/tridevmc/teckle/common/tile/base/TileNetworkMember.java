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

package com.tridevmc.teckle.common.tile.base;

import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.impl.WorldNetworkAssistantHolder;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public abstract class TileNetworkMember extends BlockEntity {

    private boolean attached;
    private boolean unloading;

    protected TileNetworkMember(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Get all of the network tiles on this tile.
     */
    protected abstract List<WorldNetworkTile> getNetworkTiles();

    /**
     * Use a network tile that was loaded with its network.
     *
     * @return true if the network tile belongs to this tile, false otherwise.
     */
    protected abstract boolean adoptNetworkTile(WorldNetworkTile tile);

    @Nullable
    public abstract WorldNetworkTile getNetworkTile(@Nullable Direction side);

    @Nullable
    public <T> IWorldNetworkAssistant<T> getNetworkAssistant(Class<T> type) {
        return WorldNetworkAssistantHolder.INSTANCE.getAssistant(type);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        attachToNetwork();
    }

    public boolean isAttached() {
        return attached;
    }

    public void attachToNetwork() {
        if (attached || !(level instanceof ServerLevel serverLevel))
            return;
        attached = true;

        var containers = WorldNetworkDatabase.getNetworkDB(serverLevel).getNodeContainers(worldPosition);
        var tiles = getNetworkTiles();
        var adopted = tiles.stream().filter(tile -> adoptFrom(containers, tile.getCapabilityFace())).count();

        // Not saved in a network yet, so we were just placed.
        if (adopted < tiles.size())
            getNetworkAssistant(ItemStack.class).onNodePlaced(serverLevel, worldPosition);
        serverLevel.invalidateCapabilities(worldPosition);
    }

    private boolean adoptFrom(List<NodeContainer> containers, @Nullable Direction face) {
        for (NodeContainer container : containers) {
            if (container.getFacing() == face && container.getNetworkTile() != null && adoptNetworkTile(container.getNetworkTile()))
                return true;
        }
        return false;
    }

    /**
     * Get an inventory from the pool, clients just get a temporary one.
     */
    protected AdvancedStackHandlerEntry getPoolEntry(@Nullable UUID id, int size) {
        if (level instanceof ServerLevel serverLevel) {
            // We're getting a new id, make sure it gets saved.
            if (id == null)
                serverLevel.blockEntityChanged(worldPosition);
            return AdvancedStackHandlerPool.getPool(serverLevel).getOrCreatePoolEntry(id, worldPosition, size);
        }

        return new AdvancedStackHandlerEntry(UUID.randomUUID(), worldPosition, new AdvancedItemStackHandler(size));
    }

    protected void removePoolEntry(AdvancedStackHandlerEntry entry) {
        if (level instanceof ServerLevel serverLevel) {
            entry.getHandler().stream().filter(stack -> !stack.isEmpty()).forEach(stack -> Block.popResource(serverLevel, worldPosition, stack.copy()));
            AdvancedStackHandlerPool.getPool(serverLevel).remove(entry.getId());
        }
    }

    public boolean isUsableByPlayer(Player player) {
        return level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    /**
     * Check for anything around us that isn't in our network yet, or shouldn't be anymore.
     */
    public void checkNeighbours(ServerLevel level) {
        for (Direction direction : Direction.values())
            getNetworkAssistant(ItemStack.class).onNodeNeighbourChange(level, worldPosition, worldPosition.relative(direction));
    }

    /**
     * Called when the block is gone, commands skip preRemoveSideEffects.
     */
    protected void onRemoved(ServerLevel level) {
        getNetworkAssistant(ItemStack.class).onNodeBroken(level, worldPosition);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        // Network tiles are saved with their network.
        if (attached && level instanceof ServerLevel serverLevel)
            WorldNetworkDatabase.getNetworkDB(serverLevel).markChanged(worldPosition);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        unloading = true;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!unloading && level instanceof ServerLevel serverLevel)
            onRemoved(serverLevel);
    }
}
