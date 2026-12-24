package com.tridevmc.teckle.client.gui.element;

import com.mojang.blaze3d.platform.InputConstants;
import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Rect;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

import java.util.function.Supplier;
import javax.annotation.Nullable;

/**
 * Button filled with the current colour, right click to cycle backwards.
 */
public class ColourButton extends CompositeElement {

    private final int width, height;
    private final Supplier<DyeColor> colour;
    private final Supplier<Component> tooltip;
    private final BooleanConsumer onCycle;
    private final Supplier<String> emptyIcon;

    /**
     * @param emptyIcon the icon to show when there's no colour.
     * @param onCycle   called with true if the cycle is reversed.
     */
    public ColourButton(int width, int height, Supplier<DyeColor> colour, Supplier<String> emptyIcon,
                        Supplier<Component> tooltip, BooleanConsumer onCycle) {
        this.width = width;
        this.height = height;
        this.colour = colour;
        this.emptyIcon = emptyIcon;
        this.tooltip = tooltip;
        this.onCycle = onCycle;
    }

    @Override
    public void compose(ICompositionScope scope) {
        // The button only takes left clicks, anything else ends up here.
        scope.onClick(event -> {
            if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT)
                return false;

            onCycle.accept(true);
            return true;
        });

        var button = new Button();
        button.setSprites(() -> null, () -> null, () -> null);
        button.addPressListener((x, y) -> onCycle.accept(false));

        var tooltip = new Tooltip(this.tooltip);
        tooltip.setDelay(0);
        scope.e(tooltip, element -> element.fillSlot(Tooltip.CONTENT_SLOT, content -> content.e(new Stack(), stack -> {
            stack.layout().fixedSize(width, height).contentAlignment(Alignment.CENTER);
            stack.e(new SlotBox(width, height));
            stack.e(new Rect(this::getFill), fill -> fill.layout().fixedSize(width - 2, height - 2));
            stack.e(new Sprite(this::getEmptyIcon), icon -> icon.layout().fixedSize(width - 2, height - 2));
            stack.e(button, area -> area.layout().fixedSize(width, height));
        })));
    }

    private int getFill() {
        return colour.get() == null ? 0 : ColorLerper.Type.SHEEP.getColor(colour.get());
    }

    @Nullable
    private IScreenSprite getEmptyIcon() {
        var icon = colour.get() == null ? emptyIcon.get() : null;
        return icon == null ? null : TeckleSprites.get(icon);
    }
}
