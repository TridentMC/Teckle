package com.tridevmc.teckle.client.render;

import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class TubeRenderState extends BlockEntityRenderState {

    public final List<Traveller> travellers = new ArrayList<>();
    /**
     * How far the travelling items have spun, in degrees.
     */
    public float rotation;

    /**
     * @param colour the colour of the outline drawn around the item, null for none.
     */
    public record Traveller(ItemStackRenderState item, Vec3 offset, @Nullable Integer colour) {
    }
}