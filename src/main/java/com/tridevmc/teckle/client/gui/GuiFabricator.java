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

import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.ItemDisplay;
import com.tridevmc.compound.ui.element.Rect;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.MachineSlot;
import com.tridevmc.teckle.client.gui.element.SlotBox;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.client.gui.element.TeckleSprites;
import com.tridevmc.teckle.common.container.ContainerFabricator;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class GuiFabricator extends ComposedUIContainer<ContainerFabricator> {

    private static final int SLOT_FADE = 0x6CC6C6C6, ITEM_FADE = 0x55A4A4A4;

    public GuiFabricator(ContainerFabricator menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 166), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Row(), row -> {
            row.layout().margin(0, 16, 0, 0);
            row.e(new Grid(3), this::composeTemplate);
            row.e(new Stack(), result -> {
                result.layout().fixedSize(54, 54).contentAlignment(Alignment.CENTER);
                result.e(new Sprite(TeckleSprites.get("fabricator/arrows")), sprite -> sprite.layout().fixedSize(54, 54));
                result.e(new SlotBox(26, 26), box -> box.fillSlot(SlotBox.CONTENT_SLOT,
                        content -> content.e(new ItemDisplay(() -> getMenu().tile.getClientResult(), () -> ""))));
            });
            row.e(new SlotGrid(getMenu().getMachineSlots().subList(9, 18), 3));
        });
    }

    private void composeTemplate(ICompositionScope scope) {
        for (var slot : getMenu().getMachineSlots().subList(0, 9)) {
            scope.e(new MachineSlot(slot, overlay -> composeFadedItem(overlay, () -> getMenu().tile.getTemplates().getItem(slot.index))));
        }
    }

    private void composeFadedItem(ICompositionScope scope, Supplier<ItemStack> item) {
        scope.e(new Rect(SLOT_FADE), fade -> fade.layout().fixedSize(18, 18));
        scope.e(new ItemDisplay(item), element -> element.layout().margin(1));
        scope.e(new Rect(() -> item.get().isEmpty() ? 0 : ITEM_FADE), fade -> fade.layout().fixedSize(16, 16).margin(1));
    }
}
