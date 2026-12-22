package com.tridevmc.teckle.common.tile.networktiles;

import com.tridevmc.teckle.common.tile.TileFilter;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerPool;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.UUID;

public class NetworkTileFilter extends NetworkTileTransposer {

    public DyeColor cachedColour = null;
    public AdvancedStackHandlerEntry filterData;

    public NetworkTileFilter(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        if (traveller.getEntryPoint().getPosition().equals(this.getPos()))
            return true;

        if (from == getOutputFace().getOpposite() && !this.isPowered()) {
            // Allows use of filters for filtering items already in tubes. Not really a good reason to do this but it was possible in RP2 so it's possible in Teckle.
            ItemStack travellerStack = traveller.getStack();
            DyeColor travellerColour = WorldNetworkTraveller.getColour(traveller.data);
            if (travellerColour != null && this.getColour() != null && this.getColour() != travellerColour)
                return false;

            boolean foundNonEmptySlot = false;
            for (int i = 0; i < filterData.getHandler().getSlots(); i++) {
                ItemStack filterStack = filterData.getHandler().getStackInSlot(i);
                if (!filterStack.isEmpty()) {
                    foundNonEmptySlot = true;
                    if (ItemStack.isSameItem(filterStack, travellerStack)) {
                        return true;
                    }
                }
            }

            return !foundNonEmptySlot;
        }

        return false;
    }

    @Nullable
    public DyeColor getColour() {
        if (getLevel() != null && getLevel().isLoaded(getPos()) && getLevel().getBlockEntity(getPos()) instanceof TileFilter filter) {
            this.cachedColour = filter.colour;
        }

        return this.cachedColour;
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = super.save();
        if (getColour() != null)
            tag.putInt("colour", getColour().getId());
        tag.store("filter", UUIDUtil.CODEC, filterData.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        super.load(tag);
        this.cachedColour = tag.getInt("colour").map(DyeColor::byId).orElse(null);
        UUID filterID = tag.read("filter", UUIDUtil.CODEC).orElse(null);
        this.filterData = AdvancedStackHandlerPool.getPool((ServerLevel) getLevel()).getOrCreatePoolEntry(filterID, getPos(), 9);
    }
}