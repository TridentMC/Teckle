package com.tridevmc.teckle.common.worldnetwork.common.node;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.TeckleLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import javax.annotation.Nullable;

/**
 * Handles all code related to the registration of Network Nodes.
 */
public class NetworkNodeRegistry {

    // Kept private, use delegate methods.
    private static final BiMap<Identifier, Class<? extends WorldNetworkNode>> REGISTRY = HashBiMap.create();

    public static void registerNetworkNode(Identifier id, Class<? extends WorldNetworkNode> clazz) {
        TeckleLog.info("Registering a network node with the following key {}", id);
        if (REGISTRY.containsKey(id)) {
            TeckleLog.warn("A mod attempted to register a network node with the same id twice, it will be skipped.");
            return;
        }
        REGISTRY.put(id, clazz);
    }

    @Nullable
    public static WorldNetworkNode createNetworkNode(Identifier id, IWorldNetwork network, BlockPos pos, @Nullable Direction face) {
        Class<? extends WorldNetworkNode> clazz = REGISTRY.get(id);
        if (clazz == null) {
            TeckleLog.error("Unknown network node {}, it will be skipped.", id);
            return null;
        }

        try {
            return clazz.getConstructor(IWorldNetwork.class, BlockPos.class, Direction.class).newInstance(network, pos, face);
        } catch (ReflectiveOperationException e) {
            TeckleLog.error("Failed to instantiate " + clazz.getName() + ", the network node will be skipped.", e);
            return null;
        }
    }

    public static Identifier getNetworkNodeName(Class<? extends WorldNetworkNode> entry) {
        return REGISTRY.inverse().get(entry);
    }
}