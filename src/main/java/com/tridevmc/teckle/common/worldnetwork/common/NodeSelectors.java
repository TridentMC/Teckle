package com.tridevmc.teckle.common.worldnetwork.common;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.tridevmc.teckle.api.INodeSelector;
import com.tridevmc.teckle.common.tile.retriever.RetrieverNodeSelector;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.Direction;

public class NodeSelectors {
    public static final BiMap<String, MapCodec<? extends INodeSelector>> SELECTORS = HashBiMap.create();
    public static final Codec<INodeSelector> CODEC = Codec.STRING.dispatch(
            selector -> SELECTORS.inverse().get(selector.getCodec()), SELECTORS::get);
    public static final INodeSelector ANY = new AnyNodeSelector();

    static {
        SELECTORS.put("any", AnyNodeSelector.CODEC);
        SELECTORS.put("retriever", RetrieverNodeSelector.CODEC);
    }

    private record AnyNodeSelector() implements INodeSelector {
        private static final MapCodec<AnyNodeSelector> CODEC = MapCodec.unit(AnyNodeSelector::new);

        @Override
        public boolean canSelect(WorldNetworkNode node, Direction side) {
            return true;
        }

        @Override
        public MapCodec<? extends INodeSelector> getCodec() {
            return CODEC;
        }
    }
}