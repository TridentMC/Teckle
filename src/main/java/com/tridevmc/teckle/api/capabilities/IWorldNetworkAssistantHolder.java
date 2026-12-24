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

package com.tridevmc.teckle.api.capabilities;

import javax.annotation.Nullable;

/**
 * Holds world network assistants for different types.
 */
public interface IWorldNetworkAssistantHolder {

    /**
     * Get an assistant for the given type, default types are ItemStack
     *
     * @param type the type of assistant.
     * @return the assistant matching the given type.
     */
    @Nullable
    <T> IWorldNetworkAssistant<T> getAssistant(Class<T> type);

    /**
     * Add an assistant for the given type.
     *
     * @param type      the type to add.
     * @param assistant the assistant for that type.
     * @return the already existing assistant if one is present, or the given assistant if its the only one matching.
     */
    <T> IWorldNetworkAssistant<T> addAssistant(Class<T> type, IWorldNetworkAssistant<T> assistant);
}