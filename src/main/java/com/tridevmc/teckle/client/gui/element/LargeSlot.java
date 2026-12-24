package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Box;
import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import net.minecraft.world.inventory.Slot;

/**
 * Slot with a bigger box around it, used for outputs.
 */
public class LargeSlot extends CompositeElement {

    private static final int SIZE = 26;

    private final Slot slot;

    public LargeSlot(Slot slot) {
        this.slot = slot;
    }

    @Override
    public void compose(ICompositionScope scope) {
        // Hides the border of the regular slot, the box has its own.
        scope.e(new SlotBox(SIZE, SIZE), box -> box.fillSlot(SlotBox.CONTENT_SLOT, content -> content.e(new Box(), window -> {
            window.layout().fixedSize(16, 16).clip();
            window.e(new InventorySlot(slot), element -> element.layout().margin(-1));
        })));
    }
}
