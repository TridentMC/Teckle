package com.tridevmc.teckle.client.gui.element;

import com.mojang.blaze3d.platform.InputConstants;
import com.tridevmc.compound.ui.element.Element;
import com.tridevmc.compound.ui.element.IComposableElement;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.layout.Bounds;
import com.tridevmc.compound.ui.layout.Constraints;
import com.tridevmc.compound.ui.layout.LayoutProperties;
import com.tridevmc.compound.ui.layout.Size;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Supplier;

public abstract class MachineButton extends Element implements IComposableElement {

    private final Supplier<Component> tooltip;
    private boolean hovered;

    protected MachineButton(Supplier<Component> tooltip) {
        this.tooltip = tooltip;
    }

    protected abstract void composeContent(ICompositionScope scope);

    /**
     * @return true if the click did something, false otherwise.
     */
    protected abstract boolean onPress(boolean rightClick);

    protected boolean isHovered() {
        return hovered;
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.onMouseEnter(() -> hovered = true);
        scope.onMouseExit(() -> hovered = false);
        scope.onClick(event -> click(event.button()));

        var tooltip = new Tooltip(this.tooltip);
        tooltip.setDelay(0);
        scope.e(tooltip, element -> element.fillSlot(Tooltip.CONTENT_SLOT,
                content -> content.e(new Stack(), this::composeContent)));
    }

    private boolean click(int button) {
        var rightClick = button == InputConstants.MOUSE_BUTTON_RIGHT;
        if (!rightClick && button != InputConstants.MOUSE_BUTTON_LEFT || !onPress(rightClick))
            return false;

        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        return true;
    }

    @Override
    public Size measure(Constraints constraints, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return new Size(constraints.maxWidth(), constraints.maxHeight());
    }

    @Override
    public List<Bounds> place(@Nonnull Bounds bounds, LayoutProperties ownProperties, List<Size> measuredChildren) {
        return List.of(bounds);
    }
}
