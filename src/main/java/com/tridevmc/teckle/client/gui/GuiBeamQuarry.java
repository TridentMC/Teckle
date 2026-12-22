package com.tridevmc.teckle.client.gui;

import com.tridevmc.compound.ui.element.TextInput;
import com.tridevmc.compound.ui.layout.Alignment;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.text.api.TextInsets;
import com.tridevmc.teckle.client.gui.base.GuiTeckle;
import com.tridevmc.teckle.common.container.ContainerBeamQuarry;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.IntSupplier;

public class GuiBeamQuarry extends GuiTeckle<ContainerBeamQuarry> {

    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");

    // Left, forward and right, the same order as the menu's bound buttons.
    private final TextInput[] bounds = new TextInput[3];

    public GuiBeamQuarry(ContainerBeamQuarry menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "beamquarry", 232);
    }

    @Override
    protected void composeWidgets(ICompositionScope panel) {
        for (int field = 0; field < bounds.length; field++) {
            int x = 21 + field * 25;
            bounds[field] = boundInput(field);
            panel.e(bounds[field], element -> element.layout().fixedSize(16, 10).margin(x, 25, 0, 0));
        }

        button(panel, 20, 5, 64, 17, (context, x, y, hovered) -> {
            getActiveGuiGraphics().blitSprite(RenderPipelines.GUI_TEXTURED, hovered ? BUTTON_HIGHLIGHTED : BUTTON, x, y, 64, 17);
            getActiveGuiGraphics().centeredText(getFont(), getMenu().tile.isActive() ? "DEACTIVATE" : "ACTIVATE",
                    x + 32, y + 4, hovered ? 0xFFFFFFA0 : 0xFFE0E0E0);
        }, false, null, rightClick -> press(ContainerBeamQuarry.TOGGLE_BUTTON));

        overlay(panel, (context, x, y, hovered) -> {
            centeredText(Component.translatable("beamquarry.junktypes"), x + 141, y + 10);
            centeredText(Component.translatable("beamquarry.junk"), x + 141, y + 64);
            centeredText(Component.literal(String.valueOf(getMenu().getEnergyStored())), x + 52, y + 40);
        });
    }

    private TextInput boundInput(int field) {
        TextInput input = new TextInput(boundText(field));
        // The fields are drawn into the background, the text starts right at their corner.
        input.setBordered(false)
                .setContentInsets(new TextInsets(0, 0, 0, 0))
                .setTextAlignment(Alignment.TOP_LEFT)
                .setTextShadow(true)
                .setTextColorUneditable(0xFF707070)
                .setTextColor(-1)
                .setMaxLength(2)
                .setFilter(GuiBeamQuarry::isValidBound)
                .setResponder(text -> {
                    // An emptied field sets the smallest size.
                    if (!text.equals(boundText(field)))
                        press(ContainerBeamQuarry.getBoundButton(field, text.isEmpty() ? 1 : Integer.parseInt(text)));
                });
        return input;
    }

    private String boundText(int field) {
        IntSupplier bound = switch (field) {
            case 0 -> getMenu()::getLeft;
            case 1 -> getMenu()::getForward;
            default -> getMenu()::getRight;
        };
        int value = bound.getAsInt();
        // Nothing has been received from the server yet when it's zero.
        return value == 0 ? "" : String.valueOf(value);
    }

    private static boolean isValidBound(String input) {
        if (input.isEmpty())
            return true;
        if (!input.chars().allMatch(Character::isDigit))
            return false;

        int bound = Integer.parseInt(input);
        return bound > 0 && bound <= ContainerBeamQuarry.MAX_BOUND;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        boolean active = getMenu().tile.isActive();
        for (int field = 0; field < bounds.length; field++) {
            TextInput input = bounds[field];
            if (input == null)
                continue;

            // Changing this rebuilds the input, so only do it when it differs.
            if (input.isEditable() == active)
                input.setEditable(!active);
            // Keep up with the server unless the value's being typed.
            if (!input.isFocused() && !input.getValue().equals(boundText(field)))
                input.setValue(boundText(field));
        }
    }
}