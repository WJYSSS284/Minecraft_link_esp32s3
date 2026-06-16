package com.wjys.esplink.network;

import com.wjys.esplink.ESPLink;
import com.wjys.esplink.block.EspControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundUpdateConfigPacket(
        BlockPos pos,
        String ipAddress,
        int port,
        String deviceId
) implements CustomPacketPayload {

    public static final Type<ServerboundUpdateConfigPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ESPLink.MODID, "update_config"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundUpdateConfigPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ServerboundUpdateConfigPacket decode(RegistryFriendlyByteBuf buf) {
                    BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                    String ip = buf.readUtf();
                    int port = buf.readInt();
                    String id = buf.readUtf();
                    return new ServerboundUpdateConfigPacket(pos, ip, port, id);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ServerboundUpdateConfigPacket p) {
                    BlockPos.STREAM_CODEC.encode(buf, p.pos);
                    buf.writeUtf(p.ipAddress);
                    buf.writeInt(p.port);
                    buf.writeUtf(p.deviceId);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundUpdateConfigPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getBlockEntity(packet.pos) instanceof EspControllerBlockEntity be) {
                be.setConnectionConfig(packet.ipAddress, packet.port, packet.deviceId);
            }
        });
    }
}
