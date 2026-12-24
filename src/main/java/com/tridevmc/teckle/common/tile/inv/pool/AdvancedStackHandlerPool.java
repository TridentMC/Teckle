package com.tridevmc.teckle.common.tile.inv.pool;

import com.mojang.serialization.Codec;
import com.tridevmc.teckle.common.TeckleDataStorage;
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
 * Stores inventories outside of tiles, lets networks use them when the tile isn't loaded.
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
        entries.forEach(this::addEntry);
    }

    public static AdvancedStackHandlerPool getPool(ServerLevel level) {
        AdvancedStackHandlerPool pool = TeckleDataStorage.get(level).computeIfAbsent(TYPE);
        pool.level = level;
        return pool;
    }

    /**
     * Get or create a pool entry and id with a size given.
     *
     * @param knownID     the id to search for if already known, null to generate a new entry.
     * @param pos         the position associated with the stack handler entry.
     * @param handlerSize the size of the stackhandler.
     * @return the handler.
     */
    public AdvancedStackHandlerEntry getOrCreatePoolEntry(@Nullable UUID knownID, BlockPos pos, int handlerSize) {
        AdvancedStackHandlerEntry entry = knownID == null ? null : this.get(knownID);
        if (entry == null) {
            entry = new AdvancedStackHandlerEntry(knownID == null ? UUID.randomUUID() : knownID, pos,
                    new AdvancedItemStackHandler(handlerSize));
            addEntry(entry);
            markChanged(entry);
            TeckleLog.debug("Added handler to pool {}", entry);
        }
        return entry;
    }

    private void addEntry(AdvancedStackHandlerEntry entry) {
        entry.getHandler().withChangeListener(slot -> markChanged(entry));
        registeredHandlers.put(entry.getId(), entry);
    }

    private void markChanged(AdvancedStackHandlerEntry entry) {
        setDirty();
        TeckleDataStorage.get(level).markChanged(entry.getPos());
    }

    public AdvancedStackHandlerEntry get(UUID key) {
        return registeredHandlers.get(key);
    }

    public void remove(UUID key) {
        registeredHandlers.remove(key);
        setDirty();
    }

    private List<AdvancedStackHandlerEntry> entriesToSave() {
        // sanity check, makes sure we don't save stuff if there's nothing at the position this handler is at.
        return registeredHandlers.values().stream()
                .filter(e -> level == null || !level.isLoaded(e.getPos()) || level.getBlockEntity(e.getPos()) != null)
                .toList();
    }
}