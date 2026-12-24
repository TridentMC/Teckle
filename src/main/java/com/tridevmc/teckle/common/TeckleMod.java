/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.common;

import com.tridevmc.compound.config.CompoundConfig;
import com.tridevmc.compound.network.core.CompoundNetwork;
import com.tridevmc.teckle.api.capabilities.CapabilityWorldNetworkTile;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileBeamQuarry;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileBreaker;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileFilter;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileItemTube;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileTransposer;
import com.tridevmc.teckle.common.tile.retriever.NetworkTileRetrieverInput;
import com.tridevmc.teckle.common.tile.retriever.NetworkTileRetrieverOutput;
import com.tridevmc.teckle.common.tile.sortingmachine.NetworkTileSortingMachineInput;
import com.tridevmc.teckle.common.tile.sortingmachine.NetworkTileSortingMachineOutput;
import com.tridevmc.teckle.common.worldnetwork.CommandWorldNetworkStats;
import com.tridevmc.teckle.common.worldnetwork.common.NetworkTileRegistry;
import com.tridevmc.teckle.common.worldnetwork.common.WorldNetworkDatabase;
import com.tridevmc.teckle.common.worldnetwork.common.node.NetworkNodeRegistry;
import com.tridevmc.teckle.common.worldnetwork.item.ItemNetworkEndpoint;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.List;

@Mod(TeckleMod.MOD_ID)
public class TeckleMod {

    public static final String MOD_ID = "teckle";

    public static TeckleConfiguration CONFIG;

    public TeckleMod(IEventBus modBus, ModContainer container) {
        CONFIG = CompoundConfig.of(TeckleConfiguration.class, container);
        CompoundNetwork.createNetwork(container, "network");
        TeckleObjects.register(modBus);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(this::onRegisterCapabilities);
        modBus.addListener(this::onInterModProcess);
        modBus.addListener((RegisterTicketControllersEvent e) -> e.register(TileBeamQuarry.TICKETS));

        NeoForge.EVENT_BUS.register(WorldNetworkDatabase.class);
        NeoForge.EVENT_BUS.register(TeckleDataStorage.class);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> CommandWorldNetworkStats.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onPlayerConnect);
        NeoForge.EVENT_BUS.addListener(this::onPlayerDisconnect);
    }

    private void onCommonSetup(FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            registerNetworkTile("item_tube", NetworkTileItemTube.class);
            registerNetworkTile("filter", NetworkTileFilter.class);
            registerNetworkTile("transposer", NetworkTileTransposer.class);
            registerNetworkTile("sortingmachine_in", NetworkTileSortingMachineInput.class);
            registerNetworkTile("sortingmachine_out", NetworkTileSortingMachineOutput.class);
            registerNetworkTile("retriever_in", NetworkTileRetrieverInput.class);
            registerNetworkTile("retriever_out", NetworkTileRetrieverOutput.class);
            registerNetworkTile("beamquarry", NetworkTileBeamQuarry.class);
            registerNetworkTile("breaker", NetworkTileBreaker.class);
            NetworkNodeRegistry.registerNetworkNode(Identifier.fromNamespaceAndPath(MOD_ID, "itemendpoint"), ItemNetworkEndpoint.class);
        });
    }

    private static void registerNetworkTile(String name, Class<? extends com.tridevmc.teckle.api.capabilities.WorldNetworkTile> clazz) {
        NetworkTileRegistry.registerNetworkTile(Identifier.fromNamespaceAndPath(MOD_ID, name), clazz);
    }

    private void onRegisterCapabilities(RegisterCapabilitiesEvent e) {
        for (var type : List.of(TeckleObjects.tileItemTube, TeckleObjects.tileFilter, TeckleObjects.tileTransposer,
                TeckleObjects.tileSortingMachine, TeckleObjects.tileRetriever, TeckleObjects.tileBreaker,
                TeckleObjects.tileBeamQuarry)) {
            e.registerBlockEntity(CapabilityWorldNetworkTile.NETWORK_TILE_CAPABILITY, type.get(),
                    (tile, side) -> ((TileNetworkMember) tile).getNetworkTile(side));
        }

        e.registerBlockEntity(Capabilities.Item.BLOCK, TeckleObjects.tileAlloyFurnace.get(),
                (tile, side) -> side == null ? null : tile.getItemHandler(side));
        e.registerBlockEntity(Capabilities.Item.BLOCK, TeckleObjects.tileFabricator.get(),
                (tile, side) -> tile.getStackHandler());
        e.registerBlockEntity(Capabilities.Item.BLOCK, TeckleObjects.tilePlacer.get(),
                (tile, side) -> side == tile.getFront() ? null : tile.getStackHandler());
        e.registerBlockEntity(Capabilities.Item.BLOCK, TeckleObjects.tileBeamQuarry.get(),
                (tile, side) -> tile.getItemHandler(side));
        e.registerBlockEntity(Capabilities.Energy.BLOCK, TeckleObjects.tileBeamQuarry.get(),
                (tile, side) -> side == null || side == tile.getFacing().getOpposite() ? null : tile.getEnergyStorage());
    }

    private void onInterModProcess(InterModProcessEvent e) {
        NetworkTileRegistry.handleIMCMessages(e.getIMCStream("RegisterTile"::equals));
    }

    private void onServerStarted(ServerStartedEvent e) {
        if (TeckleLog.INDEV || CONFIG.skipOreChecks)
            return;

        List<String> missing = new ArrayList<>();
        for (String ore : new String[]{"silver", "tin", "copper"}) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + ore));
            if (!BuiltInRegistries.ITEM.getTagOrEmpty(tag).iterator().hasNext())
                missing.add(ore);
        }

        if (!missing.isEmpty())
            TeckleLog.warn("Tin, silver and copper ingots are needed for Teckle's recipes, but there are none of: " + String.join(", ", missing));
    }

    private void onPlayerConnect(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer player && TeckleLog.isDeveloper(player))
            TeckleLog.developerPlayer = player;
    }

    private void onPlayerDisconnect(PlayerEvent.PlayerLoggedOutEvent e) {
        if (TeckleLog.isDeveloper(e.getEntity()))
            TeckleLog.developerPlayer = null;
    }
}