package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.PrimitiveElement;
import com.tridevmc.compound.ui.layout.Bounds;
import com.tridevmc.compound.ui.layout.Constraints;
import com.tridevmc.compound.ui.layout.LayoutProperties;
import com.tridevmc.compound.ui.layout.Size;
import com.tridevmc.compound.ui.screen.IScreenContext;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class CentredText extends PrimitiveElement {

    private final Supplier<Component> text;
    private final IntSupplier colour;
    private final boolean shadow;

    public CentredText(Supplier<Component> text) {
        this(text, () -> 0x404040, false);
    }

    public CentredText(Supplier<Component> text, IntSupplier colour, boolean shadow) {
        this.text = text;
        this.colour = colour;
        this.shadow = shadow;
    }

    @Override
    public Size measure(Constraints constraints, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return new Size(constraints.maxWidth(), constraints.maxHeight());
    }

    @Override
    protected void drawElement(IScreenContext context, @Nonnull Bounds bounds) {
        var font = context.getFont();
        var coloured = text.get().copy().withColor(colour.getAsInt());
        var x = bounds.x() + bounds.width() / 2 - font.width(coloured) / 2;
        var y = bounds.y() + (bounds.height() - font.lineHeight) / 2;
        if (shadow) {
            context.drawTextWithShadow(coloured, x, y);
        } else {
            context.drawText(coloured, x, y);
        }
    }
}
