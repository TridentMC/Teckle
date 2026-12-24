package com.tridevmc.teckle.common.tile.retriever;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tridevmc.teckle.api.INodeSelector;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Only selects the input of the retriever at the given position.
 */
public record RetrieverNodeSelector(BlockPos pos, Direction face) implements INodeSelector {

    public static final MapCodec<RetrieverNodeSelector> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(RetrieverNodeSelector::pos),
            Direction.CODEC.fieldOf("face").forGetter(RetrieverNodeSelector::face)
    ).apply(instance, RetrieverNodeSelector::new));

    @Override
    public boolean canSelect(WorldNetworkNode node, Direction side) {
        return node.getPosition().equals(pos) && node.getCapabilityFace() == face;
    }

    @Override
    public MapCodec<? extends INodeSelector> getCodec() {
        return CODEC;
    }
}