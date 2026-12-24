/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.Grid;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.ColourButton;
import com.tridevmc.teckle.client.gui.element.IconButton;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.Selector;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.client.gui.element.TeckleSprites;
import com.tridevmc.teckle.common.container.ContainerSortingMachine;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.network.messages.serverbound.SortingMachineColourChangeMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.SortingMachineDefaultRouteChangeMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.SortingMachinePullModeChangeMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.SortingMachineSortModeChangeMessage;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine.DefaultRoute;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class GuiSortingMachine extends ComposedUIContainer<ContainerSortingMachine> {

    public GuiSortingMachine(ContainerSortingMachine menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 242), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Column(), column -> {
            column.layout().margin(0, 5, 0, 0);
            column.e(new Grid(4, 0, 1), compartments -> {
                for (var i = 0; i < 8; i++) {
                    composeCompartment(compartments, i);
                }
            });
            column.e(new Row(), modes -> {
                modes.layout().margin(2, 2, 0, 0).verticalAlignment(Alignment.BOTTOM_CENTER);
                composeModes(modes);
            });
        });
    }

    private void composeCompartment(ICompositionScope scope, int compartment) {
        var slots = getMenu().getMachineSlots().subList(compartment * 6, compartment * 6 + 6);
        scope.e(new Stack(), stack -> {
            stack.layout().fixedSize(40, 61);
            stack.e(new Selector(40, 57, () -> getMenu().getSelectorPosition() == compartment));
            stack.e(new Column(), column -> {
                column.layout().margin(2, 2, 2, 0);
                column.e(new SlotGrid(slots, 2));
                column.e(new ColourButton(36, 5, () -> getMenu().getColour(compartment), () -> "widget/colour/none_wide",
                        () -> getColourName(compartment), reverse -> cycleColour(compartment, reverse)));
            });
        });
    }

    private void composeModes(ICompositionScope scope) {
        scope.e(new IconButton(() -> getMenu().getSortMode().type.getTranslationKey(), this::cycleSortType));
        scope.e(new Sprite(TeckleSprites.get("sortingmachine/arrow")), arrow -> arrow.layout().fixedSize(10, 10).margin(2, 0, 2, 3));
        scope.e(new IconButton(() -> getMenu().getSortMode().getTranslationKey(), this::cycleSortMode));
        scope.e(new ColourButton(9, 9, () -> getMenu().getDefaultRoute().getColour(),
                () -> getMenu().getDefaultRoute().isBlocked() ? "widget/colour/blocked" : "widget/colour/none",
                () -> Component.translatable(getMenu().getDefaultRoute().getName()).withStyle(ChatFormatting.BOLD),
                this::cycleDefaultRoute), route -> route.layout().margin(8, 0, 77, 4));
        if (getMenu().tile.getSource() != null) {
            scope.e(new IconButton(() -> getMenu().getPullMode().getTranslationKey(), this::cyclePullMode),
                    button -> button.layout().margin(0, 0, 0, 4));
        }
    }

    private Component getColourName(int compartment) {
        var colour = getMenu().getColour(compartment);
        return Component.translatable(colour == null ? "tooltip.teckle.colorpicker.none"
                : "item.minecraft.firework_star." + colour.getName());
    }

    private void cycleColour(int compartment, boolean reverse) {
        var colour = ColourHelper.cycleColour(getMenu().getColour(compartment), reverse);
        new SortingMachineColourChangeMessage(getMenu().tile.getBlockPos(), compartment, colour).sendToServer();
    }

    private void cycleSortType() {
        var type = getMenu().getSortMode().type == SortModeType.COMPARTMENT ? SortModeType.SLOT : SortModeType.COMPARTMENT;
        new SortingMachineSortModeChangeMessage(getMenu().tile.getBlockPos(), SortMode.create(type.getDefaultMode())).sendToServer();
    }

    private void cycleSortMode() {
        var type = getMenu().getSortMode().type;
        var mode = getMenu().getSortMode().getID();
        new SortingMachineSortModeChangeMessage(getMenu().tile.getBlockPos(),
                SortMode.create(mode < type.maxID() ? mode + 1 : type.minID())).sendToServer();
    }

    private void cycleDefaultRoute(boolean reverse) {
        var routes = DefaultRoute.values().length;
        var route = (getMenu().getDefaultRoute().getMetadata() + (reverse ? routes - 1 : 1)) % routes;
        new SortingMachineDefaultRouteChangeMessage(getMenu().tile.getBlockPos(), DefaultRoute.byMetadata(route)).sendToServer();
    }

    private void cyclePullMode() {
        var mode = (getMenu().getPullMode().getID() + 1) % PullMode.PULL_MODES.size();
        var sortMode = getMenu().getSortMode().getID();
        // Prevent us from using an invalid pull mode if possible.
        if (mode == PullMode.SINGLE_SWEEP && sortMode != SortMode.COMPARTMENT_FULL_MATCH_SELECTOR
                && sortMode != SortMode.COMPARTMENT_PARTIAL_MATCH_SELECTOR) {
            mode = (mode + 1) % PullMode.PULL_MODES.size();
        }
        new SortingMachinePullModeChangeMessage(getMenu().tile.getBlockPos(), PullMode.create(mode)).sendToServer();
    }
}
