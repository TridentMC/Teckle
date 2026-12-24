package com.tridevmc.teckle.common.network;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.teckle.common.worldnetwork.common.pathing.WorldNetworkPath;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

@RegisteredMarshaller(ids = "teckle:path", channel = "network", acceptedTypes = WorldNetworkPath.class)
public class WorldNetworkPathMarshaller extends Marshaller<WorldNetworkPath> {

    @Override
    public WorldNetworkPath readFrom(ByteBuf buf) {
        return WorldNetworkPath.read(new FriendlyByteBuf(buf));
    }

    @Override
    public void writeTo(ByteBuf buf, WorldNetworkPath path) {
        path.write(new FriendlyByteBuf(buf));
    }
}