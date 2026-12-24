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

import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.client.gui.element.ColourPicker;
import com.tridevmc.teckle.client.gui.element.IconButton;
import com.tridevmc.teckle.client.gui.element.SelectorHighlight;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.Supplier;

public class GuiSortingMachine extends GuiTeckle<ContainerSortingMachine> {

    public GuiSortingMachine(ContainerSortingMachine menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "sortingmachine", 242);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        for (var i = 0; i < 8; i++) {
            add(panel, 10 + (i & 3) * 40, i > 3 ? 123 : 61, 36, 5, compartmentColour(i));
        }
        // Draw over the items and colour pickers.
        for (var i = 0; i < 8; i++) {
            var compartment = i;
            add(panel, 8 + (i & 3) * 40, i > 3 ? 65 : 5, 40, 57, new SelectorHighlight(sprite(176, 90, 40, 57),
                    () -> getMenu().getSelectorPosition() == compartment));
        }

        add(panel, 10, 134, 16, 16, modeButton(this::getSortTypeIcon,
                () -> title(getMenu().getSortMode().type.getTranslationKey()), this::cycleSortType));
        add(panel, 40, 134, 16, 16, modeButton(this::getSortModeIcon,
                () -> describe(getMenu().getSortMode().getTranslationKey()), this::cycleSortMode));
        add(panel, 64, 137, 9, 9, new ColourPicker(this::getRouteFrame, sprite(231, 1, 7, 7),
                () -> getMenu().getDefaultRoute().getColour(),
                () -> title(getMenu().getDefaultRoute().getName()), this::cycleDefaultRoute));
        if (getMenu().tile.getSource() != null) {
            add(panel, 150, 130, 16, 16, modeButton(this::getPullModeIcon,
                    () -> describe(getMenu().getPullMode().getTranslationKey()), this::cyclePullMode));
        }
    }

    private ColourPicker compartmentColour(int compartment) {
        return new ColourPicker(() -> sprite(176, 5, 36, 5), sprite(177, 1, 34, 3),
                () -> getMenu().getColour(compartment), () -> getColourName(compartment), reverse -> {
            var colour = ColourHelper.cycleColour(getMenu().getColour(compartment), reverse);
            new SortingMachineColourChangeMessage(getTilePos(), compartment, colour).sendToServer();
        });
    }

    private Component getColourName(int compartment) {
        var colour = getMenu().getColour(compartment);
        return Component.translatable(colour == null ? "tooltip.teckle.colorpicker.none"
                : "item.minecraft.firework_star." + colour.getName());
    }

    private IconButton modeButton(Supplier<IScreenSprite> icon, Supplier<Component> tooltip, Runnable onPress) {
        return new IconButton(sprite(176, 10, 16, 16), sprite(192, 10, 16, 16), icon, tooltip, onPress);
    }

    private IScreenSprite getSortTypeIcon() {
        var icon = getMenu().getSortMode().getSortModeType().textureOffset();
        return sprite(icon.x, icon.y, 16, 16);
    }

    private IScreenSprite getSortModeIcon() {
        var mode = getMenu().getSortMode();
        var icon = mode.getSortModeType().textureOffset();
        var offset = mode.type == SortModeType.SLOT ? (mode.getID() - 2) * 16 : mode.getID() * 16 + 16;
        return sprite(icon.x, icon.y + offset, 16, 16);
    }

    private IScreenSprite getPullModeIcon() {
        var icon = getMenu().getPullMode().textureOffset();
        return sprite(icon.x, icon.y, 16, 16);
    }

    private IScreenSprite getRouteFrame() {
        var route = getMenu().getDefaultRoute();
        if (route.isColoured())
            return sprite(230, 0, 9, 9);
        return sprite(route.isBlocked() ? 221 : 212, 0, 9, 9);
    }

    private void cycleSortType() {
        var type = getMenu().getSortMode().type == SortModeType.COMPARTMENT ? SortModeType.SLOT : SortModeType.COMPARTMENT;
        new SortingMachineSortModeChangeMessage(getTilePos(), SortMode.create(type.getDefaultMode())).sendToServer();
    }

    private void cycleSortMode() {
        var type = getMenu().getSortMode().type;
        var mode = getMenu().getSortMode().getID();
        new SortingMachineSortModeChangeMessage(getTilePos(),
                SortMode.create(mode < type.maxID() ? mode + 1 : type.minID())).sendToServer();
    }

    private void cycleDefaultRoute(boolean reverse) {
        var routes = DefaultRoute.values().length;
        var route = (getMenu().getDefaultRoute().getMetadata() + (reverse ? routes - 1 : 1)) % routes;
        new SortingMachineDefaultRouteChangeMessage(getTilePos(), DefaultRoute.byMetadata(route)).sendToServer();
    }

    private void cyclePullMode() {
        var mode = (getMenu().getPullMode().getID() + 1) % PullMode.PULL_MODES.size();
        var sortMode = getMenu().getSortMode().getID();
        // Prevent us from using an invalid pull mode if possible.
        if (mode == PullMode.SINGLE_SWEEP && sortMode != SortMode.COMPARTMENT_FULL_MATCH_SELECTOR
                && sortMode != SortMode.COMPARTMENT_PARTIAL_MATCH_SELECTOR) {
            mode = (mode + 1) % PullMode.PULL_MODES.size();
        }
        new SortingMachinePullModeChangeMessage(getTilePos(), PullMode.create(mode)).sendToServer();
    }
}
