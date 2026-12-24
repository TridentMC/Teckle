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

import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Spacer;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.LargeSlot;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.client.gui.element.SpriteProgress;
import com.tridevmc.teckle.common.container.ContainerAlloyFurnace;
import com.tridevmc.teckle.common.tile.TileAlloyFurnace;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiAlloyFurnace extends ComposedUIContainer<ContainerAlloyFurnace> {

    private final SpriteProgress flame = new SpriteProgress("alloyfurnace/flame", "alloyfurnace/flame_lit", 14, 14, true);
    private final SpriteProgress arrow = new SpriteProgress("alloyfurnace/arrow", "alloyfurnace/arrow_lit", 23, 17, false);

    public GuiAlloyFurnace(ContainerAlloyFurnace menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 166), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Row(), row -> {
            row.layout().margin(8, 14, 0, 0).verticalAlignment(Alignment.CENTER);
            row.e(new Column(), this::composeFuel);
            row.e(new Spacer(8, 0));
            row.e(new SlotGrid(getMenu().getMachineSlots().subList(0, TileAlloyFurnace.INPUT_SLOTS), 3));
            row.e(new Spacer(11, 0));
            row.e(arrow, element -> element.layout().margin(0, 1, 0, 0));
            row.e(new Spacer(10, 0));
            row.e(new LargeSlot(getMenu().getSlot(TileAlloyFurnace.OUTPUT_SLOT)));
        });
    }

    private void composeFuel(ICompositionScope scope) {
        scope.e(new Spacer(0, 20));
        scope.e(flame, element -> element.layout().margin(2, 0, 2, 2));
        scope.e(new InventorySlot(getMenu(), TileAlloyFurnace.FUEL_SLOT));
    }

    @Override
    public void containerTick() {
        super.containerTick();
        flame.setRevealed(getFlameHeight());
        arrow.setRevealed(getArrowWidth());
    }

    private int getFlameHeight() {
        var fuelBurnTime = getMenu().fuelBurnTime.getAsInt();
        if (fuelBurnTime <= 0)
            return 0;

        var fuelWorth = Math.max(getMenu().currentFuelWorth.getAsInt(), 1);
        // The bottom row of the flame is always empty.
        return Math.min(fuelBurnTime * 13 / fuelWorth, 12) + 2;
    }

    private int getArrowWidth() {
        // Counts down while it's smelting.
        var cookTime = getMenu().cookTime.getAsInt();
        return cookTime == 0 ? 0 : 23 - cookTime * 24 / TileAlloyFurnace.COOK_TIME;
    }
}
