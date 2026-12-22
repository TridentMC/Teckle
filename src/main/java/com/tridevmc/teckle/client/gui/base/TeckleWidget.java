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
 * A piece of a machine's GUI that draws itself with whatever it's given.
 */
public class TeckleWidget extends PrimitiveElement {

    private final Painter painter;
    private final boolean clickable;

    /**
     * @param clickable false for decoration, so clicks and hovers pass through to the slots underneath.
     */
    public TeckleWidget(Painter painter, boolean clickable) {
        this.painter = painter;
        this.clickable = clickable;
    }

    @Override
    public Size measure(Constraints constraints, LayoutProperties ownProperties, List<Size> measuredChildren) {
        // Widgets are always given a fixed size.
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