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

import java.util.List;
import java.util.function.IntSupplier;

/**
 * Base menu for machines, machine slots go before player slots.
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

    protected void addHandlerSlots(AdvancedItemStackHandler handler, int count) {
        for (var i = 0; i < count; i++) {
            addSlot(new ResourceHandlerSlot(handler, handler::set, i, 0, 0));
        }
    }

    /**
     * Call this after adding all of the machine slots.
     */
    protected void addPlayerSlots(Inventory inventory) {
        machineSlots = slots.size();
        addStandardInventorySlots(inventory, 0, 0);
    }

    /**
     * Sync a value to the client, split up because data slots are only 16 bits.
     *
     * @return the synced value.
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

    public List<Slot> getMachineSlots() {
        return slots.subList(0, machineSlots);
    }

    public List<Slot> getPlayerSlots() {
        return slots.subList(machineSlots, slots.size());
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