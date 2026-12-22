package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.common.container.ContainerRetriever;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.function.BooleanSupplier;

public class GuiRetriever extends GuiTeckle<ContainerRetriever> {

    public GuiRetriever(ContainerRetriever menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "retriever", 166);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        overlay(panel, (context, x, y, hovered) -> {
            if (getMenu().useSelector()) {
                int position = getMenu().getSelectorPosition();
                blit(x + 61 + (position % 3) * 18, y + 16 + (position / 3) * 18, 176, 57, 18, 18);
            }
        });

        button(panel, 115, 61, 9, 9, (context, x, y, hovered) -> {
            blit(x, y, 176, 0, 9, 9);
            DyeColor colour = getMenu().getColour();
            if (colour != null)
                blit(x + 1, y + 1, 186, 1, 7, 7, colour);
        }, true, null, mouseButton -> press(mouseButton == 1
                ? ContainerRetriever.PREVIOUS_COLOUR_BUTTON : ContainerRetriever.NEXT_COLOUR_BUTTON));

        toggle(panel, 45, 38, 41, () -> getMenu().matchCount(), "matchcount", "ignorecount",
                ContainerRetriever.MATCH_COUNT_BUTTON);
        toggle(panel, 45, 54, 25, () -> getMenu().useSelector(), "selector", "noselector",
                ContainerRetriever.SELECTOR_BUTTON);
    }

    private void toggle(ICompositionScope panel, int x, int y, int iconV, BooleanSupplier enabled,
                        String enabledKey, String disabledKey, int buttonId) {
        button(panel, x, y, 16, 16, (context, widgetX, widgetY, hovered) -> {
            blit(widgetX, widgetY, hovered ? 192 : 176, 9, 16, 16);
            blit(widgetX, widgetY, enabled.getAsBoolean() ? 192 : 176, iconV, 16, 16);
        }, false, () -> {
            String key = "retrievermode." + (enabled.getAsBoolean() ? enabledKey : disabledKey);
            return List.of(Component.translatable(key).withStyle(ChatFormatting.BOLD),
                    Component.translatable(key + ".tooltip"));
        }, mouseButton -> press(buttonId));
    }
}