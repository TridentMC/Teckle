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
import com.tridevmc.teckle.common.container.ContainerFilter;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

public class GuiFilter extends GuiTeckle<ContainerFilter> {

    public GuiFilter(ContainerFilter menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "filter", 166);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        button(panel, 115, 61, 9, 9, (context, x, y, hovered) -> {
            blit(x, y, 176, 0, 9, 9);
            DyeColor colour = getMenu().getColour();
            if (colour != null)
                blit(x + 1, y + 1, 186, 1, 7, 7, colour);
        }, true, null, mouseButton -> press(mouseButton == 1
                ? ContainerFilter.PREVIOUS_COLOUR_BUTTON : ContainerFilter.NEXT_COLOUR_BUTTON));
    }
}