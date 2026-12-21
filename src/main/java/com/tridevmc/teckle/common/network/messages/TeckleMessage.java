package com.tridevmc.teckle.common.network.messages;

import com.elytradev.concrete.network.Message;
import com.tridevmc.teckle.common.network.TeckleNetworking;

public abstract class TeckleMessage extends Message {
    public TeckleMessage() {
        super(TeckleNetworking.NETWORK);
    }
}
