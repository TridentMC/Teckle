package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Spacer;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.ColourButton;
import com.tridevmc.teckle.client.gui.element.IconButton;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.MachineSlot;
import com.tridevmc.teckle.client.gui.element.Selector;
import com.tridevmc.teckle.common.container.ContainerRetriever;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverColourChangeMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverMatchCountMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.RetrieverSelectorModeChangeMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiRetriever extends ComposedUIContainer<ContainerRetriever> {

    public GuiRetriever(ContainerRetriever menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 166), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Row(), row -> {
            row.layout().margin(0, 16, 0, 0).verticalAlignment(Alignment.BOTTOM_CENTER);
            row.e(new Column(), this::composeModes);
            row.e(new Grid(3), this::composeFilter);
            row.e(new ColourButton(9, 9, getMenu()::getColour, () -> "widget/colour/none", () -> null, this::cycleColour));
            // Keeps the slots in the middle.
            row.e(new Spacer(7, 0));
        });
    }

    private void composeModes(ICompositionScope scope) {
        scope.e(new IconButton(() -> getMenu().matchCount() ? "retrievermode.matchcount" : "retrievermode.ignorecount",
                () -> new RetrieverMatchCountMessage(getMenu().tile.getBlockPos(), !getMenu().matchCount()).sendToServer()));
        scope.e(new IconButton(() -> getMenu().useSelector() ? "retrievermode.selector" : "retrievermode.noselector",
                () -> new RetrieverSelectorModeChangeMessage(getMenu().tile.getBlockPos(), !getMenu().useSelector()).sendToServer()));
    }

    private void composeFilter(ICompositionScope scope) {
        for (var slot : getMenu().getMachineSlots()) {
            scope.e(new MachineSlot(slot, overlay -> overlay.e(new Selector(18, 18, () -> isSelected(slot.index)))));
        }
    }

    private boolean isSelected(int slot) {
        return getMenu().useSelector() && getMenu().getSelectorPosition() == slot;
    }

    private void cycleColour(boolean reverse) {
        var colour = ColourHelper.cycleColour(getMenu().getColour(), reverse);
        new RetrieverColourChangeMessage(getMenu().tile.getBlockPos(), colour).sendToServer();
    }
}
