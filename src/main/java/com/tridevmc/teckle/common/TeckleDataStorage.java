package com.tridevmc.teckle.common;

import com.tridevmc.compound.core.reflect.WrappedField;
import com.tridevmc.compound.core.reflect.WrappedMethod;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkDataEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Saves our data at the same time as the chunks it goes with, keeps them from disagreeing after a crash.
 */
public class TeckleDataStorage {

    // Same as the game does for chunks.
    private static final int SAVE_INTERVAL = 10000;
    private static final WrappedMethod<Boolean> SAVE_CHUNK = WrappedMethod.create(ChunkMap.class, "save", ChunkAccess.class);
    private static final WrappedField<Long2LongMap> NEXT_CHUNK_SAVE_TIME = WrappedField.create(ChunkMap.class, "nextChunkSaveTime");
    private static final Map<ServerLevel, TeckleDataStorage> STORAGES = new HashMap<>();

    private final ServerLevel level;
    private final SavedDataStorage storage;
    private final Set<ChunkPos> changedChunks = new HashSet<>();
    private long nextSaveTime = 0;

    private TeckleDataStorage(ServerLevel level) {
        MinecraftServer server = level.getServer();
        this.level = level;
        this.storage = new SavedDataStorage(level,
                DimensionType.getStorageFolder(level.dimension(), server.getWorldPath(LevelResource.ROOT)).resolve("data"),
                server.getFixerUpper(), level.registryAccess());
    }

    public static TeckleDataStorage get(ServerLevel level) {
        return STORAGES.computeIfAbsent(level, TeckleDataStorage::new);
    }

    @SubscribeEvent
    public static void onChunkSave(ChunkDataEvent.Save e) {
        // One of our chunks is being saved, everything else has to go with it.
        if (e.getLevel() instanceof ServerLevel level && get(level).changedChunks.contains(e.getChunk().getPos()))
            get(level).nextSaveTime = 0;
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel level && !level.noSave && Util.getMillis() >= get(level).nextSaveTime)
            get(level).save();
    }

    @SubscribeEvent
    public static void onLevelSave(LevelEvent.Save e) {
        if (e.getLevel() instanceof ServerLevel level)
            get(level).save();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel level) {
            TeckleDataStorage data = STORAGES.remove(level);
            if (data != null)
                data.storage.close();
        }
    }

    public <T extends SavedData> T computeIfAbsent(SavedDataType<T> type) {
        return storage.computeIfAbsent(type);
    }

    /**
     * Mark the chunk at the given position to be saved with our data, includes anything right beside it.
     */
    public void markChanged(BlockPos pos) {
        changedChunks.add(ChunkPos.containing(pos));
        changedChunks.add(ChunkPos.containing(pos.north()));
        changedChunks.add(ChunkPos.containing(pos.south()));
        changedChunks.add(ChunkPos.containing(pos.east()));
        changedChunks.add(ChunkPos.containing(pos.west()));
    }

    private void save() {
        nextSaveTime = Util.getMillis() + SAVE_INTERVAL;
        ChunkMap chunkMap = level.getChunkSource().chunkMap;
        List<ChunkPos> toSave = List.copyOf(changedChunks);
        changedChunks.clear();
        for (ChunkPos chunkPos : toSave) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z());
            // Does nothing if the chunk is already saved.
            if (chunk != null && SAVE_CHUNK.invoke(chunkMap, true, new Object[]{chunk}))
                NEXT_CHUNK_SAVE_TIME.get(chunkMap).put(chunkPos.pack(), nextSaveTime);
        }
        storage.scheduleSave();
    }
}