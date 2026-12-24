package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.Panel;
import com.tridevmc.compound.ui.element.Spacer;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.slot.SlotKey;
import com.tridevmc.teckle.common.container.TeckleMenu;

/**
 * Panel in the middle of the screen, has the machine's content on top and the player's inventory at the bottom.
 */
public class MachinePanel extends CompositeElement {

    public static final SlotKey CONTENT_SLOT = new SlotKey("content");

    private static final int WIDTH = 176, INVENTORY_HEIGHT = 83;

    private final TeckleMenu<?> menu;
    private final int height;

    public MachinePanel(TeckleMenu<?> menu, int height) {
        this.menu = menu;
        this.height = height;
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.e(new Stack(), root -> {
            root.layout().fillMax().contentAlignment(Alignment.CENTER);
            root.e(new Panel(), panel -> {
                panel.layout().fixedSize(WIDTH, height);
                panel.fillSlot(Panel.CONTENT_SLOT, content -> content.e(new Column(), column -> {
                    column.layout().horizontalAlignment(Alignment.CENTER);
                    column.e(new Stack(), machine -> {
                        machine.layout().fixedSize(WIDTH, height - INVENTORY_HEIGHT).contentAlignment(Alignment.TOP_CENTER);
                        scope.slotInto(CONTENT_SLOT, machine);
                    });
                    column.e(new SlotGrid(menu.getPlayerSlots().subList(0, 27), 9));
                    column.e(new Spacer(0, 4));
                    column.e(new SlotGrid(menu.getPlayerSlots().subList(27, 36), 9));
                }));
            });
        });
    }
}
