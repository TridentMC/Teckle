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

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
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
        add(panel, 19, 34, 14, 13, new Sprite(this::getFlame));
        add(panel, 108, 33, 23, 17, new Sprite(this::getProgress));
    }

    private IScreenSprite getFlame() {
        var fuelBurnTime = getMenu().fuelBurnTime.getAsInt();
        if (fuelBurnTime <= 0)
            return null;

        var fuelWorth = Math.max(getMenu().currentFuelWorth.getAsInt(), 1);
        var burnLeft = Math.min(fuelBurnTime * 13 / fuelWorth, 12);
        return sprite(176, 0, 14, 13).crop(0, 12 - burnLeft, 14, burnLeft + 1);
    }

    private IScreenSprite getProgress() {
        var cookTime = getMenu().cookTime.getAsInt();
        var progress = cookTime == 0 ? 23 : cookTime * 24 / TileAlloyFurnace.COOK_TIME;
        return progress < 23 ? sprite(177, 14, 23 - progress, 17) : null;
    }
}
