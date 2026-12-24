package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.slot.SlotKey;

/**
 * Box that looks like a slot, can be any size and hold anything.
 */
public class SlotBox extends CompositeElement {

    public static final SlotKey CONTENT_SLOT = new SlotKey("content");

    private final int width, height;

    public SlotBox(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.e(new Stack(), box -> {
            box.layout().fixedSize(width, height).contentAlignment(Alignment.CENTER);
            box.e(new Sprite(TeckleSprites.slot()), sprite -> sprite.layout().fixedSize(width, height));
            scope.slotInto(CONTENT_SLOT, box);
        });
    }
}
