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

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.api.capabilities.impl.WorldNetworkAssistantHolder;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.*;

/**
 * A block entity that's part of a world network.
 */
public abstract class TileNetworkMember extends BlockEntity {

    // The beam quarry has the most, with three.
    private static final int MAX_NETWORK_TILES = 3;

    private final Map<Integer, UUID> savedNetworks = new HashMap<>();
    private boolean attached;

    protected TileNetworkMember(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * @return all of the network tiles for this block entity, in the order their networks are saved in.
     */
    protected abstract List<WorldNetworkTile> getNetworkTiles();

    /**
     * Takes over a network tile that was loaded along with its network.
     *
     * @return true if the tile belongs to this block entity.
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

    /**
     * Rejoins the network this member was saved in, or joins one as a new node.
     */
    public void attachToNetwork() {
        if (attached || !(level instanceof ServerLevel serverLevel))
            return;
        attached = true;

        WorldNetworkDatabase database = WorldNetworkDatabase.getNetworkDB(serverLevel);
        List<WorldNetworkTile> tiles = getNetworkTiles();
        int adopted = 0;
        for (int i = 0; i < tiles.size(); i++) {
            UUID networkID = savedNetworks.get(i);
            if (networkID == null)
                continue;

            Direction face = tiles.get(i).getCapabilityFace();
            UUID remapped = database.getRemappedNodes().remove(new WorldNetworkDatabase.NodeKey(worldPosition, face));
            if (remapped != null) {
                networkID = remapped;
                TeckleLog.debug("Found a remapped network id for {} mapped id to {}", worldPosition, networkID);
            }

            if (database.isNetworkPresent(networkID) && adoptFrom(database.get(networkID), face))
                adopted++;
        }

        if (adopted < tiles.size())
            getNetworkAssistant(ItemStack.class).onNodePlaced(serverLevel, worldPosition);
        serverLevel.invalidateCapabilities(worldPosition);
    }

    private boolean adoptFrom(IWorldNetwork network, @Nullable Direction face) {
        for (NodeContainer container : network.getNodeContainersAtPosition(worldPosition)) {
            if (container.getFacing() == face && container.getNetworkTile() != null && adoptNetworkTile(container.getNetworkTile()))
                return true;
        }
        return false;
    }

    /**
     * Gets an inventory from the level's pool, clients just get a throwaway one.
     */
    protected AdvancedStackHandlerEntry getPoolEntry(@Nullable UUID id, int size) {
        if (level instanceof ServerLevel serverLevel)
            return AdvancedStackHandlerPool.getPool(serverLevel).getOrCreatePoolEntry(id, worldPosition, size);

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

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel serverLevel)
            getNetworkAssistant(ItemStack.class).onNodeBroken(serverLevel, pos);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        savedNetworks.clear();
        for (int i = 0; i < MAX_NETWORK_TILES; i++) {
            int index = i;
            input.read("network" + i, UUIDUtil.CODEC).ifPresent(id -> savedNetworks.put(index, id));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!(level instanceof ServerLevel))
            return;

        List<WorldNetworkTile> tiles = attached ? getNetworkTiles() : Collections.emptyList();
        for (int i = 0; i < MAX_NETWORK_TILES; i++) {
            UUID id = savedNetworks.get(i);
            if (i < tiles.size() && tiles.get(i).getNode() != null && tiles.get(i).getNode().getNetwork() != null)
                id = tiles.get(i).getNode().getNetwork().getNetworkID();
            if (id != null)
                output.store("network" + i, UUIDUtil.CODEC, id);
        }
    }
}