package com.tridevmc.teckle.common.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.Optional;

/**
 * The template stored on a blueprint. The result is stored with it as clients don't know about recipes.
 */
public record BlueprintData(ItemContainerContents ingredients, Optional<ItemStackTemplate> result) {

    public static final Codec<BlueprintData> CODEC = RecordCodecBuilder.create(i -> i.group(
            ItemContainerContents.CODEC.fieldOf("ingredients").forGetter(BlueprintData::ingredients),
            ItemStackTemplate.CODEC.optionalFieldOf("result").forGetter(BlueprintData::result)
    ).apply(i, BlueprintData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BlueprintData> STREAM_CODEC = StreamCodec.composite(
            ItemContainerContents.STREAM_CODEC, BlueprintData::ingredients,
            ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), BlueprintData::result,
            BlueprintData::new);
}