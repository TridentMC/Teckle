package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Box;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.state.State;

/**
 * Progress bar made from two sprites, the filled one gets revealed over the empty one.
 */
public class SpriteProgress extends CompositeElement {

    private final String empty, filled;
    private final int width, height;
    private final boolean vertical;
    private final State<Integer> revealed = State.of(0);

    /**
     * @param vertical true to fill from the bottom to the top, false to fill from left to right.
     */
    public SpriteProgress(String empty, String filled, int width, int height, boolean vertical) {
        this.empty = empty;
        this.filled = filled;
        this.width = width;
        this.height = height;
        this.vertical = vertical;
    }

    /**
     * @param pixels how much of the filled sprite to show.
     */
    public void setRevealed(int pixels) {
        revealed.set(Math.clamp(pixels, 0, vertical ? height : width));
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.bind(revealed);

        var hiddenWidth = vertical ? 0 : width - revealed.get();
        var hiddenHeight = vertical ? height - revealed.get() : 0;
        scope.e(new Stack(), stack -> {
            stack.layout().fixedSize(width, height);
            stack.e(new Sprite(TeckleSprites.get(empty)), sprite -> sprite.layout().fixedSize(width, height));
            stack.e(new Box(), window -> {
                window.layout().fixedSize(width - hiddenWidth, height - hiddenHeight).margin(0, hiddenHeight, 0, 0).clip();
                window.e(new Sprite(TeckleSprites.get(filled)), sprite -> sprite.layout().margin(0, -hiddenHeight, -hiddenWidth, 0));
            });
        });
    }
}
