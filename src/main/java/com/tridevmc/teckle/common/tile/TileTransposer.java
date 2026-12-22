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
import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileTransposer;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TileTransposer extends TileNetworkMember implements ITickingTile {

    private UUID bufferID;
    private AdvancedStackHandlerEntry bufferData;
    private NetworkTileTransposer networkTile;
    private int cooldown = 0;

    public TileTransposer(BlockPos pos, BlockState state) {
        this(TeckleObjects.tileTransposer.get(), pos, state);
    }

    protected TileTransposer(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public AdvancedStackHandlerEntry getBufferData() {
        if (bufferData == null) {
            bufferData = getPoolEntry(bufferID, 9);
            bufferID = bufferData.getId();
        }
        return bufferData;
    }

    public NetworkTileTransposer getNetworkTile() {
        if (networkTile == null && level != null) {
            networkTile = createNetworkTile();
            fillNetworkTile(networkTile);
        }
        return networkTile;
    }

    protected NetworkTileTransposer createNetworkTile() {
        return new NetworkTileTransposer(level, worldPosition, null);
    }

    protected void fillNetworkTile(NetworkTileTransposer tile) {
        tile.bufferData = getBufferData();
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
        if (tile.getClass() != createNetworkTile().getClass())
            return false;
        networkTile = (NetworkTileTransposer) tile;
        fillNetworkTile(networkTile);
        return true;
    }

    protected int getPushCooldown() {
        return TeckleMod.CONFIG.transposerCooldown;
    }

    protected Map<String, Tag> getTravellerData() {
        return Map.of();
    }

    /**
     * Attempt to push to our network, by pulling from our input position.
     *
     * @return true if a push occurred, false otherwise.
     */
    public boolean tryPush() {
        boolean result = false;
        NetworkTileTransposer tile = getNetworkTile();
        if (cooldown > 0 || tile.getNode() == null || tile.getNode().getNetwork() == null)
            return false;

        Direction facing = tile.getOutputFace();
        BlockPos outputPos = worldPosition.relative(facing);
        boolean destinationIsAir = level.isEmptyBlock(outputPos);
        boolean hasInsertionDestination = level.getBlockEntity(outputPos) != null;

        if (hasInsertionDestination || destinationIsAir) {
            WorldNetworkEntryPoint thisNode = (WorldNetworkEntryPoint) tile.getNode().getNetwork().getNode(worldPosition, null);
            for (ItemStack extractionData : getExtractionData(facing)) {
                if (extractionData.isEmpty())
                    continue;
                if (hasInsertionDestination) {
                    result = attemptInsertion(outputPos, thisNode, extractionData);
                } else {
                    result = ejectExtractionData(facing, extractionData);
                }
            }
        }

        cooldown = getPushCooldown();
        return result;
    }

    private boolean ejectExtractionData(Direction facing, ItemStack extractionData) {
        double x = worldPosition.getX() + 0.5D + 0.7D * facing.getStepX();
        double y = worldPosition.getY() + 0.5D + 0.7D * facing.getStepY();
        double z = worldPosition.getZ() + 0.5D + 0.7D * facing.getStepZ();
        DefaultDispenseItemBehavior.spawnItem(level, extractionData, 6, facing, new Vec3(x, y, z));
        return true;
    }

    private boolean attemptInsertion(BlockPos outputPos, WorldNetworkEntryPoint thisNode, ItemStack extractionData) {
        IWorldNetworkAssistant<ItemStack> networkAssistant = getNetworkAssistant(ItemStack.class);
        ItemStack remaining = networkAssistant.insertData(thisNode, outputPos, extractionData, getTravellerData(), false, false);

        return reinsertOrDrop(remaining).isEmpty();
    }

    /**
     * Try and insert any remainder into the internal buffer,
     * if there's anything that cant fit then drop it to the world.
     *
     * @param remaining the current remainder.
     * @return the result of the insertion or drop.
     */
    protected ItemStack reinsertOrDrop(ItemStack remaining) {
        if (!remaining.isEmpty()) {
            for (int i = 0; i < getBufferData().getHandler().getSlots() && !remaining.isEmpty(); i++) {
                remaining = getBufferData().getHandler().insertItem(i, remaining, false);
            }

            if (!remaining.isEmpty()) {
                Block.popResource(level, worldPosition, remaining);
            }
        }

        return remaining;
    }

    /**
     * Determine the data that will be sent as a traveller or dropped from the output.
     *
     * @param facing the output face.
     * @return the stack to use.
     */
    protected List<ItemStack> getExtractionData(Direction facing) {
        // Check if the buffer is empty first...
        for (int i = 0; i < getBufferData().getHandler().getSlots(); i++) {
            if (!getBufferData().getHandler().getStackInSlot(i).isEmpty()) {
                return List.of(getBufferData().getHandler().extractItem(i, getExtractionCount(), false));
            }
        }

        ResourceHandler<ItemResource> source = ItemHandlers.get(level, worldPosition.relative(facing.getOpposite()), facing);
        return source == null ? List.of() : List.of(extractFrom(source));
    }

    protected int getExtractionCount() {
        return 1;
    }

    protected ItemStack extractFrom(ResourceHandler<ItemResource> source) {
        for (int slot = 0; slot < source.size(); slot++) {
            ItemStack extracted = ItemHandlers.extract(source, slot, 1, false);
            if (!extracted.isEmpty())
                return extracted;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void tick() {
        NetworkTileTransposer tile = getNetworkTile();
        if (tile.getNode() == null || tile.getNode().getNetwork() == null)
            return;

        if (cooldown > 0) {
            cooldown--;
        }

        pullItemEntities(isPowered());
    }

    /**
     * Checks for any items in front of the input face of the block and then inserts them into the buffer.
     *
     * @param increaseDistance determines if an extended distance is used.
     */
    protected void pullItemEntities(boolean increaseDistance) {
        Direction inputFace = getNetworkTile().getOutputFace().getOpposite();
        BlockPos neighbourPos = worldPosition.relative(inputFace);

        boolean canGatherItems = level.isEmptyBlock(neighbourPos) && canFitItemsInBuffer();
        if (!canGatherItems)
            return;

        List<ItemEntity> itemsToPickup = new ArrayList<>(getItemsInBlockPos(neighbourPos));
        BlockPos furtherPos = neighbourPos.relative(inputFace);
        if (increaseDistance && level.isEmptyBlock(furtherPos))
            itemsToPickup.addAll(getItemsInBlockPos(furtherPos));

        for (ItemEntity itemEntity : itemsToPickup) {
            ItemStack entityStack = itemEntity.getItem().copy();
            for (int i = 0; i < getBufferData().getHandler().getSlots() && !entityStack.isEmpty(); i++) {
                entityStack = getBufferData().getHandler().insertItem(i, entityStack, false);
            }

            if (entityStack.isEmpty()) {
                itemEntity.discard();
            } else {
                itemEntity.setItem(entityStack);
            }

            if (!canFitItemsInBuffer())
                break;
        }
    }

    public boolean canFitItemsInBuffer() {
        for (int i = 0; i < getBufferData().getHandler().getSlots(); i++) {
            ItemStack stack = getBufferData().getHandler().getStackInSlot(i);
            if (stack.isEmpty() || stack.getCount() < getBufferData().getHandler().getSlotLimit(i)) {
                return true;
            }
        }
        return false;
    }

    public List<ItemEntity> getItemsInBlockPos(BlockPos pos) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos));
    }

    public boolean isPowered() {
        return getBlockState().getValue(BlockStateProperties.TRIGGERED);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        removePoolEntry(getBufferData());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.bufferID = input.read("buffer", UUIDUtil.CODEC).orElse(this.bufferID);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (bufferID != null)
            output.store("buffer", UUIDUtil.CODEC, bufferID);
    }
}