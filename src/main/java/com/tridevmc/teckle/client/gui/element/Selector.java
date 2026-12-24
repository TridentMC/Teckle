package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.scope.ICompositionScope;

import java.util.function.BooleanSupplier;

/**
 * Outline that goes around whatever is currently selected.
 */
public class Selector extends CompositeElement {

    private final int width, height;
    private final BooleanSupplier selected;

    public Selector(int width, int height, BooleanSupplier selected) {
        this.width = width;
        this.height = height;
        this.selected = selected;
    }

    @Override
    public void compose(ICompositionScope scope) {
        var outline = TeckleSprites.get("widget/selector");
        scope.e(new Sprite(() -> selected.getAsBoolean() ? outline : null), sprite -> sprite.layout().fixedSize(width, height));
    }
}
