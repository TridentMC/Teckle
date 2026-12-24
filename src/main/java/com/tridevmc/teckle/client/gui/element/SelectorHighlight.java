package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.sprite.IScreenSprite;

import java.util.function.BooleanSupplier;

public class SelectorHighlight extends Sprite {

    public SelectorHighlight(IScreenSprite sprite, BooleanSupplier selected) {
        super(() -> selected.getAsBoolean() ? sprite : null);
    }

    @Override
    public boolean isHitTestable() {
        return false;
    }
}
