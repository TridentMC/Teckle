package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;

public class ContainerBeamQuarry extends TeckleMenu<TileBeamQuarry> {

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
    protected boolean moveIntoMachine(ItemStack stack) {
        // Fill from the end so the buffer gets items before the junk types.
        return moveItemStackTo(stack, 0, machineSlots(), true);
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}