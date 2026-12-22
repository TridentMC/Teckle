package com.tridevmc.teckle.common.tile.sortingmachine;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullModeSingleStep;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModeAnyStack;
import com.tridevmc.teckle.common.worldnetwork.common.DropActions;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.List;

public class NetworkTileSortingMachineOutput extends NetworkTileSortingMachineBase {

    public final List<WorldNetworkTraveller> returnedTravellers = new ArrayList<>();
    private PullMode pullMode = new PullModeSingleStep();
    private SortMode sortMode = new SortModeAnyStack();
    private Direction cachedFace = Direction.DOWN;

    public NetworkTileSortingMachineOutput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new WorldNetworkEntryPoint(network, pos, getCapabilityFace(), getOutputFace());
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        if (traveller.getEntryPoint().getPosition().equals(getPos()))
            return true;

        // Allows use of filters for filtering items already in tubes.
        // Not really a good reason to do this but it was possible in RP2 so it's possible in Teckle.
        return from == getOutputFace().getOpposite()
                && getSortMode().canAcceptTraveller(this, traveller, from);
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getOutputFace();
    }

    @Override
    public Direction getOutputFace() {
        Direction facing = getMachineFacing();
        if (facing != null) {
            cachedFace = facing;
            if (getNode() instanceof WorldNetworkEntryPoint entryPoint)
                entryPoint.setOutputFace(cachedFace);
        }

        return cachedFace;
    }

    @Override
    public void acceptReturn(WorldNetworkTraveller traveller, Direction side) {
        ItemStack stack = traveller.getStack();
        if (stack.isEmpty())
            return; // wtf am I supposed to do with this???

        Direction facing = getOutputFace();

        // Try and put it back where we found it.
        if (side == facing) {
            ResourceHandler<ItemResource> source = ItemHandlers.get(getLevel(), getPos().relative(facing.getOpposite()), facing);
            if (source != null) {
                stack = ItemHandlers.insert(source, stack, false);
            }
        }

        if (!stack.isEmpty()) {
            traveller.setStack(stack);
            if (returnedTravellers.size() <= 32) {
                returnedTravellers.add(traveller);
            } else {
                DropActions.ITEMSTACK.dropToWorld(traveller);
            }
        }
    }

    @Override
    public Direction getCapabilityFace() {
        Direction facing = getMachineFacing();
        if (facing != null) {
            setCapabilityFace(facing);
        }

        return super.getCapabilityFace();
    }

    @Override
    public SortMode getSortMode() {
        return sortMode;
    }

    public void setSortMode(SortMode sortMode) {
        this.sortMode = sortMode;
    }

    @Override
    public PullMode getPullMode() {
        return pullMode;
    }

    public void setPullMode(PullMode pullMode) {
        this.pullMode = pullMode;
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = super.save();
        tag.store("cachedFace", Direction.CODEC, getOutputFace());

        tag.putInt("pullmodeid", pullMode.getID());
        tag.putInt("sortmodeid", sortMode.getID());

        CompoundTag pullModeData = new CompoundTag();
        pullMode.save(pullModeData);
        tag.put("pullmode", pullModeData);
        CompoundTag sortModeData = new CompoundTag();
        sortMode.save(sortModeData, getLevel().registryAccess());
        tag.put("sortmode", sortModeData);

        ListTag returnedTravellerList = new ListTag();
        this.returnedTravellers.forEach(traveller -> returnedTravellerList.add(traveller.data));
        tag.put("returnedTravellers", returnedTravellerList);
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        super.load(tag);
        this.cachedFace = tag.read("cachedFace", Direction.CODEC).orElse(Direction.DOWN);

        this.sortMode = SortMode.create(tag.getIntOr("sortmodeid", sortMode.getID()));
        this.pullMode = PullMode.create(tag.getIntOr("pullmodeid", pullMode.getID()));
        this.sortMode.load(tag.getCompoundOrEmpty("sortmode"), getLevel().registryAccess());
        this.pullMode.load(tag.getCompoundOrEmpty("pullmode"));

        this.returnedTravellers.clear();
        ListTag returnedTravellersList = tag.getListOrEmpty("returnedTravellers");
        for (int i = 0; i < returnedTravellersList.size(); i++) {
            this.returnedTravellers.add(new WorldNetworkTraveller(returnedTravellersList.getCompoundOrEmpty(i)));
        }
    }
}