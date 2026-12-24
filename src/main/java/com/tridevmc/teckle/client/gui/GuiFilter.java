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

import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Spacer;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.ColourButton;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.common.container.ContainerFilter;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.network.messages.serverbound.FilterColourChangeMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiFilter extends ComposedUIContainer<ContainerFilter> {

    public GuiFilter(ContainerFilter menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 166), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Row(), row -> {
            row.layout().margin(0, 16, 0, 0).verticalAlignment(Alignment.BOTTOM_CENTER);
            // Keeps the slots in the middle.
            row.e(new Spacer(9, 0));
            row.e(new SlotGrid(getMenu().getMachineSlots(), 3));
            row.e(new ColourButton(9, 9, getMenu()::getColour, () -> "widget/colour/none", () -> null, this::cycleColour));
        });
    }

    private void cycleColour(boolean reverse) {
        var colour = ColourHelper.cycleColour(getMenu().getColour(), reverse);
        new FilterColourChangeMessage(getMenu().tile.getBlockPos(), colour).sendToServer();
    }
}
