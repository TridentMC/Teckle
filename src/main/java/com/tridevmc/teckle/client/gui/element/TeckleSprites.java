package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.sprite.IScreenSprite;
import com.tridevmc.compound.ui.sprite.IScreenSpriteWriter;
import net.minecraft.client.Minecraft;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

public class TeckleSprites {

    public static IScreenSprite get(String name) {
        return IScreenSprite.of(Identifier.fromNamespaceAndPath("teckle", name));
    }

    /**
     * Vanilla slot background that can be used at any size.
     */
    public static IScreenSprite slot() {
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        return IScreenSprite.of(atlas.getSprite(Identifier.withDefaultNamespace("container/slot")), IScreenSpriteWriter.nineSlice(1, 1, 1, 1));
    }
}
