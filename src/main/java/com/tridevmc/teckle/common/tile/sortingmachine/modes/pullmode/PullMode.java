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

package com.tridevmc.teckle.common.tile.sortingmachine.modes.pullmode;

import com.tridevmc.teckle.common.tile.sortingmachine.TileSortingMachine;
import net.minecraft.nbt.CompoundTag;
import org.joml.Vector2i;

import java.util.List;
import java.util.function.Supplier;

public abstract class PullMode {

    /**
     * All of the pull modes, the index of a mode is its id.
     */
    public static final List<Supplier<PullMode>> PULL_MODES = List.of(PullModeSingleStep::new, PullModeSingleSweep::new, PullModeAuto::new);

    public static final int SINGLE_STEP = 0;
    public static final int SINGLE_SWEEP = 1;
    public static final int AUTOMATIC = 2;

    private final int id, x, y;
    private final String unlocalizedName;

    private boolean paused;

    public PullMode(int id, int x, int y, String unlocalizedName) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.unlocalizedName = unlocalizedName;
    }

    public static PullMode create(int id) {
        return PULL_MODES.get(id >= 0 && id < PULL_MODES.size() ? id : SINGLE_STEP).get();
    }

    public int getID() {
        return id;
    }

    public String getTranslationKey() {
        return unlocalizedName;
    }

    public Vector2i textureOffset() {
        return new Vector2i(x, y);
    }

    public boolean isPaused() {
        return paused;
    }

    public void pause() {
        paused = true;
    }

    public void unpause() {
        paused = false;
    }

    public abstract void onPulse(TileSortingMachine sortingMachine);

    public abstract void onTick(TileSortingMachine sortingMachine);

    public void save(CompoundTag tag) {
        tag.putBoolean("isPaused", isPaused());
    }

    public void load(CompoundTag tag) {
        this.paused = tag.getBooleanOr("isPaused", false);
    }
}