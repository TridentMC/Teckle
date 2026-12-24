package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.element.InventorySlot;
import com.tridevmc.compound.ui.element.ItemDisplay;
import com.tridevmc.compound.ui.element.Sprite;
import com.tridevmc.compound.ui.element.Stack;
import com.tridevmc.compound.ui.scope.ICompositionScope;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A slot with no background, the machine textures already have slots drawn on them.
 */
public class TeckleSlot extends InventorySlot {

    private static final IScreenSprite HIGHLIGHT_BACK =
            IScreenSprite.of(Identifier.withDefaultNamespace("container/slot_highlight_back"));
    private static final IScreenSprite HIGHLIGHT_FRONT =
            IScreenSprite.of(Identifier.withDefaultNamespace("container/slot_highlight_front"));

    private boolean underlay, overlay;
    private ItemStack stack;
    private String count;

    public TeckleSlot(Slot slot) {
        super(slot);
        this.stack = slot.getItem();
    }

    @Override
    public void compose(ICompositionScope scope) {
        scope.e(new Stack(), root -> {
            root.layout().fixedSize(18, 18);
            root.e(new Sprite(() -> underlay ? HIGHLIGHT_BACK : null), sprite -> sprite.layout().margin(-3));
            root.e(new ItemDisplay(() -> stack, () -> count), item -> item.layout().margin(1));
            root.e(new Sprite(() -> overlay ? HIGHLIGHT_FRONT : null), sprite -> sprite.layout().margin(-3));
        });
    }

    @Override
    public void setDrawUnderlay(boolean drawUnderlay) {
        this.underlay = drawUnderlay;
    }

    @Override
    public void setDrawOverlay(boolean drawOverlay) {
        this.overlay = drawOverlay;
    }

    @Override
    public void setDisplayStack(ItemStack displayStack) {
        this.stack = displayStack;
    }

    @Override
    public void setDisplayString(String displayString) {
        this.count = displayString;
    }

    @Override
    public void reset() {
        this.underlay = false;
        this.overlay = false;
        this.stack = getVanillaSlot().getItem();
        this.count = null;
    }
}
