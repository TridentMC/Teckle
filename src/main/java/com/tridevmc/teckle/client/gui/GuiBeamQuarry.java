package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.Column;
import com.tridevmc.compound.ui.element.Label;
import com.tridevmc.compound.ui.element.NumberInput;
import com.tridevmc.compound.ui.element.Row;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.teckle.client.gui.element.MachinePanel;
import com.tridevmc.teckle.client.gui.element.SlotGrid;
import com.tridevmc.teckle.client.gui.element.TeckleSprites;
import com.tridevmc.teckle.common.container.ContainerBeamQuarry;
import com.tridevmc.teckle.common.network.messages.serverbound.ChangeQuarryBoundsMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.ToggleQuarryMessage;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class GuiBeamQuarry extends ComposedUIContainer<ContainerBeamQuarry> {

    private final NumberInput left, forward, right;

    public GuiBeamQuarry(ContainerBeamQuarry menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.left = createBound(menu::getLeft);
        this.forward = createBound(menu::getForward);
        this.right = createBound(menu::getRight);
    }

    private NumberInput createBound(IntSupplier bound) {
        var input = new NumberInput();
        input.setAllowDecimals(false);
        // Zero means the size hasn't been set yet, shown as an empty box.
        input.setRange(0, TileBeamQuarry.MAX_BOUND);
        input.setMaxLength(2);
        input.getTextInput().setValue("");
        input.setOnValueChanged(value -> {
            // Only send this if it was the player that changed it.
            if (value.intValue() != bound.getAsInt())
                sendBounds();
        });
        return input;
    }

    private void sendBounds() {
        new ChangeQuarryBoundsMessage(getMenu().tile.getBlockPos(), getSize(left), getSize(right), getSize(forward)).sendToServer();
    }

    private int getSize(NumberInput input) {
        return Math.max(input.getIntValue(), 1);
    }

    @Override
    protected void compose(ICompositionScope scope) {
        scope.e(new MachinePanel(getMenu(), 232), panel -> panel.fillSlot(MachinePanel.CONTENT_SLOT, this::composeMachine));
    }

    private void composeMachine(ICompositionScope scope) {
        scope.e(new Row(), row -> {
            row.layout().spacing(18);
            row.e(new Column(), column -> {
                column.layout().margin(0, 5, 0, 0).horizontalAlignment(Alignment.CENTER);
                composeControls(column);
            });
            row.e(new Column(), column -> {
                column.layout().margin(0, 10, 0, 0);
                composeJunk(column);
            });
        });
    }

    private void composeControls(ICompositionScope scope) {
        var toggle = new Button();
        toggle.addPressListener((x, y) -> new ToggleQuarryMessage(getMenu().tile.getBlockPos(), !getMenu().tile.isActive()).sendToServer());
        scope.e(toggle, button -> {
            button.layout().fixedSize(64, 17);
            button.fillSlot(Button.CONTENT_SLOT, content -> content.e(new Label(
                    () -> Component.literal(getMenu().tile.isActive() ? "DEACTIVATE" : "ACTIVATE"),
                    () -> toggle.isHovered() ? 0xFFFFA0 : 0xE0E0E0)));
        });
        scope.e(new Row(), bounds -> {
            bounds.layout().margin(0, 1, 0, 5).verticalAlignment(Alignment.CENTER);
            composeBounds(bounds);
        });
        composeLabel(scope, 64, () -> Component.literal(String.valueOf(getMenu().getEnergyStored())));
        scope.e(new SlotGrid(getMenu().getMachineSlots().subList(18, 43), 5), grid -> grid.layout().margin(0, 6, 0, 0));
    }

    private void composeBounds(ICompositionScope scope) {
        scope.e(new Sprite(TeckleSprites.get("beamquarry/left")), arrow -> arrow.layout().fixedSize(4, 7).margin(0, 1, 2, 0));
        scope.e(left, input -> input.layout().fixedSize(22, 12));
        scope.e(forward, input -> input.layout().fixedSize(22, 12).margin(4, 0));
        scope.e(right, input -> input.layout().fixedSize(22, 12));
        scope.e(new Sprite(TeckleSprites.get("beamquarry/right")), arrow -> arrow.layout().fixedSize(4, 7).margin(2, 1, 0, 0));
    }

    private void composeJunk(ICompositionScope scope) {
        composeLabel(scope, 54, () -> Component.translatable("beamquarry.junktypes"));
        scope.e(new SlotGrid(getMenu().getMachineSlots().subList(0, 6), 3), grid -> grid.layout().margin(0, 0, 0, 9));
        composeLabel(scope, 54, () -> Component.translatable("beamquarry.junk"));
        scope.e(new SlotGrid(getMenu().getMachineSlots().subList(6, 18), 3));
    }

    private void composeLabel(ICompositionScope scope, int width, Supplier<Component> text) {
        scope.e(new Stack(), stack -> {
            // Some of the text is a bit wider than what it's above.
            stack.layout().fixedSize(width + 8, 9).margin(-4, 0).contentAlignment(Alignment.CENTER);
            stack.e(new Label(text, () -> 0x404040, () -> false));
        });
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateBound(left, getMenu().getLeft());
        updateBound(forward, getMenu().getForward());
        updateBound(right, getMenu().getRight());
    }

    private void updateBound(NumberInput input, int bound) {
        var text = input.getTextInput();
        var active = getMenu().tile.isActive();
        // Changing this rebuilds the input, only do it if needed.
        if (text.isEditable() == active)
            text.setEditable(!active);
        var value = bound == 0 ? "" : String.valueOf(bound);
        if (!text.isFocused() && !text.getValue().equals(value))
            text.setValue(value);
    }
}
