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

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.HashMap;

public class DropActions {
    public static final HashMap<String, IDropAction> ACTIONS = new HashMap<>();
    public static final String ITEMSTACK_ID = "itemstack";
    public static final IDropAction ITEMSTACK = traveller -> {
        Level level = traveller.network.getLevel();
        BlockPos nodePos = traveller.currentNode.getPosition();
        ItemStack stack = traveller.getStack();
        if (!stack.isEmpty()) {
            level.addFreshEntity(new ItemEntity(level, nodePos.getX(), nodePos.getY(), nodePos.getZ(), stack));
        }
        traveller.setStack(ItemStack.EMPTY);
    };

    static {
        ACTIONS.put(ITEMSTACK_ID, ITEMSTACK);
    }
}