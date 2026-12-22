package com.tridevmc.teckle.client.gui.base;

import com.tridevmc.compound.ui.element.PrimitiveElement;
import com.tridevmc.compound.ui.layout.Bounds;
import com.tridevmc.compound.ui.layout.Constraints;
import com.tridevmc.compound.ui.layout.LayoutProperties;
import com.tridevmc.compound.ui.layout.Size;
import com.tridevmc.compound.ui.screen.IScreenContext;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Used to draw parts of machine guis.
 */
public class TeckleWidget extends PrimitiveElement {

    private final Painter painter;
    private final boolean clickable;

    /**
     * @param clickable if false, clicks and hovers go to the slots underneath instead.
     */
    public TeckleWidget(Painter painter, boolean clickable) {
        this.painter = painter;
        this.clickable = clickable;
    }

    @Override
    public Size measure(Constraints constraints, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return new Size(constraints.maxWidth(), constraints.maxHeight());
    }

    @Override
    public boolean isHitTestable() {
        return clickable;
    }

    @Override
    protected void drawElement(IScreenContext context, @Nonnull Bounds bounds) {
        painter.paint(context, bounds.x(), bounds.y(),
                bounds.contains((int) context.getMouseX(), (int) context.getMouseY()));
    }

    public interface Painter {
        void paint(IScreenContext context, int x, int y, boolean hovered);
    }
}