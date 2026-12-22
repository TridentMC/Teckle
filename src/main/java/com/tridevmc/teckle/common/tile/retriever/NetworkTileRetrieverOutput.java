package com.tridevmc.teckle.common.tile.retriever;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.SlotData;
import com.tridevmc.teckle.common.worldnetwork.common.DropActions;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.PathNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

public class NetworkTileRetrieverOutput extends NetworkTileRetrieverBase {

    protected int selectorPosition = 0;
    protected boolean useSelector = true;
    protected boolean matchCount = false;
    private Direction cachedFace = Direction.DOWN;
    private DyeColor colour;

    public NetworkTileRetrieverOutput(Level level, BlockPos pos, Direction face) {
        super(level, pos, face);
    }

    @Override
    protected CompoundTag save() {
        CompoundTag tag = super.save();
        tag.store("cachedFace", Direction.CODEC, getOutputFace());
        tag.putInt("selectorPosition", selectorPosition);
        tag.putBoolean("useSelector", useSelector);
        tag.putBoolean("matchCount", matchCount);
        if (colour != null)
            tag.putInt("colour", colour.getId());
        return tag;
    }

    @Override
    protected void load(CompoundTag tag) {
        super.load(tag);
        this.cachedFace = tag.read("cachedFace", Direction.CODEC).orElse(Direction.DOWN);
        this.selectorPosition = tag.getIntOr("selectorPosition", 0);
        this.useSelector = tag.getBooleanOr("useSelector", true);
        this.matchCount = tag.getBooleanOr("matchCount", false);
        this.colour = tag.getInt("colour").map(DyeColor::byId).orElse(null);
    }

    @Override
    public WorldNetworkNode createNode(IWorldNetwork network, BlockPos pos) {
        return new WorldNetworkEntryPoint(network, pos, getCapabilityFace(), getOutputFace());
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        return traveller.getEntryPoint().getPosition().equals(getPos());
    }

    @Override
    public boolean canConnectTo(Direction side) {
        return side == getOutputFace();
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
            stack = ItemHandlers.insert(bufferData.getHandler(), stack, false);

            if (!stack.isEmpty()) {
                traveller.setStack(stack);
                DropActions.ITEMSTACK.dropToWorld(traveller);
            }
        }
    }

    @Override
    public Direction getCapabilityFace() {
        return getOutputFace();
    }

    public void onPulse() {
        ItemStack filterItem = getFilterItem();
        int countToExtract = filterItem.isEmpty() || !matchCount ? 64 : filterItem.getCount();

        SlotData selectedExtractionData = null;
        PathNode usedNode = null;
        for (PathNode node : List.copyOf(getSourceNodes())) {
            ResourceHandler<ItemResource> nodeItemHandler = ItemHandlers.get(getLevel(), node.realNode.getPosition(), node.faceFrom);
            if (nodeItemHandler == null)
                continue;

            for (int slot = 0; slot < nodeItemHandler.size(); slot++) {
                ItemStack testExtraction = ItemHandlers.extract(nodeItemHandler, slot, countToExtract, true);
                if (testExtraction.isEmpty())
                    continue;

                if (filterItem.isEmpty() || ItemStack.isSameItemSameComponents(testExtraction, filterItem)) {
                    selectedExtractionData = new SlotData(nodeItemHandler, slot);
                    usedNode = node;
                    break;
                }
            }

            if (selectedExtractionData != null)
                break;
        }

        if (selectedExtractionData == null)
            return;

        WorldNetworkEntryPoint entryPoint = new WorldNetworkEntryPoint(usedNode.realNode.getNetwork(),
                usedNode.realNode.getPosition(),
                usedNode.faceFrom, usedNode.faceFrom);
        BlockPos insertInto = entryPoint.getPosition().relative(usedNode.faceFrom);

        Map<String, Tag> additionalData = getColour() != null ? Map.of("colour", IntTag.valueOf(getColour().getId())) : Map.of();

        BiPredicate<WorldNetworkNode, Direction> endpointPredicate = (worldNetworkNode, facing) -> worldNetworkNode.getPosition().equals(getPos()) &&
                worldNetworkNode.getCapabilityFace() == getInputTile().getCapabilityFace();

        ItemStack extractedStack = selectedExtractionData.extract(countToExtract, false);
        ItemStack insertionResult = getNetworkAssistant(ItemStack.class).insertData(entryPoint, insertInto,
                extractedStack, additionalData, endpointPredicate,
                true, false);

        if (!insertionResult.isEmpty()) {
            insertionResult = ItemHandlers.insert(selectedExtractionData.itemHandler, selectedExtractionData.slot, insertionResult, false);
            if (!insertionResult.isEmpty())
                Block.popResource(getLevel(), usedNode.realNode.getPosition(), insertionResult);
        } else {
            incrementSelector();
        }
    }

    public void incrementSelector() {
        // Move to the next filter slot with something in it, wrapping around the nine slots.
        for (int offset = 1; offset <= 9; offset++) {
            int newSelectorPos = (selectorPosition + offset) % 9;
            if (!filterData.getHandler().getStackInSlot(newSelectorPos).isEmpty()) {
                selectorPosition = newSelectorPos;
                return;
            }
        }
        selectorPosition = 0;
    }

    public ItemStack getFilterItem() {
        ItemStack selectedStack = ItemStack.EMPTY;
        if (useSelector) {
            selectedStack = filterData.getHandler().getStackInSlot(selectorPosition);
        }
        return selectedStack;
    }

    @Override
    @Nullable
    public DyeColor getColour() {
        return this.colour;
    }

    @Override
    public void setColour(@Nullable DyeColor colour) {
        this.colour = colour;
    }

    public boolean useSelector() {
        return useSelector;
    }
}