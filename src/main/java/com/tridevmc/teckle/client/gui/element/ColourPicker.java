package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;

import java.util.function.Supplier;

public class ColourPicker extends MachineButton {

    private final Supplier<IScreenSprite> frame;
    private final GuiSprite fill;
    private final Supplier<DyeColor> colour;
    private final BooleanConsumer onCycle;

    /**
     * @param onCycle called with true if the cycle is reversed.
     */
    public ColourPicker(Supplier<IScreenSprite> frame, GuiSprite fill, Supplier<DyeColor> colour,
                        Supplier<Component> tooltip, BooleanConsumer onCycle) {
        super(tooltip);
        this.frame = frame;
        this.fill = fill;
        this.colour = colour;
        this.onCycle = onCycle;
    }

    @Override
    protected void composeContent(ICompositionScope scope) {
        scope.e(new Sprite(frame));
        scope.e(new Sprite(this::getFill), element -> element.layout().margin(1));
    }

    private IScreenSprite getFill() {
        return colour.get() == null ? null : fill.tinted(colour.get());
    }

    @Override
    protected boolean onPress(boolean rightClick) {
        onCycle.accept(rightClick);
        return true;
    }
}
