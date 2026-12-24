package com.tridevmc.teckle.common.worldnetwork.common;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleLog;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.neoforged.fml.InterModComms;

import javax.annotation.Nullable;
import java.util.stream.Stream;

/**
 * Handles all code related to the registration of Network Tiles, IMCs are forwarded here to be handled.
 */
public class NetworkTileRegistry {

    // Kept private, use delegate methods.
    private static final BiMap<Identifier, Class<? extends WorldNetworkTile>> REGISTRY = HashBiMap.create();

    /**
     * Register tiles from other mods, messages need to be a CompoundTag with an "id" and a "class".
     */
    public static void handleIMCMessages(Stream<InterModComms.IMCMessage> messages) {
        messages.forEach(NetworkTileRegistry::parseIMCMessage);
    }

    @SuppressWarnings("unchecked")
    private static void parseIMCMessage(InterModComms.IMCMessage msg) {
        if (!(msg.messageSupplier().get() instanceof CompoundTag receivedData))
            return;

        Identifier tileKey = Identifier.fromNamespaceAndPath(msg.senderModId(), receivedData.getStringOr("id", ""));
        String className = receivedData.getStringOr("class", "");

        Class<?> tileClass;
        try {
            tileClass = Class.forName(className);
        } catch (ClassNotFoundException e) {
            TeckleLog.error("Failed to get class " + className + " for network tile " + tileKey, e);
            return;
        }

        if (!WorldNetworkTile.class.isAssignableFrom(tileClass)) {
            TeckleLog.error("Tried to register a world network tile via IMC but received a class that does not extend WorldNetworkTile, it will be skipped. Mod: {}, Class: {}", msg.senderModId(), tileClass.getName());
            return;
        }

        registerNetworkTile(tileKey, (Class<? extends WorldNetworkTile>) tileClass);
    }

    public static void registerNetworkTile(Identifier id, Class<? extends WorldNetworkTile> clazz) {
        TeckleLog.info("Registering a network tile with the following key {}", id);
        if (REGISTRY.containsKey(id)) {
            TeckleLog.warn("A mod attempted to register a network tile with the same id twice, it will be skipped.");
            return;
        }

        try {
            clazz.getConstructor(Level.class, BlockPos.class, Direction.class);
        } catch (NoSuchMethodException e) {
            TeckleLog.error("Tried to register a world network tile but received a class that does not have a constructor matching (Level, BlockPos, Direction), it will be skipped. Mod: {}, Class: {}", id.getNamespace(), clazz.getName());
            return;
        }

        REGISTRY.put(id, clazz);
    }

    @Nullable
    public static WorldNetworkTile createNetworkTile(Identifier id, Level level, BlockPos pos, @Nullable Direction face) {
        Class<? extends WorldNetworkTile> clazz = REGISTRY.get(id);
        if (clazz == null) {
            TeckleLog.error("Unknown network tile {}, it will be skipped.", id);
            return null;
        }

        try {
            return clazz.getConstructor(Level.class, BlockPos.class, Direction.class).newInstance(level, pos, face);
        } catch (ReflectiveOperationException e) {
            TeckleLog.error("Failed to instantiate " + clazz.getName() + ", the network tile will be skipped.", e);
            return null;
        }
    }

    public static Identifier getNetworkTileName(Class<? extends WorldNetworkTile> entry) {
        return REGISTRY.inverse().get(entry);
    }
}