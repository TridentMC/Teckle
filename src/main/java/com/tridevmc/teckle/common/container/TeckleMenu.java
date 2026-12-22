package com.tridevmc.teckle.common.container;

import com.tridevmc.compound.ui.container.CompoundContainerMenu;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

import java.util.function.IntSupplier;

/**
 * The menu of a machine, its own slots come before the player's.
 */
public abstract class TeckleMenu<T extends BlockEntity> extends CompoundContainerMenu {

    public final T tile;
    protected final Player player;
    private int machineSlots;

    protected TeckleMenu(MenuType<?> type, int containerId, Inventory inventory, T tile) {
        super(type, containerId);
        this.tile = tile;
        this.player = inventory.player;
    }

    protected void addHandlerSlot(AdvancedItemStackHandler handler, int index, int x, int y) {
        addSlot(new ResourceHandlerSlot(handler, handler::set, index, x, y));
    }

    /**
     * Call once all of the machine's slots have been added.
     */
    protected void addPlayerSlots(Inventory inventory, int y) {
        machineSlots = slots.size();
        addStandardInventorySlots(inventory, 8, y);
    }

    /**
     * Keeps a value on the server in sync with the client, data slots only carry 16 bits.
     *
     * @return the value, on either side.
     */
    protected IntSupplier sync(IntSupplier value) {
        boolean client = player.level().isClientSide();
        DataSlot slot = new DataSlot() {
            private int received;

            @Override
            public int get() {
                return client ? received : value.getAsInt();
            }

            @Override
            public void set(int value) {
                received = value;
            }
        };
        addDataSlot(slot);
        return slot::get;
    }

    protected int machineSlots() {
        return machineSlots;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem())
            return ItemStack.EMPTY;

        ItemStack stack = slot.getItem().copy();
        ItemStack moving = stack.copy();
        if (index < machineSlots) {
            if (!moveItemStackTo(moving, machineSlots, slots.size(), true))
                return ItemStack.EMPTY;
        } else if (!moveIntoMachine(moving)) {
            return ItemStack.EMPTY;
        }

        slot.setByPlayer(moving);
        return stack;
    }

    protected boolean moveIntoMachine(ItemStack stack) {
        return moveItemStackTo(stack, 0, machineSlots, false);
    }
}