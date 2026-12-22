package com.tridevmc.teckle.common.item;

import com.tridevmc.teckle.common.util.BlueprintUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ItemBlueprint extends Item {

    public ItemBlueprint(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack out = BlueprintUtil.getResultFromBlueprint(stack);

        if (out.isEmpty())
            return Component.translatable("item.teckle.blueprint.empty");

        // A blueprint of a blueprint would otherwise recurse through the names.
        Component outName = out.getItem() == this ? super.getName(out) : out.getHoverName();
        return super.getName(stack).copy().append(" (").append(outName).append(")");
    }
}