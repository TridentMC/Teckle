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

package com.tridevmc.teckle.common.worldnetwork.item;

import com.tridevmc.teckle.api.IWorldNetwork;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.HashSet;
import java.util.Set;

public class ItemNetworkEndpoint extends WorldNetworkEndpoint {

    private final Set<ItemResource> refusedItems = new HashSet<>();
    private long refusedTick = -1;

    public ItemNetworkEndpoint(IWorldNetwork network, BlockPos pos, Direction capabilityFace) {
        super(network, pos, capabilityFace);
    }

    @Override
    public boolean inject(WorldNetworkTraveller traveller, Direction from) {
        ResourceHandler<ItemResource> itemHandler = ItemHandlers.getTarget(getNetwork().getLevel(), getPosition(), from);
        if (itemHandler == null)
            return false;

        ItemStack remaining = ItemHandlers.insert(itemHandler, traveller.getStack(), false);
        if (!remaining.isEmpty())
            traveller.setStack(remaining);
        return remaining.isEmpty();
    }

    private boolean canInject(WorldNetworkTraveller traveller, Direction from) {
        ResourceHandler<ItemResource> itemHandler = ItemHandlers.getTarget(getNetwork().getLevel(), getPosition(), from);
        if (itemHandler == null)
            return false;

        ItemStack stack = traveller.getStack();
        if (ItemHandlers.insert(itemHandler, stack, true).getCount() != stack.getCount())
            return true;

        refusedItems.add(ItemResource.of(stack));
        return false;
    }

    @Override
    public boolean canAcceptTraveller(WorldNetworkTraveller traveller, Direction from) {
        long tick = getNetwork().getLevel().getGameTime();
        if (refusedTick != tick) {
            refusedTick = tick;
            refusedItems.clear();
        }
        return !refusedItems.contains(ItemResource.of(traveller.getStack()))
                && super.canAcceptTraveller(traveller, from) && canInject(traveller, from);
    }
}