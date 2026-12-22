package com.tridevmc.teckle.common.tile.networktiles;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.UUID;

public class NetworkTileTransposer extends WorldNetworkTile {

    public Direction cachedFace = Direction.DOWN;
    public AdvancedStackHandlerEntry bufferData;

    public NetworkTileTransposer(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        this.setPos(pos);
        return new WorldNetworkEntryPoint(network, pos, getCapabilityFace(), getOutputFace());
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return traveller.getEntryPoint().getPosition().equals(this.getPos())
                || from == getOutputFace().getOpposite() && !this.isPowered();
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side.getAxis() == getOutputFace().getAxis();
    }

    @Override
    public Direction getOutputFace() {
        if (getLevel() != null && getLevel().isLoaded(getPos())) {
            BlockState state = getLevel().getBlockState(getPos());
            if (state.hasProperty(BlockStateProperties.FACING)) {
                cachedFace = state.getValue(BlockStateProperties.FACING);
                if (getNode() instanceof WorldNetworkEntryPoint entryPoint)
                    entryPoint.setOutputFace(cachedFace);
            }
        }

        return cachedFace;
    }

    @Override
    public void acceptReturn(WorldNetworkTraveller traveller, Direction side) {
        ItemStack stack = traveller.getStack();
        if (!stack.isEmpty())
            handleReturnStack(side, stack, getOutputFace());
    }

    protected boolean isPowered() {
        if (getLevel() != null && getLevel().isLoaded(getPos())) {
            BlockState state = getLevel().getBlockState(getPos());
            return state.hasProperty(BlockStateProperties.TRIGGERED) && state.getValue(BlockStateProperties.TRIGGERED);
        }
        return false;
    }

    protected void handleReturnStack(Direction from, ItemStack stack, Direction neighbourFace) {
        // Try and put it back where we found it.
        if (from == getOutputFace()) {
            ResourceHandler<ItemResource> source = ItemHandlers.get(getLevel(), getPos().relative(neighbourFace.getOpposite()), neighbourFace);
            if (source != null) {
                stack = ItemHandlers.insert(source, stack, false);
            }
        }

        if (!stack.isEmpty()) {
            for (int i = 0; i < bufferData.getHandler().getSlots() && !stack.isEmpty(); i++) {
                stack = bufferData.getHandler().insertItem(i, stack, false);
            }

            // Spawn into the world I guess...
            if (!stack.isEmpty()) {
                Block.popResource(getLevel(), getPos(), stack);
            }
        }
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("cachedFace", Direction.CODEC, getOutputFace());
        tag.store("buffer", UUIDUtil.CODEC, bufferData.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        this.cachedFace = tag.read("cachedFace", Direction.CODEC).orElse(Direction.DOWN);
        UUID bufferID = tag.read("buffer", UUIDUtil.CODEC).orElse(null);
        this.bufferData = AdvancedStackHandlerPool.getPool((ServerLevel) getLevel()).getOrCreatePoolEntry(bufferID, getPos(), 9);
    }
}