package com.tridevmc.teckle.common.tile.inv.pool;

import com.mojang.serialization.Codec;
import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps machine inventories outside of their block entities, so the network can still reach them while the machine's
 * chunk is unloaded.
 */
public class AdvancedStackHandlerPool extends SavedData {

    private static final Codec<AdvancedStackHandlerPool> CODEC = AdvancedStackHandlerEntry.CODEC.listOf()
            .xmap(AdvancedStackHandlerPool::new, AdvancedStackHandlerPool::entriesToSave);
    private static final SavedDataType<AdvancedStackHandlerPool> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("teckle", "stack_pool"), AdvancedStackHandlerPool::new, CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, AdvancedStackHandlerEntry> registeredHandlers = new HashMap<>();
    private ServerLevel level;

    private AdvancedStackHandlerPool() {
    }

    private AdvancedStackHandlerPool(List<AdvancedStackHandlerEntry> entries) {
        entries.forEach(e -> registeredHandlers.put(e.getId(), e));
    }

    public static AdvancedStackHandlerPool getPool(ServerLevel level) {
        AdvancedStackHandlerPool pool = level.getDataStorage().computeIfAbsent(TYPE);
        pool.level = level;
        return pool;
    }

    /**
     * Gets the entry with the given id, creating one if the id is unknown.
     */
    public AdvancedStackHandlerEntry getOrCreatePoolEntry(@Nullable UUID knownID, BlockPos pos, int handlerSize) {
        AdvancedStackHandlerEntry entry = knownID == null ? null : this.get(knownID);
        if (entry == null) {
            entry = new AdvancedStackHandlerEntry(knownID == null ? UUID.randomUUID() : knownID, pos,
                    new AdvancedItemStackHandler(handlerSize));
            registeredHandlers.put(entry.getId(), entry);
            TeckleLog.debug("Added handler to pool {}", entry);
        }
        return entry;
    }

    public AdvancedStackHandlerEntry get(UUID key) {
        return registeredHandlers.get(key);
    }

    public void remove(UUID key) {
        registeredHandlers.remove(key);
    }

    @Override
    public boolean isDirty() {
        return true;
    }

    private List<AdvancedStackHandlerEntry> entriesToSave() {
        // Sanity check, don't save inventories if there's nothing at the position they belong to.
        return registeredHandlers.values().stream()
                .filter(e -> level == null || !level.isLoaded(e.getPos()) || level.getBlockEntity(e.getPos()) != null)
                .toList();
    }
}