
package com.intelligentvillagers.network;

import com.intelligentvillagers.IntelligentVillagers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record AssignProfessionPayload(
        UUID villagerId,
        String profession
) implements CustomPacketPayload {

    public static final Type<AssignProfessionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(
                    IntelligentVillagers.MOD_ID,
                    "assign_profession"
            ));

    public static final StreamCodec<RegistryFriendlyByteBuf, AssignProfessionPayload> CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeUUID(payload.villagerId());
                        buffer.writeUtf(payload.profession());
                    },
                    buffer -> new AssignProfessionPayload(
                            buffer.readUUID(),
                            buffer.readUtf()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
