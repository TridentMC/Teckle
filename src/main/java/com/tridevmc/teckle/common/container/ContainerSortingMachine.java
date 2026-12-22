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

package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.helper.ColourHelper;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModeType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;

import javax.annotation.Nullable;
import java.util.function.IntSupplier;

public class ContainerSortingMachine extends TeckleMenu<TileSortingMachine> {

    // Buttons 0 to 15 cycle the colour of a compartment, even ones forwards and odd ones backwards.
    public static final int NEXT_ROUTE_BUTTON = 16;
    public static final int PREVIOUS_ROUTE_BUTTON = 17;
    public static final int SORT_TYPE_BUTTON = 18;
    public static final int SORT_MODE_BUTTON = 19;
    public static final int PULL_MODE_BUTTON = 20;

    private final IntSupplier[] colours = new IntSupplier[8];
    private final IntSupplier defaultRoute, sortMode, pullMode, selectorPosition;

    public ContainerSortingMachine(int containerId, Inventory inventory, TileSortingMachine tile) {
        super(TeckleObjects.menuSortingMachine.get(), containerId, inventory, tile);

        for (int box = 0; box < 8; box++) {
            int xS = 11 + ((box & 3) * 40);
            int yS = 8 + (box > 3 ? 62 : 0);
            for (int slot = 0; slot < 6; slot++) {
                int slotNumber = (box * 6) + slot;
                int xPos = xS + ((slot & 1) * 18);
                int yPos = yS + ((slot / 2) * 18);

                addHandlerSlot(tile.getFilterData().getHandler(), slotNumber, xPos, yPos);
            }
        }

        addPlayerSlots(inventory, 160);

        for (int i = 0; i < colours.length; i++) {
            int compartment = i;
            colours[i] = sync(() -> tile.colours[compartment] == null ? -1 : tile.colours[compartment].getId());
        }
        this.defaultRoute = sync(() -> tile.defaultRoute.getMetadata());
        this.sortMode = sync(() -> tile.getSortMode().getID());
        this.pullMode = sync(() -> tile.getPullMode().getID());
        this.selectorPosition = sync(() -> tile.getSortMode().selectorPosition(tile));
    }

    @Nullable
    public DyeColor getColour(int compartment) {
        int colour = colours[compartment].getAsInt();
        return colour < 0 ? null : DyeColor.byId(colour);
    }

    public TileSortingMachine.DefaultRoute getDefaultRoute() {
        return TileSortingMachine.DefaultRoute.byMetadata(defaultRoute.getAsInt());
    }

    /**
     * @return a fresh instance of the machine's current sort mode, for its name and type.
     */
    public SortMode getSortMode() {
        return SortMode.create(sortMode.getAsInt());
    }

    /**
     * @return a fresh instance of the machine's current pull mode, for its name and icon.
     */
    public PullMode getPullMode() {
        return PullMode.create(pullMode.getAsInt());
    }

    public int getSelectorPosition() {
        return selectorPosition.getAsInt();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId >= 0 && buttonId < NEXT_ROUTE_BUTTON) {
            int compartment = buttonId / 2;
            tile.colours[compartment] = ColourHelper.cycleColour(tile.colours[compartment], buttonId % 2 == 1);
        } else if (buttonId == NEXT_ROUTE_BUTTON || buttonId == PREVIOUS_ROUTE_BUTTON) {
            int routes = TileSortingMachine.DefaultRoute.values().length;
            int offset = buttonId == NEXT_ROUTE_BUTTON ? 1 : routes - 1;
            tile.defaultRoute = TileSortingMachine.DefaultRoute.byMetadata((tile.defaultRoute.getMetadata() + offset) % routes);
        } else if (buttonId == SORT_TYPE_BUTTON) {
            SortModeType type = tile.getSortMode().type == SortModeType.COMPARTMENT ? SortModeType.SLOT : SortModeType.COMPARTMENT;
            tile.setSortMode(SortMode.create(type.getDefaultMode()));
        } else if (buttonId == SORT_MODE_BUTTON) {
            SortModeType type = tile.getSortMode().type;
            int mode = tile.getSortMode().getID();
            tile.setSortMode(SortMode.create(mode < type.maxID() ? mode + 1 : type.minID()));
        } else if (buttonId == PULL_MODE_BUTTON) {
            cyclePullMode();
        } else {
            return false;
        }

        tile.setChanged();
        return true;
    }

    private void cyclePullMode() {
        if (tile.getSource() == null)
            return;

        int mode = (tile.getPullMode().getID() + 1) % PullMode.PULL_MODES.size();
        int sortMode = tile.getSortMode().getID();
        // Sweeping only works with the selector modes.
        if (mode == PullMode.SINGLE_SWEEP && sortMode != SortMode.COMPARTMENT_FULL_MATCH_SELECTOR
                && sortMode != SortMode.COMPARTMENT_PARTIAL_MATCH_SELECTOR) {
            mode = (mode + 1) % PullMode.PULL_MODES.size();
        }
        tile.setPullMode(PullMode.create(mode));
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}