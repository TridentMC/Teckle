package com.tridevmc.teckle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tridevmc.teckle.client.worldnetwork.DummyNetworkTraveller;
import com.tridevmc.teckle.common.tile.TileItemTube;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkTraveller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Draws the items travelling through a tube.
 */
public class TubeRenderer implements BlockEntityRenderer<TileItemTube, TubeRenderState> {

    public static final Identifier OUTLINE_MODEL = Identifier.fromNamespaceAndPath("teckle", "block/tube_colour");
    public static final StandaloneModelKey<BlockStateModelPart> OUTLINE_KEY = new StandaloneModelKey<>(OUTLINE_MODEL::toString);

    private final ItemModelResolver itemModelResolver;

    public TubeRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public TubeRenderState createRenderState() {
        return new TubeRenderState();
    }

    @Override
    public void extractRenderState(TileItemTube tube, TubeRenderState state, float partialTicks, Vec3 cameraPosition,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tube, state, partialTicks, cameraPosition, breakProgress);
        state.travellers.clear();
        Level level = tube.getLevel();
        if (level == null)
            return;

        state.rotation = (float) Math.toDegrees((level.getGameTime() % 100000L + partialTicks) / 40F * (180F / Math.PI));
        for (DummyNetworkTraveller traveller : tube.getNetworkTile().getClientTravellers().values()) {
            ItemStack stack = WorldNetworkTraveller.getStack(traveller.data, level.registryAccess());
            if (stack.isEmpty())
                continue;

            ItemStackRenderState item = new ItemStackRenderState();
            itemModelResolver.updateForTopItem(item, stack, ItemDisplayContext.NONE, level, null, (int) tube.getBlockPos().asLong());
            DyeColor colour = WorldNetworkTraveller.getColour(traveller.data);
            state.travellers.add(new TubeRenderState.Traveller(item, getOffset(traveller, partialTicks),
                    colour == null ? null : colour.getTextureDiffuseColor()));
        }
    }

    /**
     * @return where the traveller is relative to the middle of the tube.
     */
    private Vec3 getOffset(DummyNetworkTraveller traveller, float partialTicks) {
        Direction facing = traveller.travelledDistance < 0.5F
                ? WorldNetworkTraveller.getFacingFromVector(traveller.currentNode.getPosition().subtract(traveller.previousNode.getPosition()))
                : WorldNetworkTraveller.getFacingFromVector(traveller.currentNode.getPosition().subtract(traveller.nextNode.getPosition())).getOpposite();

        // Smooth the variables out, travellers move a tenth of a block every tick.
        float distance = traveller.travelledDistance - 0.5F - (1F / 10F) * (1F - partialTicks);
        return Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(distance);
    }

    @Override
    public void submit(TubeRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        BlockStateModelPart outline = Minecraft.getInstance().getModelManager().getStandaloneModel(OUTLINE_KEY);
        for (TubeRenderState.Traveller traveller : state.travellers) {
            Vec3 offset = traveller.offset();

            poseStack.pushPose();
            poseStack.translate(0.5 + offset.x, 0.5 + offset.y, 0.5 + offset.z);
            poseStack.rotateDegrees(Axis.YP, state.rotation);
            poseStack.scale(0.25F, 0.25F, 0.25F);
            traveller.item().submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();

            if (traveller.colour() != null && outline != null) {
                poseStack.pushPose();
                poseStack.translate(offset.x, offset.y, offset.z);
                submitNodeCollector.submitBlockModel(poseStack, Sheets.cutoutBlockItemSheet(), List.of(outline),
                        new int[]{traveller.colour()}, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
        }
    }
}