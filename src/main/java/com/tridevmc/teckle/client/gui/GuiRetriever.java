package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.client.gui.element.ColourPicker;
import com.tridevmc.teckle.client.gui.element.IconButton;
import com.tridevmc.teckle.client.gui.element.SelectorHighlight;
import com.tridevmc.teckle.common.container.ContainerRetriever;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverColourChangeMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverMatchCountMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverSelectorModeChangeMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.BooleanSupplier;

public class GuiRetriever extends GuiTeckle<ContainerRetriever> {

    public GuiRetriever(ContainerRetriever menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "retriever", 166);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        for (var i = 0; i < 9; i++) {
            var slot = i;
            add(panel, 61 + i % 3 * 18, 16 + i / 3 * 18, 18, 18, new SelectorHighlight(sprite(176, 57, 18, 18),
                    () -> getMenu().useSelector() && getMenu().getSelectorPosition() == slot));
        }

        add(panel, 115, 61, 9, 9, new ColourPicker(() -> sprite(176, 0, 9, 9), sprite(186, 1, 7, 7),
                getMenu()::getColour, () -> null, this::cycleColour));
        add(panel, 45, 38, 16, 16, toggle(41, getMenu()::matchCount, "matchcount", "ignorecount",
                () -> new RetrieverMatchCountMessage(getTilePos(), !getMenu().matchCount()).sendToServer()));
        add(panel, 45, 54, 16, 16, toggle(25, getMenu()::useSelector, "selector", "noselector",
                () -> new RetrieverSelectorModeChangeMessage(getTilePos(), !getMenu().useSelector()).sendToServer()));
    }

    private void cycleColour(boolean reverse) {
        var colour = ColourHelper.cycleColour(getMenu().getColour(), reverse);
        new RetrieverColourChangeMessage(getTilePos(), colour).sendToServer();
    }

    private IconButton toggle(int iconV, BooleanSupplier enabled, String enabledKey, String disabledKey, Runnable onPress) {
        return new IconButton(sprite(176, 9, 16, 16), sprite(192, 9, 16, 16),
                () -> sprite(enabled.getAsBoolean() ? 192 : 176, iconV, 16, 16),
                () -> describe("retrievermode." + (enabled.getAsBoolean() ? enabledKey : disabledKey)), onPress);
    }
}
