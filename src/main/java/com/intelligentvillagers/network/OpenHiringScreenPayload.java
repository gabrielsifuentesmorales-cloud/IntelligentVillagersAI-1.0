
package com.intelligentvillagers.network;

import com.intelligentvillagers.IntelligentVillagers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenHiringScreenPayload(
        int entityId,
        String profession,
        boolean hired
) implements CustomPacketPayload {

    public static final Type<OpenHiringScreenPayload> TYPE =
            new Type<>(
                    ResourceLocation.fromNamespaceAndPath(
                            IntelligentVillagers.MOD_ID,
                            "open_hiring_screen"
                    )
            );

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenHiringScreenPayload> CODEC =
            StreamCodec.of(
                    (buffer, payload) -> {
                        buffer.writeVarInt(payload.entityId());
                        buffer.writeUtf(payload.profession());
                        buffer.writeBoolean(payload.hired());
                    },
                    buffer -> new OpenHiringScreenPayload(
                            buffer.readVarInt(),
                            buffer.readUtf(),
                            buffer.readBoolean()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
