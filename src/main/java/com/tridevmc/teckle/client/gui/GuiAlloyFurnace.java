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

package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.common.container.ContainerAlloyFurnace;
import com.tridevmc.teckle.common.tile.TileAlloyFurnace;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAlloyFurnace extends GuiTeckle<ContainerAlloyFurnace> {

    public GuiAlloyFurnace(ContainerAlloyFurnace menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "alloyfurnace", 166);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        overlay(panel, (context, x, y, hovered) -> {
            ContainerAlloyFurnace menu = getMenu();
            int fuelBurnTime = menu.fuelBurnTime.getAsInt();
            if (fuelBurnTime > 0) {
                // Lit.
                int fuelWorth = Math.max(menu.currentFuelWorth.getAsInt(), 1);
                int burnLeft = fuelBurnTime * 13 / fuelWorth;
                blit(x + 19, y + 34 + 12 - burnLeft, 176, 12 - burnLeft, 14, burnLeft + 1);
            }

            int cookTime = menu.cookTime.getAsInt();
            int progress = cookTime == 0 ? 23 : cookTime * 24 / TileAlloyFurnace.COOK_TIME;
            if (progress < 23)
                blit(x + 108, y + 33, 177, 14, 23 - progress, 17);
        });
    }
}