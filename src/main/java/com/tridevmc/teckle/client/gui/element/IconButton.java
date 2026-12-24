package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public class IconButton extends MachineButton {

    private final IScreenSprite background, highlighted;
    private final Supplier<IScreenSprite> icon;
    private final Runnable onPress;

    public IconButton(IScreenSprite background, IScreenSprite highlighted, Supplier<IScreenSprite> icon,
                      Supplier<Component> tooltip, Runnable onPress) {
        super(tooltip);
        this.background = background;
        this.highlighted = highlighted;
        this.icon = icon;
        this.onPress = onPress;
    }

    @Override
    protected void composeContent(ICompositionScope scope) {
        scope.e(new Sprite(() -> isHovered() ? highlighted : background));
        scope.e(new Sprite(icon));
    }

    @Override
    protected boolean onPress(boolean rightClick) {
        if (rightClick)
            return false;

        onPress.run();
        return true;
    }
}
