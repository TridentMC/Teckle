/*
 *    Copyright 2017 Benjamin K (darkevilmac)
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.tridevmc.teckle.common.worldnetwork.common.pathing;

import com.tridevmc.teckle.common.TeckleLog;
import com.tridevmc.teckle.common.worldnetwork.common.DummyWorldNetworkEndpoint;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public class WorldNetworkPath {

    private final List<PathNode> path = new ArrayList<>();
    private int index = -1;

    public static WorldNetworkPath createPath(EndpointData endNode) {
        WorldNetworkPath path = new WorldNetworkPath();

        path.path.add(endNode.node);

        PathNode from = endNode.node.from;
        while (from != null) {
            path.path.add(0, from);
            // the best code ive ever written right here.
            from = from.from;
        }

        return path;
    }

    public static WorldNetworkPath read(FriendlyByteBuf buf) {
        WorldNetworkPath out = new WorldNetworkPath();
        int size = buf.readVarInt();
        for (int i = 0; i < size; i++) {
            BlockPos pos = buf.readBlockPos();
            int faceIndex = buf.readByte();
            Direction capFace = faceIndex == -1 ? null : Direction.values()[faceIndex];

            WorldNetworkNode networkNode = new WorldNetworkNode(null, pos, capFace);
            if (i == size - 1) {
                networkNode = new DummyWorldNetworkEndpoint(null, pos);
            }
            PathNode from = i == 0 ? null : out.path.get(i - 1);
            out.path.add(new PathNode(from, networkNode, capFace));
        }
        return out;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(path.size());
        for (PathNode pathNode : path) {
            buf.writeBlockPos(pathNode.realNode.getPosition());
            buf.writeByte(pathNode.faceFrom != null ? pathNode.faceFrom.ordinal() : -1);
        }
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public List<PathNode> getPath() {
        return path;
    }

    /**
     * @return the positions of all nodes in the path.
     */
    public List<BlockPos> pathPositions() {
        List<BlockPos> out = new ArrayList<>();
        for (PathNode aPath : path) {
            out.add(aPath.realNode.getPosition());
        }
        return out;
    }

    /**
     * @return the next node in the path, moving along the path. NONE if the end of the path has been reached.
     */
    public WorldNetworkNode next() {
        index++;
        if (index >= path.size()) {
            TeckleLog.warn("Failed to get next node in path.");
            return WorldNetworkNode.NONE;
        }
        WorldNetworkNode currentNode = path.get(index).realNode;
        return currentNode != null ? currentNode : WorldNetworkNode.NONE;
    }

    /**
     * @return the previous node in the path, moving backwards along the path.
     */
    public WorldNetworkNode prev() {
        index--;
        WorldNetworkNode currentNode = path.get(index).realNode;
        return currentNode != null ? currentNode : WorldNetworkNode.NONE;
    }

    public PathNode getEnd() {
        return path.get(path.size() - 1);
    }
}