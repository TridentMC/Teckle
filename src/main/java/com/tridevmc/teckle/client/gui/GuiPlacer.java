package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.common.container.ContainerPlacer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiPlacer extends ComposedUIContainer<ContainerPlacer> {

    public GuiPlacer(ContainerPlacer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 166), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT,
                content -> content.e(new SlotGrid(getMenu().getMachineSlots(), 3), grid -> grid.layout().margin(0, 16, 0, 0))));
    }
}
