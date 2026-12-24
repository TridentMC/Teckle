package com.tridevmc.teckle.common.helper;

import net.minecraft.world.item.DyeColor;

import javax.annotation.Nullable;

public class ColourHelper {

    /**
     * Cycle a colour through possible values including null.
     *
     * @param colour  the colour to cycle from
     * @param reverse whether the cycle is reversed
     * @return the cycled colour.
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