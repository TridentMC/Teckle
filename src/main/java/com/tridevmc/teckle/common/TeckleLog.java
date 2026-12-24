package com.tridevmc.teckle.common;

import com.tridevmc.teckle.common.network.messages.clientbound.DebugReceiverMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.loading.FMLEnvironment;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TeckleLog {

    public static final Logger LOG = LogManager.getLogger("teckle");
    public static final boolean INDEV = !FMLEnvironment.isProduction();
    public static ServerPlayer developerPlayer;
    /**
     * Determines if debug messages get sent to the developer's chat.
     */
    public static boolean debugChatActive;

    public static boolean isDeveloper(Player player) {
        return "darkevilmac".equals(player.getGameProfile().name());
    }

    private static void sendToDeveloper(String message) {
        if (developerPlayer != null)
            new DebugReceiverMessage(message).sendTo(developerPlayer);
    }

    public static void debug(Object message) {
        if (INDEV)
            LOG.debug(message);
        sendToDeveloper(String.valueOf(message));
    }

    public static void debug(Object message, Throwable t) {
        if (INDEV)
            LOG.debug(message, t);
        sendToDeveloper(message + " " + t);
    }

    public static void debug(String message) {
        if (INDEV)
            LOG.debug(message);
        sendToDeveloper(message);
    }

    public static void debug(String message, Object... params) {
        if (INDEV)
            LOG.info(message, params);
        if (developerPlayer != null)
            sendToDeveloper(String.format(message, params));
    }

    public static void debug(String message, Throwable t) {
        if (INDEV)
            LOG.debug(message, t);
        sendToDeveloper(message + " " + t);
    }

    public static void error(Object message) {
        LOG.error(message);
        sendToDeveloper(String.valueOf(message));
    }

    public static void error(Object message, Throwable t) {
        LOG.error(message, t);
        sendToDeveloper(message + " " + t);
    }

    public static void error(String message) {
        LOG.error(message);
        sendToDeveloper(message);
    }

    public static void error(String message, Object... params) {
        LOG.error(message, params);
        sendToDeveloper(String.format(message, params));
    }

    public static void error(String message, Throwable t) {
        LOG.error(message, t);
        sendToDeveloper(message + " " + t);
    }

    public static void fatal(Object message) {
        LOG.fatal(message);
    }

    public static void fatal(Object message, Throwable t) {
        LOG.fatal(message, t);
    }

    public static void fatal(String message) {
        LOG.fatal(message);
    }

    public static void fatal(String message, Object... params) {
        LOG.fatal(message, params);
    }

    public static void fatal(String message, Throwable t) {
        LOG.fatal(message, t);
    }

    public static void info(Object message) {
        LOG.info(message);
    }

    public static void info(Object message, Throwable t) {
        LOG.info(message, t);
    }

    public static void info(String message) {
        LOG.info(message);
    }

    public static void info(String message, Object... params) {
        LOG.info(message, params);
    }

    public static void info(String message, Throwable t) {
        LOG.info(message, t);
    }

    public static void warn(Object message) {
        LOG.warn(message);
    }

    public static void warn(Object message, Throwable t) {
        LOG.warn(message, t);
    }

    public static void warn(String message) {
        LOG.warn(message);
    }

    public static void warn(String message, Object... params) {
        LOG.warn(message, params);
    }
}