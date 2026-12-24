package com.tridevmc.teckle.client.gui.element;

import com.tridevmc.compound.ui.screen.ComposedUIContainer;
import com.tridevmc.compound.ui.screen.IScreenContext;
import com.tridevmc.compound.ui.sprite.IScreenSprite;
import com.tridevmc.compound.ui.sprite.IScreenSpriteWriter;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;

public record GuiSprite(Identifier texture, int u, int v, int width, int height,
                        int xOffset, int yOffset, int tint) implements IScreenSprite {

    private static final int TEXTURE_SIZE = 256;

    public GuiSprite(Identifier texture, int u, int v, int width, int height) {
        this(texture, u, v, width, height, 0, 0, -1);
    }

    public GuiSprite tinted(int tint) {
        return new GuiSprite(texture, u, v, width, height, xOffset, yOffset, tint);
    }

    public GuiSprite tinted(DyeColor colour) {
        return tinted(ColorLerper.Type.SHEEP.getColor(colour));
    }

    public GuiSprite crop(int x, int y, int width, int height) {
        return new GuiSprite(texture, u + x, v + y, width, height, xOffset + x, yOffset + y, tint);
    }

    private void draw(IScreenContext context, float x, float y) {
        var graphics = ((ComposedUIContainer<?>) context.getActiveGui()).getActiveGuiGraphics();
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, (int) x + xOffset, (int) y + yOffset, u, v, width, height,
                TEXTURE_SIZE, TEXTURE_SIZE, tint);
    }

    @Override
    public IScreenSpriteWriter getWriter() {
        return (context, sprite, x, y, width, height) -> draw(context, x, y);
    }

    @Override
    public Identifier getSpriteIdentifier() {
        return null;
    }

    @Override
    public Identifier getTextureLocation() {
        return texture;
    }

    @Override
    public float getMinU() {
        return (float) u / TEXTURE_SIZE;
    }

    @Override
    public float getMinV() {
        return (float) v / TEXTURE_SIZE;
    }

    @Override
    public float getMaxU() {
        return (float) (u + width) / TEXTURE_SIZE;
    }

    @Override
    public float getMaxV() {
        return (float) (v + height) / TEXTURE_SIZE;
    }

    @Override
    public int getWidthInPixels() {
        return width;
    }

    @Override
    public int getHeightInPixels() {
        return height;
    }
}
