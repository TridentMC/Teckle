package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Tooltip;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

/**
 * Button with an icon and tooltip, both are found using a translation key.
 */
public class IconButton extends CompositeElement {

    private final Supplier<String> key;
    private final Runnable onPress;

    public IconButton(Supplier<String> key, Runnable onPress) {
        this.key = key;
        this.onPress = onPress;
    }

    @Override
    public void compose(ICompositionScope scope) {
        var button = new Button();
        button.setSprites(TeckleSprites.get("widget/button"), TeckleSprites.get("widget/button_highlighted"), TeckleSprites.get("widget/button"));
        button.addPressListener((x, y) -> onPress.run());

        var tooltip = new Tooltip(this::getDescription);
        tooltip.setDelay(0);
        scope.e(tooltip, element -> element.fillSlot(Tooltip.CONTENT_SLOT, content -> content.e(button, icon -> {
            icon.layout().fixedSize(16, 16);
            icon.fillSlot(Button.CONTENT_SLOT, face -> face.e(new Sprite(this::getIcon), sprite -> sprite.layout().fixedSize(14, 14)));
        })));
    }

    private IScreenSprite getIcon() {
        return TeckleSprites.get(key.get().replace('.', '/'));
    }

    private Component getDescription() {
        var title = Component.translatable(key.get()).withStyle(ChatFormatting.BOLD);
        var tooltipKey = key.get() + ".tooltip";
        return Language.getInstance().has(tooltipKey) ? Component.empty().append(title).append("\n").append(Component.translatable(tooltipKey)) : title;
    }
}
