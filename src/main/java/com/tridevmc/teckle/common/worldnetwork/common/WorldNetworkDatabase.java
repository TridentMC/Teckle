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

package com.tridevmc.teckle.common.worldnetwork.common;

import com.mojang.serialization.Codec;
import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.worldnetwork.common.node.NodeContainer;
import com.tridevmc.teckle.common.worldnetwork.common.node.PositionData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Predicate;

/**
 * Stores all of the networks in a level, and saves them with it.
 */
public class WorldNetworkDatabase extends SavedData {

    private static final Codec<WorldNetworkDatabase> CODEC = CompoundTag.CODEC.xmap(WorldNetworkDatabase::new, WorldNetworkDatabase::save);
    private static final SavedDataType<WorldNetworkDatabase> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("teckle", "networks"), WorldNetworkDatabase::new, CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, IWorldNetwork> networks = new HashMap<>();
    private final Map<NodeKey, UUID> remappedNodes = new HashMap<>();
    private final Map<BlockPos, PositionData> positions = new HashMap<>();
    private CompoundTag savedData;
    private ServerLevel level;
    private int cooldownTime = TeckleMod.CONFIG.databaseCleaningCooldown;
    private boolean disabled = false;

    private WorldNetworkDatabase() {
    }

    private WorldNetworkDatabase(CompoundTag savedData) {
        this.savedData = savedData;
    }

    public static WorldNetworkDatabase getNetworkDB(ServerLevel level) {
        WorldNetworkDatabase database = level.getDataStorage().computeIfAbsent(TYPE);
        if (database.level == null) {
            // The level has to be set first, loading networks looks up the database again.
            database.level = level;
            database.load();
        }
        return database;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel level)
            getNetworkDB(level).tick();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        WorldNetworkTraveller.roundRobinMap.clear();
    }

    /**
     * Register a WorldNetwork with a WorldNetwork database, should be done when any new network is created.
     *
     * @param network the network to register.
     */
    public static void registerWorldNetwork(IWorldNetwork network) {
        WorldNetworkDatabase networkDB = getNetworkDB(network.getLevel());
        networkDB.networks.put(network.getNetworkID(), network);
        TeckleLog.debug("Registered new network, total is now {}", networkDB.networks.size());
    }

    public PositionData getPositionData(BlockPos pos) {
        PositionData data = positions.computeIfAbsent(pos.immutable(), PositionData::new);
        // Clear stray data.
        data.retainNetworks(this::isNetworkPresent);
        return data;
    }

    public IWorldNetwork get(UUID id) {
        IWorldNetwork network = networks.get(id);
        return network != null ? network : new WorldNetwork(level, id);
    }

    public boolean isNetworkPresent(UUID id) {
        return networks.containsKey(id);
    }

    public Map<NodeKey, UUID> getRemappedNodes() {
        return remappedNodes;
    }

    private void tick() {
        if (this.disabled || networks.isEmpty())
            return;

        try {
            setDirty();
            if (this.cooldownTime <= 0) {
                removeStrayNetworks();
                this.cooldownTime = TeckleMod.CONFIG.databaseCleaningCooldown;
            } else {
                this.cooldownTime--;
            }

            new ArrayList<>(networks.values()).forEach(IWorldNetwork::update);
        } catch (RuntimeException e) {
            TeckleLog.error("Caught exception in worldnetwork database, disabling database for this world to prevent a crash.", e);
            this.disabled = true;
        }
    }

    private void removeStrayNetworks() {
        // Networks with unloaded nodes are kept, there's no telling what they're connected to.
        Predicate<IWorldNetwork> isStray = n -> n.getNodePositions().isEmpty()
                || n.nodeStream().noneMatch(c -> !c.isLoaded() || c.hasNetworkTile());

        int sizePre = networks.size();
        networks.values().removeIf(isStray);
        if (sizePre != networks.size())
            TeckleLog.debug("Cleaned networks, initial size: {}, post size: {}", sizePre, networks.size());
    }

    private CompoundTag save() {
        // Saved data that was never used is written back as it was read.
        if (level == null)
            return savedData == null ? new CompoundTag() : savedData;

        CompoundTag compound = new CompoundTag();
        ListTag networkList = new ListTag();
        for (IWorldNetwork network : networks.values()) {
            // Networks with nothing but endpoints in them are of no use to anyone.
            if (network.getNodePositions().isEmpty())
                continue;
            networkList.add(network.save());
        }
        compound.put("networks", networkList);

        ListTag remapped = new ListTag();
        remappedNodes.forEach((key, networkID) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("pos", BlockPos.CODEC, key.pos());
            if (key.face() != null)
                entry.store("face", Direction.CODEC, key.face());
            entry.store("network", UUIDUtil.CODEC, networkID);
            remapped.add(entry);
        });
        compound.put("remapped", remapped);
        return compound;
    }

    private void load() {
        if (savedData == null)
            return;

        ListTag networkList = savedData.getListOrEmpty("networks");
        for (int i = 0; i < networkList.size(); i++) {
            WorldNetwork.load(level, networkList.getCompoundOrEmpty(i));
        }
        TeckleLog.debug("Deserialized {} networks", networks.size());

        ListTag remapped = savedData.getListOrEmpty("remapped");
        for (int i = 0; i < remapped.size(); i++) {
            CompoundTag entry = remapped.getCompoundOrEmpty(i);
            BlockPos pos = entry.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO);
            Direction face = entry.read("face", Direction.CODEC).orElse(null);
            entry.read("network", UUIDUtil.CODEC).ifPresent(id -> remappedNodes.put(new NodeKey(pos, face), id));
        }
        savedData = null;
    }

    public record NodeKey(BlockPos pos, @Nullable Direction face) {
    }
}