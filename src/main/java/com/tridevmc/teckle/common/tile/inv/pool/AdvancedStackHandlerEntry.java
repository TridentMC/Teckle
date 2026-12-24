package com.tridevmc.teckle.common.tile.inv.pool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * Entry in the advancedhandler pool, used for serialization and deserialization. Stores the handler, the id,
 * and the position in the world (if applicable)
 */
public class AdvancedStackHandlerEntry {

    public static final Codec<AdvancedStackHandlerEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(AdvancedStackHandlerEntry::getId),
            BlockPos.CODEC.fieldOf("pos").forGetter(AdvancedStackHandlerEntry::getPos),
            ItemStack.OPTIONAL_CODEC.listOf().fieldOf("stacks").forGetter(e -> List.copyOf(e.getHandler().getStacks()))
    ).apply(instance, AdvancedStackHandlerEntry::load));

    private final BlockPos pos;
    private final UUID id;
    private final AdvancedItemStackHandler handler;

    public AdvancedStackHandlerEntry(UUID id, BlockPos pos, AdvancedItemStackHandler handler) {
        this.id = id;
        this.pos = pos;
        this.handler = handler;
    }

    private static AdvancedStackHandlerEntry load(UUID id, BlockPos pos, List<ItemStack> stacks) {
        AdvancedItemStackHandler handler = new AdvancedItemStackHandler(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            handler.getStacks().set(i, stacks.get(i).copy());
        }
        return new AdvancedStackHandlerEntry(id, pos, handler);
    }

    public BlockPos getPos() {
        return pos;
    }

    public UUID getId() {
        return id;
    }

    public AdvancedItemStackHandler getHandler() {
        return handler;
    }

    @Override
    public String toString() {
        return "AdvancedStackHandlerEntry{" +
                "pos=" + getPos() +
                ", id=" + getId() +
                ", handler=" + getHandler() +
                '}';
    }
}