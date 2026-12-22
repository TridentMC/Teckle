package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;

public class ContainerBeamQuarry extends TeckleMenu<TileBeamQuarry> {

    public static final int TOGGLE_BUTTON = 0;
    public static final int MAX_BOUND = 64;

    private final IntSupplier energyLow, energyHigh, left, right, forward;

    public ContainerBeamQuarry(int containerId, Inventory inventory, TileBeamQuarry tile) {
        super(TeckleObjects.menuBeamQuarry.get(), containerId, inventory, tile);

        for (int i = 0; i < 2; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.junkTypes, j + i * 3, 116 + j * 18, 20 + i * 18);
            }
        }

        for (int i = 0; i < 4; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.getJunkSupply().getHandler(), j + i * 3, 116 + j * 18, 74 + i * 18);
            }
        }

        for (int i = 0; i < 5; ++i) {
            for (int j = 0; j < 5; ++j) {
                addHandlerSlot(tile.getBufferData().getHandler(), j + i * 5, 8 + j * 18, 56 + i * 18);
            }
        }

        addPlayerSlots(inventory, 150);

        this.energyLow = sync(() -> tile.getEnergyStored() & 0xFFFF);
        this.energyHigh = sync(() -> tile.getEnergyStored() >>> 16);
        this.left = sync(() -> tile.left);
        this.right = sync(() -> tile.right);
        this.forward = sync(() -> tile.forward);
    }

    /**
     * @param field which bound to set, in the order left, forward, right.
     * @return the button id that sets the bound to the value.
     */
    public static int getBoundButton(int field, int value) {
        return 1 + field * (MAX_BOUND + 1) + value;
    }

    public int getEnergyStored() {
        return (energyLow.getAsInt() & 0xFFFF) | (energyHigh.getAsInt() << 16);
    }

    public int getLeft() {
        return left.getAsInt();
    }

    public int getRight() {
        return right.getAsInt();
    }

    public int getForward() {
        return forward.getAsInt();
    }

    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == TOGGLE_BUTTON) {
            tile.setActive(!tile.isActive());
            return true;
        }

        int field = (buttonId - 1) / (MAX_BOUND + 1);
        int value = (buttonId - 1) % (MAX_BOUND + 1);
        if (buttonId < 0 || field > 2 || value < 1 || tile.isActive())
            return false;

        tile.setDimensions(field == 0 ? value : tile.left,
                field == 2 ? value : tile.right,
                field == 1 ? value : tile.forward);
        return true;
    }

    @Override
    protected boolean moveIntoMachine(ItemStack stack) {
        // Fills from the end, so the buffer gets items before the junk types.
        return moveItemStackTo(stack, 0, machineSlots(), true);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}