package com.tridevmc.teckle.client.gui.base;

import com.tridevmc.compound.ui.element.IComposableElement;
import com.tridevmc.compound.ui.element.IElement;
import com.tridevmc.compound.ui.element.IPrimitiveElement;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.client.gui.element.GuiSprite;
import com.tridevmc.teckle.client.gui.element.TeckleSlot;
import com.tridevmc.teckle.common.container.TeckleMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public abstract class GuiTeckle<M extends TeckleMenu<?>> extends ComposedUIContainer<M> {

    public static final int WIDTH = 176;

    private final Identifier texture;
    private final int panelHeight;
    private Stack panel;

    protected GuiTeckle(M menu, Inventory inventory, Component title, String textureName, int panelHeight) {
        super(menu, inventory, title);
        this.texture = Identifier.fromNamespaceAndPath("teckle", "textures/gui/" + textureName + ".png");
        this.panelHeight = panelHeight;
    }

    @Override
    protected void compose(ICompositionScope scope) {
        panel = new Stack();
        scope.e(new Stack(), root -> {
            root.layout().fillMax().contentAlignment(Alignment.CENTER);
            root.e(panel, panel -> {
                panel.layout().fixedSize(WIDTH, panelHeight);
                add(panel, 0, 0, WIDTH, panelHeight, new Sprite(sprite(0, 0, WIDTH, panelHeight)));
                composeUnderSlots(panel);
                composeSlots(panel);
                composeWidgets(panel);
            });
        });
    }

    private void composeSlots(ICompositionScope panel) {
        for (var slot : getMenu().slots) {
            if (!slot.isActive())
                continue;

            // Compound moves slots off screen, undo that so vanilla knows where they are.
            var slotX = slot.x - 1;
            var slotY = slot.y - Integer.MIN_VALUE - 1;
            panel.e(new TeckleSlot(slot), element -> element.layout().margin(slotX, slotY, 0, 0));
        }
    }

    // Clicking the background drops the held item if this isn't here.
    @Override
    protected boolean isContainerBackground(IElement element) {
        return element == panel || super.isContainerBackground(element);
    }

    protected void composeUnderSlots(ICompositionScope panel) {
    }

    protected void composeWidgets(ICompositionScope panel) {
    }

    protected void add(ICompositionScope panel, int x, int y, int width, int height, IPrimitiveElement element) {
        panel.e(element, scope -> scope.layout().fixedSize(width, height).margin(x, y, 0, 0));
    }

    protected void add(ICompositionScope panel, int x, int y, int width, int height, IComposableElement element) {
        panel.e(element, scope -> scope.layout().fixedSize(width, height).margin(x, y, 0, 0));
    }

    protected GuiSprite sprite(int u, int v, int width, int height) {
        return new GuiSprite(texture, u, v, width, height);
    }

    protected BlockPos getTilePos() {
        return getMenu().tile.getBlockPos();
    }

    protected static Component title(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.BOLD);
    }

    protected static Component describe(String key) {
        return Component.empty().append(title(key)).append("\n").append(Component.translatable(key + ".tooltip"));
    }
}
