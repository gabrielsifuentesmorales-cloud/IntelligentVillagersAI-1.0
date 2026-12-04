
package com.intelligentvillagers.network;

import com.intelligentvillagers.IntelligentVillagers;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record HireVillagerPayload(UUID villagerId)
        implements CustomPacketPayload {

    public static final Type<HireVillagerPayload> TYPE =
            new Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            IntelligentVillagers.MOD_ID,
                            "hire_villager"
                    )
            );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            HireVillagerPayload
            > CODEC = StreamCodec.of(
            (buffer, payload) ->
                    buffer.writeUUID(payload.villagerId()),

            buffer ->
                    new HireVillagerPayload(buffer.readUUID())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
