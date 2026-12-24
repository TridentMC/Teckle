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

import com.tridevmc.compound.ui.element.ItemDisplay;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.common.container.ContainerFabricator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiFabricator extends GuiTeckle<ContainerFabricator> {

    // Drawn over the template items to make them look faded.
    private static final int FADE = 0x55FFFFFF;

    public GuiFabricator(ContainerFabricator menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "fabricator", 166);
    }

    @Override
    protected void composeUnderSlots(ICompositionScope panel) {
        var fade = sprite(7, 16, 18, 18).tinted(FADE);
        for (var i = 0; i < 9; i++) {
            var slot = i;
            var x = 7 + i % 3 * 18;
            var y = 16 + i / 3 * 18;
            add(panel, x + 1, y + 1, 16, 16, new ItemDisplay(() -> getMenu().tile.getTemplates().getItem(slot)));
            add(panel, x, y, 18, 18, new Sprite(() -> getMenu().tile.getTemplates().getItem(slot).isEmpty() ? null : fade));
        }
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        add(panel, 79, 34, 16, 16, new ItemDisplay(() -> getMenu().tile.getClientResult(), () -> ""));
    }
}
