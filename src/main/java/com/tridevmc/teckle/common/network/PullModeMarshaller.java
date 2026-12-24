package com.tridevmc.teckle.common.network;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode.PullMode;
import io.netty.buffer.ByteBuf;

@RegisteredMarshaller(ids = "teckle:pullmode", channel = "network", acceptedTypes = PullMode.class)
public class PullModeMarshaller extends Marshaller<PullMode> {

    @Override
    public PullMode readFrom(ByteBuf buf) {
        return PullMode.create(buf.readByte());
    }

    @Override
    public void writeTo(ByteBuf buf, PullMode mode) {
        buf.writeByte(mode.getID());
    }
}
