package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.element.Button;
import com.tridevmc.compound.ui.element.TextInput;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.text.api.TextInsets;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.client.gui.element.CentredText;
import com.tridevmc.teckle.common.container.ContainerBeamQuarry;
import com.tridevmc.teckle.common.network.messages.serverbound.ChangeQuarryBoundsMessage;
import com.tridevmc.teckle.common.network.messages.serverbound.ToggleQuarryMessage;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.IntSupplier;

public class GuiBeamQuarry extends GuiTeckle<ContainerBeamQuarry> {

    // Left, forward, right.
    private final TextInput[] bounds = new TextInput[3];

    public GuiBeamQuarry(ContainerBeamQuarry menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "beamquarry", 232);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        for (var field = 0; field < bounds.length; field++) {
            bounds[field] = boundInput(field);
            add(panel, 21 + field * 25, 25, 16, 10, bounds[field]);
        }

        var toggle = new Button();
        toggle.addPressListener((x, y) -> new ToggleQuarryMessage(getTilePos(), !getMenu().tile.isActive()).sendToServer());
        panel.e(toggle, element -> {
            element.layout().fixedSize(64, 17).margin(20, 5, 0, 0);
            element.fillSlot(Button.CONTENT_SLOT, content -> content.e(new CentredText(
                    () -> Component.literal(getMenu().tile.isActive() ? "DEACTIVATE" : "ACTIVATE"),
                    () -> toggle.isHovered() ? 0xFFFFA0 : 0xE0E0E0, true)));
        });

        add(panel, 114, 10, 54, 9, new CentredText(() -> Component.translatable("beamquarry.junktypes")));
        add(panel, 114, 64, 54, 9, new CentredText(() -> Component.translatable("beamquarry.junk")));
        add(panel, 20, 40, 64, 9, new CentredText(() -> Component.literal(String.valueOf(getMenu().getEnergyStored()))));
    }

    private TextInput boundInput(int field) {
        var input = new TextInput(boundText(field));
        // The background texture already has the fields on it.
        input.setBordered(false)
                .setContentInsets(new TextInsets(0, 0, 0, 0))
                .setTextAlignment(Alignment.TOP_LEFT)
                .setTextShadow(true)
                .setTextColorUneditable(0xFF707070)
                .setTextColor(-1)
                .setMaxLength(2)
                .setFilter(GuiBeamQuarry::isValidBound)
                .setResponder(text -> {
                    if (!text.equals(boundText(field)))
                        sendBounds();
                });
        return input;
    }

    private void sendBounds() {
        new ChangeQuarryBoundsMessage(getTilePos(), getBound(0), getBound(2), getBound(1)).sendToServer();
    }

    private int getBound(int field) {
        // Use the smallest size if the field is empty.
        var text = bounds[field].getValue();
        return text.isEmpty() ? 1 : Integer.parseInt(text);
    }

    private String boundText(int field) {
        IntSupplier bound = switch (field) {
            case 0 -> getMenu()::getLeft;
            case 1 -> getMenu()::getForward;
            default -> getMenu()::getRight;
        };
        var value = bound.getAsInt();
        // Nothing received from the server yet.
        return value == 0 ? "" : String.valueOf(value);
    }

    private static boolean isValidBound(String input) {
        if (input.isEmpty())
            return true;
        if (!input.chars().allMatch(Character::isDigit))
            return false;

        var bound = Integer.parseInt(input);
        return bound > 0 && bound <= TileBeamQuarry.MAX_BOUND;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        var active = getMenu().tile.isActive();
        for (var field = 0; field < bounds.length; field++) {
            var input = bounds[field];
            if (input == null)
                continue;

            // Changing this rebuilds the input, only do it if needed.
            if (input.isEditable() == active)
                input.setEditable(!active);
            if (!input.isFocused() && !input.getValue().equals(boundText(field)))
                input.setValue(boundText(field));
        }
    }
}