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

package com.tridevmc.teckle.client.worldnetwork;

import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/**
 * Manages all travellers on this client, mostly for visuals.
 */
public class ClientTravellerManager {

    private static final List<UUID> travellersToRemove = new ArrayList<>();
    private static final HashMap<UUID, DummyNetworkTraveller> travellers = new HashMap<>();
    // Reroutes wait for the next tick, when travellers have been drawn exactly as far as they've travelled.
    private static final HashMap<UUID, Runnable> pendingReroutes = new HashMap<>();

    @SubscribeEvent
    public static void onTickEvent(ClientTickEvent.Pre e) {
        Level clientWorld = Minecraft.getInstance().level;
        if (clientWorld == null || Minecraft.getInstance().isPaused())
            return;

        List.copyOf(pendingReroutes.values()).forEach(Runnable::run);
        pendingReroutes.clear();

        // Move the travellers between tiles and increase their travelled distance.
        for (DummyNetworkTraveller traveller : travellers.values()) {
            if (traveller.travelledDistance >= 1) {
                if (traveller.nextNode.isEndpoint() || traveller.nextNode == WorldNetworkNode.NONE) {
                    if (traveller.travelledDistance >= 1.25F)
                        travellersToRemove.add(traveller.getId());
                } else {
                    traveller.travelledDistance -= 1F;
                    traveller.previousNode = traveller.currentNode;
                    traveller.currentNode = traveller.nextNode;
                    traveller.nextNode = traveller.activePath.next();

                    removeFromTile(clientWorld, traveller.previousNode, traveller.data);
                    TileNetworkMember tileAtCur = getTile(clientWorld, traveller.currentNode);
                    if (tileAtCur != null)
                        tileAtCur.getNetworkTile(null).addClientTraveller(traveller);
                }
            }
            traveller.travelledDistance += (1F / 10F);
        }

        // Remove any queued travellers.
        for (UUID id : travellersToRemove) {
            DummyNetworkTraveller traveller = travellers.remove(id);
            if (traveller == null)
                continue;

            removeFromTile(clientWorld, traveller.previousNode, traveller.data);
            removeFromTile(clientWorld, traveller.currentNode, traveller.data);
        }

        travellersToRemove.clear();
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload e) {
        if (e.getLevel().isClientSide()) {
            travellers.clear();
            travellersToRemove.clear();
            pendingReroutes.clear();
        }
    }

    /**
     * Adds a traveller received from the server.
     *
     * @param data              the traveller data.
     * @param path              the path the traveller is following.
     * @param current           where the traveller currently is if the server didn't say where it came from, else null.
     * @param travelledDistance how far the traveller is between nodes.
     */
    public static void register(CompoundTag data, WorldNetworkPath path, @Nullable BlockPos current, float travelledDistance) {
        DummyNetworkTraveller traveller = new DummyNetworkTraveller(data, path);
        if (current == null) {
            traveller.previousNode = path.next();
            traveller.currentNode = path.next();
        } else {
            traveller.previousNode = new WorldNetworkNode(null, new BlockPos(0, -1, 0), null);
            traveller.currentNode = new WorldNetworkNode(null, current, null);
        }
        traveller.nextNode = path.next();
        traveller.travelledDistance = travelledDistance;

        if (travellers.containsKey(traveller.getId())) {
            pendingReroutes.put(traveller.getId(), () -> reroute(traveller));
        } else {
            put(traveller);
        }
    }

    /**
     * The server's position can be a tick ahead or behind, so this carries on from where the traveller was drawn.
     */
    private static void reroute(DummyNetworkTraveller traveller) {
        DummyNetworkTraveller old = travellers.get(traveller.getId());
        if (old != null) {
            BlockPos current = traveller.currentNode.getPosition();
            WorldNetworkNode leavingTo = null;

            if (current.equals(old.currentNode.getPosition())) {
                traveller.travelledDistance = old.travelledDistance;
                traveller.previousNode = old.previousNode;
                leavingTo = old.nextNode;
            } else if (current.equals(old.nextNode.getPosition())) {
                traveller.travelledDistance = old.travelledDistance - 1F;
                traveller.previousNode = old.currentNode;
            } else if (current.equals(old.previousNode.getPosition())) {
                traveller.travelledDistance = old.travelledDistance + 1F;
                leavingTo = old.currentNode;
            }

            if (leavingTo != null && traveller.travelledDistance > 0.5F
                    && !leavingTo.getPosition().equals(traveller.nextNode.getPosition())) {
                traveller.travelledDistance = 1F - traveller.travelledDistance;
                traveller.previousNode = leavingTo;
            }
            removeTraveller(traveller.data, true);
        }
        put(traveller);
    }

    public static void move(CompoundTag data, WorldNetworkPath path, int pathIndex) {
        DummyNetworkTraveller previous = travellers.get(WorldNetworkTraveller.getId(data));
        if (previous == null)
            return;

        path.setIndex(pathIndex);
        DummyNetworkTraveller traveller = new DummyNetworkTraveller(data, path);
        traveller.travelledDistance = previous.travelledDistance;
        if (pathIndex > 0) {
            traveller.previousNode = path.prev();
            traveller.currentNode = path.next();
            traveller.nextNode = path.next();
        }

        pendingReroutes.put(traveller.getId(), () -> reroute(traveller));
    }

    /**
     * Remove a traveller from the manager.
     *
     * @param data      the traveller data
     * @param immediate whether the traveller should be immediately destroyed,
     *                  or if it should enter the queue for the next tick.
     */
    public static void removeTraveller(CompoundTag data, boolean immediate) {
        pendingReroutes.remove(WorldNetworkTraveller.getId(data));
        if (!immediate) {
            travellersToRemove.add(WorldNetworkTraveller.getId(data));
        } else {
            DummyNetworkTraveller traveller = travellers.remove(WorldNetworkTraveller.getId(data));
            Level clientWorld = Minecraft.getInstance().level;
            if (traveller == null || clientWorld == null)
                return;

            removeFromTile(clientWorld, traveller.previousNode, traveller.data);
            removeFromTile(clientWorld, traveller.currentNode, traveller.data);
        }
    }

    /**
     * Add a traveller to the manager.
     *
     * @param value the traveller itself.
     */
    private static void put(DummyNetworkTraveller value) {
        TileNetworkMember tileAtCur = getTile(Minecraft.getInstance().level, value.currentNode);
        if (tileAtCur != null)
            tileAtCur.getNetworkTile(null).addClientTraveller(value);

        travellers.put(value.getId(), value);
    }

    private static void removeFromTile(Level level, WorldNetworkNode node, CompoundTag data) {
        TileNetworkMember tile = getTile(level, node);
        if (tile != null)
            tile.getNetworkTile(null).removeClientTraveller(data);
    }

    @Nullable
    private static TileNetworkMember getTile(Level level, WorldNetworkNode node) {
        if (node == WorldNetworkNode.NONE || !(level.getBlockEntity(node.getPosition()) instanceof TileNetworkMember tile))
            return null;

        return tile.getNetworkTile(null) != null ? tile : null;
    }
}