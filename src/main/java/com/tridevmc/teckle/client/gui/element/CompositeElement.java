package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Element;
import com.tridevmc.compound.ui.element.IComposableElement;
import com.tridevmc.compound.ui.layout.Bounds;
import com.tridevmc.compound.ui.layout.Constraints;
import com.tridevmc.compound.ui.layout.LayoutProperties;
import com.tridevmc.compound.ui.layout.Size;

import java.util.List;
import javax.annotation.Nonnull;

/**
 * Composed from a single root element, takes on the size of it.
 */
public abstract class CompositeElement extends Element implements IComposableElement {

    @Override
    public Size measure(Constraints constraints, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return measuredChildren.getFirst();
    }

    @Override
    public List<Bounds> place(@Nonnull Bounds bounds, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return List.of(bounds);
    }
}
