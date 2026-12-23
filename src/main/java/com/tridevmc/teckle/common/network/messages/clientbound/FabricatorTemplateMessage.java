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
import com.tridevmc.teckle.common.container.ContainerFabricator;
import com.tridevmc.teckle.common.network.messages.TeckleMessage;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.LogicalSide;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Sends the template of a fabricator, and what it makes, to a player using it.
 */
@RegisteredMessage(channel = "network", destination = LogicalSide.CLIENT)
public class FabricatorTemplateMessage extends TeckleMessage {

    public int containerId;
    public CompoundTag data;

    public FabricatorTemplateMessage() {
    }

    public FabricatorTemplateMessage(int containerId, List<ItemStack> template, HolderLookup.Provider registries) {
        this.containerId = containerId;
        this.data = new CompoundTag();
        this.data.store("template", ItemStack.OPTIONAL_CODEC.listOf(), registries.createSerializationContext(NbtOps.INSTANCE), template);
    }

    @Override
    public void handle(@Nullable Player player) {
        if (player != null && player.containerMenu instanceof ContainerFabricator menu && menu.containerId == containerId) {
            data.read("template", ItemStack.OPTIONAL_CODEC.listOf(), player.registryAccess().createSerializationContext(NbtOps.INSTANCE))
                    .ifPresent(menu::setTemplate);
        }
    }
}
