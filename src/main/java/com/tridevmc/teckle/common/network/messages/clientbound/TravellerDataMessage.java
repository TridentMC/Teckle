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

package com.tridevmc.teckle.common.network.messages.clientbound;

import com.tridevmc.compound.network.message.RegisteredMessage;
import com.tridevmc.teckle.client.worldnetwork.ClientTravellerManager;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;

/**
 * Adds or removes travellers and their paths to the client.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.CLIENT)
public class TravellerDataMessage extends TeckleMessage {

    public float travelledDistance = 0F;
    public CompoundTag data;
    public BlockPos current;
    public WorldNetworkPath path;
    public Action action;
    public boolean followPath;

    public TravellerDataMessage() {
    }

    public TravellerDataMessage(Action action, WorldNetworkTraveller traveller) {
        this(action, traveller, false);
    }

    /**
     * @param followPath true if the client should find the traveller's position from the start of its path,
     *                   rather than using its current node.
     */
    public TravellerDataMessage(Action action, WorldNetworkTraveller traveller, boolean followPath) {
        this.action = action;
        this.data = traveller.data;
        this.current = traveller.currentNode.getPosition();
        this.followPath = followPath;
        this.path = traveller.activePath != null ? traveller.activePath : new WorldNetworkPath();
        this.travelledDistance = traveller.travelledDistance;
    }

    @Override
    public void handle(@Nullable Player player) {
        if (action == Action.REGISTER) {
            ClientTravellerManager.register(data, path, followPath ? null : current, travelledDistance);
        } else if (action == Action.UNREGISTER) {
            ClientTravellerManager.removeTraveller(data, true);
        }
    }

    public enum Action {
        REGISTER,
        UNREGISTER,
        REREGISTER
    }
}