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

package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.tile.TileFilter;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;

import javax.annotation.Nullable;
import java.util.function.IntSupplier;

public class ContainerFilter extends TeckleMenu<TileFilter> {

    public static final int NEXT_COLOUR_BUTTON = 0;
    public static final int PREVIOUS_COLOUR_BUTTON = 1;

    private final IntSupplier colour;

    public ContainerFilter(int containerId, Inventory inventory, TileFilter tile) {
        super(TeckleObjects.menuFilter.get(), containerId, inventory, tile);

        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.getFilterData().getHandler(), j + i * 3, 62 + j * 18, 17 + i * 18);
            }
        }

        addPlayerSlots(inventory, 84);

        this.colour = sync(() -> tile.colour == null ? -1 : tile.colour.getId());
    }

    @Nullable
    public DyeColor getColour() {
        return colour.getAsInt() < 0 ? null : DyeColor.byId(colour.getAsInt());
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId != NEXT_COLOUR_BUTTON && buttonId != PREVIOUS_COLOUR_BUTTON)
            return false;

        tile.setColour(ColourHelper.cycleColour(tile.colour, buttonId == PREVIOUS_COLOUR_BUTTON));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}