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
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.common.container.ContainerSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import org.joml.Vector2i;

import java.util.List;

public class GuiSortingMachine extends GuiTeckle<ContainerSortingMachine> {

    public GuiSortingMachine(ContainerSortingMachine menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "sortingmachine", 242);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        for (int i = 0; i < 8; i++) {
            compartmentColour(panel, i);
        }
        // Goes over the items and the top of the colour pickers.
        overlay(panel, (context, x, y, hovered) -> {
            int selector = getMenu().getSelectorPosition();
            if (selector != -1)
                blit(x + 8 + (selector & 3) * 40, y + (selector > 3 ? 65 : 5), 176, 90, 40, 57);
        });
        sortTypeSelector(panel);
        sortModeSelector(panel);
        defaultRouteSelector(panel);
        if (getMenu().tile.getSource() != null) {
            pullModeSelector(panel);
        }
    }

    private void compartmentColour(ICompositionScope panel, int compartment) {
        int x = 10 + (compartment & 3) * 40;
        int y = 61 + (compartment > 3 ? 62 : 0);
        button(panel, x, y, 36, 5, (context, widgetX, widgetY, hovered) -> {
            blit(widgetX, widgetY, 176, 5, 36, 5);
            DyeColor colour = getMenu().getColour(compartment);
            if (colour != null)
                blit(widgetX + 1, widgetY + 1, 177, 1, 34, 3, colour);
        }, true, () -> {
            DyeColor colour = getMenu().getColour(compartment);
            return List.of(colour == null
                    ? Component.translatable("tooltip.teckle.colorpicker.none")
                    : Component.translatable("item.minecraft.firework_star." + colour.getName()));
        }, rightClick -> press(compartment * 2 + (rightClick ? 1 : 0)));
    }

    private void sortTypeSelector(ICompositionScope panel) {
        button(panel, 10, 134, 16, 16, (context, x, y, hovered) -> {
            blit(x, y, hovered ? 192 : 176, 10, 16, 16);
            Vector2i icon = getMenu().getSortMode().getSortModeType().textureOffset();
            blit(x, y, icon.x, icon.y, 16, 16);
        }, false, () -> List.of(Component.translatable(getMenu().getSortMode().type.getTranslationKey())
                .withStyle(ChatFormatting.BOLD)), rightClick -> press(ContainerSortingMachine.SORT_TYPE_BUTTON));
    }

    private void sortModeSelector(ICompositionScope panel) {
        button(panel, 40, 134, 16, 16, (context, x, y, hovered) -> {
            blit(x, y, hovered ? 192 : 176, 10, 16, 16);
            SortMode mode = getMenu().getSortMode();
            Vector2i icon = mode.getSortModeType().textureOffset();
            int offset = mode.type == SortModeType.SLOT ? (mode.getID() - 2) * 16 : mode.getID() * 16 + 16;
            blit(x, y, icon.x, icon.y + offset, 16, 16);
        }, false, () -> {
            String key = getMenu().getSortMode().getTranslationKey();
            return List.of(Component.translatable(key).withStyle(ChatFormatting.BOLD),
                    Component.translatable(key + ".tooltip"));
        }, rightClick -> press(ContainerSortingMachine.SORT_MODE_BUTTON));
    }

    private void defaultRouteSelector(ICompositionScope panel) {
        button(panel, 64, 137, 9, 9, (context, x, y, hovered) -> {
            TileSortingMachine.DefaultRoute route = getMenu().getDefaultRoute();
            if (route.isColoured()) {
                blit(x, y, 230, 0, 9, 9);
                blit(x + 1, y + 1, 231, 1, 7, 7, route.getColour());
            } else {
                blit(x, y, route.isBlocked() ? 221 : 212, 0, 9, 9);
            }
        }, true, () -> List.of(Component.translatable(getMenu().getDefaultRoute().getName())
                .withStyle(ChatFormatting.BOLD)), rightClick -> press(rightClick
                ? ContainerSortingMachine.PREVIOUS_ROUTE_BUTTON : ContainerSortingMachine.NEXT_ROUTE_BUTTON));
    }

    private void pullModeSelector(ICompositionScope panel) {
        button(panel, 150, 130, 16, 16, (context, x, y, hovered) -> {
            blit(x, y, hovered ? 192 : 176, 10, 16, 16);
            Vector2i icon = getMenu().getPullMode().textureOffset();
            blit(x, y, icon.x, icon.y, 16, 16);
        }, false, () -> {
            String key = getMenu().getPullMode().getTranslationKey();
            return List.of(Component.translatable(key).withStyle(ChatFormatting.BOLD),
                    Component.translatable(key + ".tooltip"));
        }, rightClick -> press(ContainerSortingMachine.PULL_MODE_BUTTON));
    }
}