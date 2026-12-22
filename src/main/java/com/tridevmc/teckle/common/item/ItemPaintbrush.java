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

package com.tridevmc.teckle.common.item;

import com.tridevmc.teckle.common.tile.TileItemTube;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class ItemPaintbrush extends Item {

    // The vanilla blocks that can be repainted.
    private static final List<ColorCollection<Block>> PAINTABLE = List.of(Blocks.WOOL, Blocks.CARPET,
            Blocks.STAINED_GLASS, Blocks.STAINED_GLASS_PANE, Blocks.DYED_TERRACOTTA,
            Blocks.CONCRETE, Blocks.CONCRETE_POWDER);

    private final DyeColor colour;

    public ItemPaintbrush(Properties properties, DyeColor colour) {
        super(properties.stacksTo(1));
        this.colour = colour;
    }

    public DyeColor getColour() {
        return colour;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }

        if (level.getBlockEntity(pos) instanceof TileItemTube tube) {
            if (!level.isClientSide())
                tube.setColour(colour);
            return InteractionResult.SUCCESS;
        }

        BlockState state = level.getBlockState(pos);
        for (ColorCollection<Block> blocks : PAINTABLE) {
            if (blocks.asList().contains(state.getBlock()) && blocks.pick(colour) != state.getBlock()) {
                if (!level.isClientSide())
                    level.setBlockAndUpdate(pos, blocks.pick(colour).withPropertiesOf(state));
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }
}