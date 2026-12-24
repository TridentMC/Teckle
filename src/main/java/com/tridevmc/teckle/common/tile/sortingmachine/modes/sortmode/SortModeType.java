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

package com.tridevmc.teckle.common.tile.sortingmachine.modes.sortmode;

import org.joml.Vector2i;

public enum SortModeType {
    COMPARTMENT(176, 26, "sortmodetype.compartment", SortMode.COMPARTMENT_FULL_MATCH_SELECTOR, SortMode.COMPARTMENT_FULL_MATCH),
    SLOT(192, 26, "sortmodetype.slot", SortMode.SLOT_ANY_STACK, SortMode.SLOT_FULL_STACK);

    private final int x, y, minID, maxID;
    private final String unlocalizedName;

    SortModeType(int x, int y, String unlocalizedName, int minID, int maxID) {
        this.x = x;
        this.y = y;
        this.unlocalizedName = unlocalizedName;
        this.minID = minID;
        this.maxID = maxID;
    }

    public Vector2i textureOffset() {
        return new Vector2i(x, y);
    }

    public int minID() {
        return minID;
    }

    public int maxID() {
        return maxID;
    }

    public String getTranslationKey() {
        return unlocalizedName;
    }

    public int getDefaultMode() {
        return minID;
    }
}