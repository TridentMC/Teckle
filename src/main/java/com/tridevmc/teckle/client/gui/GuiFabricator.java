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
import com.tridevmc.teckle.common.container.ContainerFabricator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class GuiFabricator extends GuiTeckle<ContainerFabricator> {

    // Draws the background over the template items, to make them look faded.
    private static final int FADE = 0x55FFFFFF;

    public GuiFabricator(ContainerFabricator menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "fabricator", 166);
    }

    @Override
    protected void composeUnderSlots(ICompositionScope panel) {
        // Real items in the grid are drawn over their templates.
        overlay(panel, (context, x, y, hovered) -> {
            for (int i = 0; i < 9; i++) {
                int column = i % 3;
                int row = i / 3;
                ItemStack template = getMenu().getTemplate(i);
                if (template.isEmpty())
                    continue;

                item(template, x + 8 + column * 18, y + 17 + row * 18);
                blit(x + 7 + column * 18, y + 16 + row * 18, 7, 16, 18, 18, FADE);
            }
        });
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        overlay(panel, (context, x, y, hovered) -> {
            ItemStack result = getMenu().getResult();
            if (!result.isEmpty())
                item(result, x + 79, y + 34);
        });
    }
}