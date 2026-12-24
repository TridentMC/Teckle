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

import com.tridevmc.teckle.common.block.BlockAlloyFurnace;
import com.tridevmc.teckle.common.block.BlockBeamQuarry;
import com.tridevmc.teckle.common.block.BlockItemTube;
import com.tridevmc.teckle.common.block.BlockLitMachine;
import com.tridevmc.teckle.common.block.BlockPlacer;
import com.tridevmc.teckle.common.block.BlockTeckleEntity;
import com.tridevmc.teckle.common.block.BlockTransposer;
import com.tridevmc.teckle.common.container.ContainerAlloyFurnace;
import com.tridevmc.teckle.common.container.ContainerBeamQuarry;
import com.tridevmc.teckle.common.container.ContainerFabricator;
import com.tridevmc.teckle.common.container.ContainerFilter;
import com.tridevmc.teckle.common.container.ContainerPlacer;
import com.tridevmc.teckle.common.container.ContainerRetriever;
import com.tridevmc.teckle.common.container.ContainerSortingMachine;
import com.tridevmc.teckle.common.container.TeckleMenu;
import com.tridevmc.teckle.common.crafting.AlloyInput;
import com.tridevmc.teckle.common.crafting.AlloyRecipe;
import com.tridevmc.teckle.common.item.BlueprintData;
import com.tridevmc.teckle.common.item.ItemBlade;
import com.tridevmc.teckle.common.item.ItemBlueprint;
import com.tridevmc.teckle.common.item.ItemPaintbrush;
import com.tridevmc.teckle.common.tile.TileAlloyFurnace;
import com.tridevmc.teckle.common.tile.TileBeamQuarry;
import com.tridevmc.teckle.common.tile.TileBreaker;
import com.tridevmc.teckle.common.tile.TileFabricator;
import com.tridevmc.teckle.common.tile.TileFilter;
import com.tridevmc.teckle.common.tile.TileItemTube;
import com.tridevmc.teckle.common.tile.TilePlacer;
import com.tridevmc.teckle.common.tile.TileTransposer;
import com.tridevmc.teckle.common.tile.retriever.TileRetriever;
import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Registration is here, to keep the mod class nice and small.
 */
public class TeckleObjects {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TeckleMod.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TeckleMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, TeckleMod.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, TeckleMod.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TeckleMod.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, TeckleMod.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, TeckleMod.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TeckleMod.MOD_ID);

    public static final DeferredBlock<BlockItemTube> blockItemTube = registerBlock("tube.item",
            BlockItemTube::new, () -> machine(MapColor.METAL, 0.25F).noOcclusion());
    public static final DeferredBlock<BlockTransposer> blockFilter = registerBlock("filter",
            p -> new BlockTransposer(p, TileFilter::new), () -> machine(MapColor.STONE, 2));
    public static final DeferredBlock<BlockTransposer> blockTransposer = registerBlock("transposer",
            p -> new BlockTransposer(p, TileTransposer::new), () -> machine(MapColor.STONE, 2));
    public static final DeferredBlock<BlockLitMachine<TileSortingMachine>> blockSortingMachine = registerBlock("sortingmachine",
            p -> new BlockLitMachine<>(p, TileSortingMachine::new, TileSortingMachine.class,
                    machine -> machine.getPullMode().onPulse(machine)), () -> machine(MapColor.METAL, 2));
    public static final DeferredBlock<BlockLitMachine<TileRetriever>> blockRetriever = registerBlock("retriever",
            p -> new BlockLitMachine<>(p, TileRetriever::new, TileRetriever.class, TileRetriever::onPulse),
            () -> machine(MapColor.METAL, 2));
    public static final DeferredBlock<BlockAlloyFurnace> blockAlloyFurnace = registerBlock("alloyfurnace",
            BlockAlloyFurnace::new, () -> machine(MapColor.STONE, 2));
    public static final DeferredBlock<BlockTeckleEntity> blockFabricator = registerBlock("fabricator",
            p -> new BlockTeckleEntity(p, TileFabricator::new), () -> machine(MapColor.METAL, 2));
    public static final DeferredBlock<DropExperienceBlock> blockNikoliteOre = registerBlock("nikolite_ore",
            p -> new DropExperienceBlock(UniformInt.of(1, 5), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3, 3).requiresCorrectToolForDrops());
    public static final DeferredBlock<DropExperienceBlock> blockDeepslateNikoliteOre = registerBlock("deepslate_nikolite_ore",
            p -> new DropExperienceBlock(UniformInt.of(1, 5), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5F, 3).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());
    public static final DeferredBlock<BlockBeamQuarry> blockBeamQuarry = registerBlock("beamquarry",
            BlockBeamQuarry::new, () -> machine(MapColor.METAL, 2));
    public static final DeferredBlock<BlockTransposer> blockBreaker = registerBlock("breaker",
            p -> new BlockTransposer(p, TileBreaker::new), () -> machine(MapColor.STONE, 2));
    public static final DeferredBlock<BlockPlacer> blockPlacer = registerBlock("placer",
            BlockPlacer::new, () -> machine(MapColor.STONE, 2));
    public static final DeferredBlock<Block> blockCompactedRedAlloy = registerBlock("compacted_redalloy",
            Block::new, () -> compacted(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> blockCompactedBlueAlloy = registerBlock("compacted_bluealloy",
            Block::new, () -> compacted(MapColor.COLOR_BLUE));

    public static final Map<DyeColor, DeferredItem<ItemPaintbrush>> itemPaintbrushes = registerPaintbrushes();
    public static final DeferredItem<ItemBlade> itemBlade = ITEMS.registerItem("blade", ItemBlade::new);
    public static final DeferredItem<Item> itemNikolite = ITEMS.registerSimpleItem("nikolite");
    public static final DeferredItem<Item> itemSiliconBoule = ITEMS.registerSimpleItem("siliconboule");
    public static final DeferredItem<Item> itemSiliconWafer = ITEMS.registerSimpleItem("siliconwafer");
    public static final DeferredItem<Item> itemSiliconWaferRed = ITEMS.registerSimpleItem("siliconwafer_red");
    public static final DeferredItem<Item> itemSiliconWaferBlue = ITEMS.registerSimpleItem("siliconwafer_blue");
    public static final DeferredItem<Item> itemIngotBrass = ITEMS.registerSimpleItem("ingot_brass");
    public static final DeferredItem<Item> itemIngotRedAlloy = ITEMS.registerSimpleItem("ingot_redalloy");
    public static final DeferredItem<Item> itemIngotBlueAlloy = ITEMS.registerSimpleItem("ingot_bluealloy");
    public static final DeferredItem<Item> elytraLogo = ITEMS.registerSimpleItem("elytralogo");
    public static final DeferredItem<ItemBlueprint> itemBlueprint = ITEMS.registerItem("blueprint", ItemBlueprint::new);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileItemTube>> tileItemTube = registerTile("tube", TileItemTube::new, blockItemTube);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileFilter>> tileFilter = registerTile("filter", TileFilter::new, blockFilter);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileTransposer>> tileTransposer = registerTile("transposer", TileTransposer::new, blockTransposer);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileSortingMachine>> tileSortingMachine = registerTile("sortingmachine", TileSortingMachine::new, blockSortingMachine);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileFabricator>> tileFabricator = registerTile("fabricator", TileFabricator::new, blockFabricator);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileAlloyFurnace>> tileAlloyFurnace = registerTile("alloyfurnace", TileAlloyFurnace::new, blockAlloyFurnace);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileRetriever>> tileRetriever = registerTile("retriever", TileRetriever::new, blockRetriever);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileBeamQuarry>> tileBeamQuarry = registerTile("beamquarry", TileBeamQuarry::new, blockBeamQuarry);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TileBreaker>> tileBreaker = registerTile("breaker", TileBreaker::new, blockBreaker);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TilePlacer>> tilePlacer = registerTile("placer", TilePlacer::new, blockPlacer);

    public static final DeferredHolder<MenuType<?>, MenuType<ContainerAlloyFurnace>> menuAlloyFurnace =
            registerMenu("alloyfurnace", TileAlloyFurnace.class, ContainerAlloyFurnace::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerBeamQuarry>> menuBeamQuarry =
            registerMenu("beamquarry", TileBeamQuarry.class, ContainerBeamQuarry::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerFabricator>> menuFabricator =
            registerMenu("fabricator", TileFabricator.class, ContainerFabricator::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerFilter>> menuFilter =
            registerMenu("filter", TileFilter.class, ContainerFilter::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerPlacer>> menuPlacer =
            registerMenu("placer", TilePlacer.class, ContainerPlacer::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerRetriever>> menuRetriever =
            registerMenu("retriever", TileRetriever.class, ContainerRetriever::new);
    public static final DeferredHolder<MenuType<?>, MenuType<ContainerSortingMachine>> menuSortingMachine =
            registerMenu("sortingmachine", TileSortingMachine.class, ContainerSortingMachine::new);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlueprintData>> blueprintData =
            COMPONENTS.registerComponentType("blueprint", builder -> builder.persistent(BlueprintData.CODEC).networkSynchronized(BlueprintData.STREAM_CODEC));

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlloyRecipe>> alloyingType =
            RECIPE_TYPES.register("alloying", RecipeType::simple);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AlloyRecipe>> alloyingSerializer =
            RECIPE_SERIALIZERS.register("alloying", () -> new RecipeSerializer<>(AlloyRecipe.CODEC, AlloyRecipe.STREAM_CODEC));

    static {
        TABS.register(TeckleMod.MOD_ID, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.teckle"))
                .icon(() -> new ItemStack(blockAlloyFurnace.get()))
                .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TILES.register(modBus);
        MENUS.register(modBus);
        COMPONENTS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        TABS.register(modBus);
    }

    private static BlockBehaviour.Properties machine(MapColor colour, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(hardness, 6).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties compacted(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(4, 4).requiresCorrectToolForDrops();
    }

    private static <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, B> factory,
                                                                    java.util.function.Supplier<BlockBehaviour.Properties> properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, properties);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static Map<DyeColor, DeferredItem<ItemPaintbrush>> registerPaintbrushes() {
        Map<DyeColor, DeferredItem<ItemPaintbrush>> brushes = new EnumMap<>(DyeColor.class);
        for (DyeColor colour : DyeColor.values()) {
            brushes.put(colour, ITEMS.registerItem("paintbrush_" + colour.getName(), p -> new ItemPaintbrush(p, colour)));
        }
        return brushes;
    }

    private static <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> registerTile(
            String name, BlockEntityType.BlockEntitySupplier<T> factory, DeferredBlock<?> block) {
        return TILES.register(name, () -> new BlockEntityType<>(factory, block.get()));
    }

    private static <M extends TeckleMenu<T>, T extends BlockEntity> DeferredHolder<MenuType<?>, MenuType<M>> registerMenu(
            String name, Class<T> tileType, MenuFactory<M, T> factory) {
        // The position of the tile gets sent to the client when the menu opens.
        return MENUS.register(name, () -> IMenuTypeExtension.create((containerId, inventory, data) ->
                factory.create(containerId, inventory, tileType.cast(inventory.player.level().getBlockEntity(data.readBlockPos())))));
    }

    private interface MenuFactory<M, T> {
        M create(int containerId, net.minecraft.world.entity.player.Inventory inventory, T tile);
    }
}