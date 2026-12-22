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

import java.util.UUID;

public class NetworkTileBeamQuarry extends WorldNetworkTile {

    public AdvancedStackHandlerEntry bufferData;
    public AdvancedStackHandlerEntry junkSupply;

    public NetworkTileBeamQuarry(Level level, BlockPos pos, Direction face) {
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
                || from == getOutputFace().getOpposite();
    }

    @Override
    public void acceptReturn(WorldNetworkTraveller traveller, Direction side) {
        ItemStack stack = traveller.getStack();
        if (stack.isEmpty())
            return; // wtf am I supposed to do with this???

        AdvancedStackHandlerEntry destination = getCapabilityFace() != Direction.UP ? bufferData : junkSupply;
        stack = ItemHandlers.insert(destination.getHandler(), stack, false);

        // Spawn into the world I guess...
        if (!stack.isEmpty())
            Block.popResource(getLevel(), getPos(), stack);
    }

    @Override
    public Direction getOutputFace() {
        return this.getCapabilityFace();
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getCapabilityFace();
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("buffer", UUIDUtil.CODEC, bufferData.getId());
        tag.store("junkSupply", UUIDUtil.CODEC, junkSupply.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        UUID bufferID = tag.read("buffer", UUIDUtil.CODEC).orElse(null);
        UUID junkSupplyID = tag.read("junkSupply", UUIDUtil.CODEC).orElse(null);
        AdvancedStackHandlerPool pool = AdvancedStackHandlerPool.getPool((ServerLevel) getLevel());
        this.bufferData = pool.getOrCreatePoolEntry(bufferID, getPos(), 25);
        this.junkSupply = pool.getOrCreatePoolEntry(junkSupplyID, getPos(), 12);
    }
}