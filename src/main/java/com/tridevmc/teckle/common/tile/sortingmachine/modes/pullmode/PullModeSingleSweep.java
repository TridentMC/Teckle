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
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModeFullMatchSelector;
import com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode.SortModePartialMatchSelector;
import net.minecraft.nbt.CompoundTag;

public class PullModeSingleSweep extends PullMode {

    public int remainingSweeps = 0;
    public int selectorIncrementsRemaining = 0;
    public int coolDown = 4;

    public PullModeSingleSweep() {
        super(SINGLE_SWEEP, 208, 42, "pullmode.singlesweep");
    }

    @Override
    public void onPulse(TileSortingMachine sortingMachine) {
        remainingSweeps++;
        selectorIncrementsRemaining = 8 - sortingMachine.getSortMode().selectorPosition(sortingMachine);
    }

    @Override
    public void onTick(TileSortingMachine sortingMachine) {
        if (isPaused())
            return;

        // Quick check that this pull mode will work with our sort mode as this is only actually useful on a certain set of modes.
        // The UI should prevent this from happening so this is essentially just a sanity check.
        if (sortingMachine.getSortMode().getClass() != SortModeFullMatchSelector.class && sortingMachine.getSortMode().getClass() != SortModePartialMatchSelector.class) {
            sortingMachine.setPullMode(PullMode.create(SINGLE_STEP));
            return;
        }

        if (remainingSweeps > 0) {
            if (coolDown <= 0) {
                if (selectorIncrementsRemaining > 0) {
                    if (sortingMachine.getSortMode().pulse(sortingMachine, this)) {
                        selectorIncrementsRemaining = 8 - sortingMachine.getSortMode().selectorPosition(sortingMachine);
                        if (selectorIncrementsRemaining <= 0) {
                            remainingSweeps--;
                            selectorIncrementsRemaining = 8;
                        }
                    }
                }

                coolDown = 4;
            }

            if (coolDown > 0)
                coolDown--;
        }
    }

    @Override
    public void save(CompoundTag tag) {
        super.save(tag);
        tag.putInt("cooldown", coolDown);
        tag.putInt("remainingSweeps", remainingSweeps);
        tag.putInt("selectorIncrementsRemaining", selectorIncrementsRemaining);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.remainingSweeps = tag.getIntOr("remainingSweeps", 0);
        this.selectorIncrementsRemaining = tag.getIntOr("selectorIncrementsRemaining", 0);
        this.coolDown = tag.getIntOr("cooldown", coolDown);
    }
}