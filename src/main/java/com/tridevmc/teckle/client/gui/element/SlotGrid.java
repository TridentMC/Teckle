package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public class SlotGrid extends CompositeElement {

    private final List<Slot> slots;
    private final int columns;

    public SlotGrid(List<Slot> slots, int columns) {
        this.slots = slots;
        this.columns = columns;
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.e(new Grid(columns), grid -> slots.forEach(slot -> grid.e(new InventorySlot(slot))));
    }
}
