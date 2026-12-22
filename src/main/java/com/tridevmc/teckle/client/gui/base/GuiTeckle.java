package com.tridevmc.teckle.client.gui.base;

import com.mojang.blaze3d.platform.InputConstants;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.compound.ui.screen.IScreenContext;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.common.container.TeckleMenu;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * The base of the machine GUIs, a background texture with slots and widgets placed over it.
 */
public abstract class GuiTeckle<M extends TeckleMenu<?>> extends ComposedUIContainer<M> {

    public static final int WIDTH = 176;
    private static final int TEXTURE_SIZE = 256;

    private final Identifier texture;
    private final int panelHeight;

    protected GuiTeckle(M menu, Inventory inventory, Component title, String textureName, int panelHeight) {
        super(menu, inventory, title);
        this.texture = Identifier.fromNamespaceAndPath("teckle", "textures/gui/" + textureName + ".png");
        this.panelHeight = panelHeight;
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new Stack(), root -> {
            root.layout().fillMax().contentAlignment(Alignment.CENTER);
            root.e(new Stack(), panel -> {
                panel.layout().fixedSize(WIDTH, panelHeight);
                // The background has to be hit testable, so clicking it with an item doesn't drop the item.
                widget(panel, 0, 0, WIDTH, panelHeight, new TeckleWidget((context, x, y, hovered) ->
                        blit(x, y, 0, 0, WIDTH, panelHeight), true));
                composeUnderSlots(panel);
                for (Slot slot : getMenu().slots) {
                    if (!slot.isActive())
                        continue;

                    // Compound moves slots far off screen, vanilla's position is relative to that.
                    int slotX = slot.x - 1;
                    int slotY = slot.y - Integer.MIN_VALUE - 1;
                    panel.e(new TeckleSlot(slot), element -> element.layout().margin(slotX, slotY, 0, 0));
                }
                composeWidgets(panel);
            });
        });
    }

    @Override
    protected boolean isContainerBackground(com.tridevmc.compound.ui.element.IElement element) {
        return element instanceof TeckleWidget || super.isContainerBackground(element);
    }

    /**
     * Add anything that goes over the background but under the slots here.
     */
    protected void composeUnderSlots(ICompositionScope panel) {
    }

    /**
     * Add anything that goes over the background and slots here.
     */
    protected void composeWidgets(ICompositionScope panel) {
    }

    private void widget(ICompositionScope panel, int x, int y, int width, int height, TeckleWidget widget) {
        panel.e(widget, element -> element.layout().fixedSize(width, height).margin(x, y, 0, 0));
    }

    /**
     * Adds decoration covering the whole GUI, positions are relative to the top left of the GUI.
     */
    protected void overlay(ICompositionScope panel, TeckleWidget.Painter painter) {
        widget(panel, 0, 0, WIDTH, panelHeight, new TeckleWidget(painter, false));
    }

    /**
     * Adds a clickable area.
     *
     * @param secondary whether right clicking does anything.
     * @param tooltip   what to show when hovered, null for nothing.
     * @param onClick   called with true if it was a right click.
     */
    protected void button(ICompositionScope panel, int x, int y, int width, int height, TeckleWidget.Painter painter,
                          boolean secondary, @Nullable Supplier<List<Component>> tooltip, BooleanConsumer onClick) {
        TeckleWidget widget = new TeckleWidget((context, widgetX, widgetY, hovered) -> {
            painter.paint(context, widgetX, widgetY, hovered);
            if (hovered && tooltip != null)
                drawTooltip(context, tooltip.get());
        }, true);

        panel.e(widget, element -> {
            element.layout().fixedSize(width, height).margin(x, y, 0, 0);
            element.onClick(event -> {
                boolean rightClick = event.button() == InputConstants.MOUSE_BUTTON_RIGHT;
                if (event.button() != InputConstants.MOUSE_BUTTON_LEFT && !(secondary && rightClick))
                    return false;

                getMc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                onClick.accept(rightClick);
                return true;
            });
        });
    }

    /**
     * Draws a tooltip at the mouse, wrapping it if it doesn't fit on either side.
     */
    private void drawTooltip(IScreenContext context, List<Component> tooltip) {
        int mouseX = (int) context.getMouseX();
        int widest = tooltip.stream().mapToInt(getFont()::width).max().orElse(0);
        int maxWidth = widest;
        if (mouseX + 16 + widest > this.width && mouseX - 16 - widest < 4)
            maxWidth = mouseX > this.width / 2 ? mouseX - 20 : this.width - 16 - mouseX;

        int wrapWidth = maxWidth;
        List<FormattedCharSequence> lines = tooltip.stream()
                .flatMap(line -> getFont().split(line, wrapWidth).stream())
                .toList();
        context.drawProcessorAsTooltip(lines, mouseX, (int) context.getMouseY(), getFont());
    }

    /**
     * Sends a button press to the server's menu.
     */
    protected void press(int buttonId) {
        getMc().gameMode.handleInventoryButtonClick(getMenu().containerId, buttonId);
    }

    /**
     * Draws part of the GUI's texture.
     */
    protected void blit(int x, int y, int u, int v, int width, int height) {
        blit(x, y, u, v, width, height, -1);
    }

    protected void blit(int x, int y, int u, int v, int width, int height, int colour) {
        getActiveGuiGraphics().blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height,
                TEXTURE_SIZE, TEXTURE_SIZE, colour);
    }

    /**
     * Draws part of the GUI's texture tinted the colour of a sheep dyed with the given dye.
     */
    protected void blit(int x, int y, int u, int v, int width, int height, DyeColor colour) {
        blit(x, y, u, v, width, height, ColorLerper.Type.SHEEP.getColor(colour));
    }

    protected void item(ItemStack stack, int x, int y) {
        getActiveGuiGraphics().item(stack, x, y);
    }

    protected void centeredText(Component text, int x, int y) {
        getActiveGuiGraphics().text(getFont(), text, x - getFont().width(text) / 2, y, 0xFF404040, false);
    }
}