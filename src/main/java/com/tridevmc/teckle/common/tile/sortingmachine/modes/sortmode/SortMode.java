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

package com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode;

import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.sortingmachine.NetworkTileSortingMachineBase;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.List;
import java.util.function.Supplier;

public abstract class SortMode {

    public static final int COMPARTMENT_FULL_MATCH_SELECTOR = 0;
    public static final int COMPARTMENT_PARTIAL_MATCH_SELECTOR = 1;
    public static final int COMPARTMENT_FULL_MATCH = 2;
    public static final int SLOT_ANY_STACK = 3;
    public static final int SLOT_FULL_STACK = 4;

    private final String unlocalizedName;
    private final int id;
    public final SortModeType type;

    public SortMode(int id, String unlocalizedName, SortModeType type) {
        this.id = id;
        this.type = type;
        this.unlocalizedName = unlocalizedName;
    }

    public static SortMode create(int id) {
        List<Supplier<SortMode>> modes = List.of(SortModeFullMatchSelector::new, SortModePartialMatchSelector::new,
                SortModeFullMatch::new, SortModeAnyStack::new, SortModeFullStack::new);
        return modes.get(id >= 0 && id < modes.size() ? id : SLOT_ANY_STACK).get();
    }

    public int getID() {
        return id;
    }

    public SortModeType getSortModeType() {
        return type;
    }

    public abstract boolean pulse(TileSortingMachine sortingMachine, PullMode mode);

    /**
     * Check if the traveller can enter the machine.
     *
     * @param sortingMachine one of the sorting machine network tiles.
     * @param traveller      the traveller to check.
     * @param from           the face the traveller is from.
     * @return true if the traveller can be accepted and false otherwise.
     */
    public abstract boolean canAcceptTraveller(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller, Direction from);

    /**
     * Get the position of the selector, if no selector is used in this mode return 0.
     *
     * @param sortingMachine the sorting machine.
     * @return the selector position, a value between 0 and 8 (inclusive)
     */
    public abstract int selectorPosition(TileSortingMachine sortingMachine);

    /**
     * Called once a tick (20x/second)
     *
     * @param sortingMachine the sorting machine.
     */
    public abstract void onTick(TileSortingMachine sortingMachine);

    public String getTranslationKey() {
        return unlocalizedName;
    }

    /**
     * Accept the given traveller if the machine is set to inline mode.
     *
     * @param sortingMachine one of the sorting machine network tiles.
     * @param traveller      the traveller to accept.
     * @param from           the side the traveller is to be injected into.
     * @return the remaining traveller stack.
     */
    public abstract ItemStack acceptTraveller(NetworkTileSortingMachineBase sortingMachine,
                                              WorldNetworkTraveller traveller,
                                              Direction from);

    /**
     * Get the next compartment with items in it, starts at the given one and wraps around. Returns 0 if they're all empty.
     */
    protected static int nextCompartment(List<ResourceHandler<ItemResource>> compartments, int start) {
        for (int i = 0; i < compartments.size(); i++) {
            int compartment = (start + i) % compartments.size();
            if (ItemHandlers.stream(compartments.get(compartment)).anyMatch(stack -> !stack.isEmpty()))
                return compartment;
        }
        return 0;
    }

    protected boolean canDefaultRoute(NetworkTileSortingMachineBase sortingMachine, WorldNetworkTraveller traveller,
                                      ItemStack travellerStack, boolean networksInsertionOnly) {
        if (sortingMachine.getDefaultRoute().isBlocked())
            return false;

        CompoundTag data = applyDefaultRoute(sortingMachine, traveller.data.copy());
        return insertIntoOutput(sortingMachine, travellerStack, data, networksInsertionOnly, true).isEmpty();
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
    }

    /**
     * Handles a traveller and it's itemstack when a default route is present.
     *
     * @param sortingMachine one of the sorting machine network tiles.
     * @param traveller      the traveller to accept.
     * @param travellerStack the stack associated with the traveller.
     * @return the remaining stack.
     */
    protected ItemStack defaultRouteStack(NetworkTileSortingMachineBase sortingMachine,
                                          WorldNetworkTraveller traveller,
                                          ItemStack travellerStack) {
        CompoundTag data = applyDefaultRoute(sortingMachine, traveller.data.copy());

        ItemStack result = insertIntoOutput(sortingMachine, travellerStack, data, false, false);

        if (result.isEmpty() || result.getCount() != travellerStack.getCount()) {
            sortingMachine.setTriggered();
        }

        return result;
    }

    protected static CompoundTag applyDefaultRoute(NetworkTileSortingMachineBase sortingMachine, CompoundTag data) {
        if (sortingMachine.getDefaultRoute().isColoured()) {
            data.put("colour", IntTag.valueOf(sortingMachine.getDefaultRoute().getColour().getId()));
        } else {
            data.remove("colour");
        }
        return data;
    }

    protected static ItemStack insertIntoOutput(NetworkTileSortingMachineBase sortingMachine, ItemStack stack, CompoundTag data,
                                                boolean networksInsertionOnly, boolean simulate) {
        BlockPos insertInto = sortingMachine.getPos().relative(sortingMachine.getOutputTile().getOutputFace());
        return sortingMachine.getNetworkAssistant(ItemStack.class)
                .insertData((WorldNetworkEntryPoint) sortingMachine.getOutputTile().getNode(), insertInto,
                        stack, WorldNetworkTraveller.getExtraData(data), networksInsertionOnly, simulate);
    }
}