package com.tridevmc.teckle.common.network;

import com.tridevmc.compound.network.marshallers.Marshaller;
import com.tridevmc.compound.network.marshallers.RegisteredMarshaller;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortMode;
import io.netty.buffer.ByteBuf;

@RegisteredMarshaller(ids = "teckle:sortmode", channel = "network", acceptedTypes = SortMode.class)
public class SortModeMarshaller extends Marshaller<SortMode> {

    @Override
    public SortMode readFrom(ByteBuf buf) {
        return SortMode.create(buf.readByte());
    }

    @Override
    public void writeTo(ByteBuf buf, SortMode mode) {
        buf.writeByte(mode.getID());
    }
}
