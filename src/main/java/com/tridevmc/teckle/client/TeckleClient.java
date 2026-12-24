package com.tridevmc.teckle.client;

import com.tridevmc.teckle.client.gui.GuiAlloyFurnace;
import com.tridevmc.teckle.client.gui.GuiBeamQuarry;
import com.tridevmc.teckle.client.gui.GuiFabricator;
import com.tridevmc.teckle.client.gui.GuiFilter;
import com.tridevmc.teckle.client.gui.GuiPlacer;
import com.tridevmc.teckle.client.gui.GuiRetriever;
import com.tridevmc.teckle.client.gui.GuiSortingMachine;
import com.tridevmc.teckle.client.render.TubeRenderer;
import com.tridevmc.teckle.client.worldnetwork.ClientTravellerManager;
import com.tridevmc.teckle.common.TeckleMod;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.TileItemTube;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

@Mod(value = TeckleMod.MOD_ID, dist = Dist.CLIENT)
public class TeckleClient {

    private static final int DEFAULT_TUBE_COLOUR = 0xFF000000 | 11696387;

    public TeckleClient(IEventBus modBus) {
        modBus.addListener(this::onRegisterMenuScreens);
        modBus.addListener(this::onRegisterRenderers);
        modBus.addListener(this::onRegisterBlockTints);
        modBus.addListener(this::onRegisterStandaloneModels);
        NeoForge.EVENT_BUS.register(ClientTravellerManager.class);
    }

    private void onRegisterMenuScreens(RegisterMenuScreensEvent e) {
        e.register(TeckleObjects.menuAlloyFurnace.get(), GuiAlloyFurnace::new);
        e.register(TeckleObjects.menuBeamQuarry.get(), GuiBeamQuarry::new);
        e.register(TeckleObjects.menuFabricator.get(), GuiFabricator::new);
        e.register(TeckleObjects.menuFilter.get(), GuiFilter::new);
        e.register(TeckleObjects.menuPlacer.get(), GuiPlacer::new);
        e.register(TeckleObjects.menuRetriever.get(), GuiRetriever::new);
        e.register(TeckleObjects.menuSortingMachine.get(), GuiSortingMachine::new);
    }

    private void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(TeckleObjects.tileItemTube.get(), TubeRenderer::new);
    }

    private void onRegisterBlockTints(RegisterColorHandlersEvent.BlockTintSources e) {
        e.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return DEFAULT_TUBE_COLOUR;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof TileItemTube tube && tube.getColour() != null)
                    return tube.getColour().getTextureDiffuseColor();
                return DEFAULT_TUBE_COLOUR;
            }

            @Override
            public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return -1;
            }
        }), TeckleObjects.blockItemTube.get());
    }

    private void onRegisterStandaloneModels(ModelEvent.RegisterStandalone e) {
        e.register(TubeRenderer.OUTLINE_KEY, SimpleUnbakedStandaloneModel.simpleModelWrapper(TubeRenderer.OUTLINE_MODEL));
    }
}