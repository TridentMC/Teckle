package com.tridevmc.teckle.common.helper;

import net.minecraft.world.item.DyeColor;

import javax.annotation.Nullable;

public class ColourHelper {

    /**
     * Cycles a colour in a forward or reverse direction.
     *
     * @param colour  the colour to start from, null is no colour.
     * @param reverse determines which direction to cycle in.
     * @return the next colour in the cycle, null is no colour.
     */
    @Nullable
    public static DyeColor cycleColour(@Nullable DyeColor colour, boolean reverse) {
        if (!reverse) {
            if (colour == null)
                return DyeColor.byId(0);
            return colour.getId() == 15 ? null : DyeColor.byId(colour.getId() + 1);
        }

        if (colour == null)
            return DyeColor.byId(15);
        return colour.getId() == 0 ? null : DyeColor.byId(colour.getId() - 1);
    }
}