package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import net.minecraft.world.inventory.Slot;

import java.util.function.Consumer;

/**
 * Slot with something else on top of it, needs to be part of the slot so it doesn't block any clicks.
 */
public class MachineSlot extends InventorySlot {

    private final Consumer<ICompositionScope> overlay;

    public MachineSlot(Slot slot, Consumer<ICompositionScope> overlay) {
        super(slot);
        this.overlay = overlay;
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.e(new Stack(), stack -> {
            super.compose(stack);
            overlay.accept(stack);
        });
    }
}
