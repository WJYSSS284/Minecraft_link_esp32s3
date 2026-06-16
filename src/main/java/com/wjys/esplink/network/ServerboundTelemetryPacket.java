package com.wjys.esplink.network;

import com.wjys.esplink.ESPLink;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import com.wjys.esplink.block.EspControllerBlockEntity;

public record ServerboundTelemetryPacket(
        BlockPos pos,
        float pitch,
        float roll,
        float yaw,
        float odometer,
        float speed,
        float battery
) implements CustomPacketPayload {

    public static final Type<ServerboundTelemetryPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ESPLink.MODID, "telemetry"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundTelemetryPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ServerboundTelemetryPacket decode(RegistryFriendlyByteBuf buf) {
                    BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                    float pitch = buf.readFloat();
                    float roll = buf.readFloat();
                    float yaw = buf.readFloat();
                    float odometer = buf.readFloat();
                    float speed = buf.readFloat();
                    float battery = buf.readFloat();
                    return new ServerboundTelemetryPacket(pos, pitch, roll, yaw, odometer, speed, battery);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ServerboundTelemetryPacket p) {
                    BlockPos.STREAM_CODEC.encode(buf, p.pos);
                    buf.writeFloat(p.pitch);
                    buf.writeFloat(p.roll);
                    buf.writeFloat(p.yaw);
                    buf.writeFloat(p.odometer);
                    buf.writeFloat(p.speed);
                    buf.writeFloat(p.battery);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundTelemetryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getBlockEntity(packet.pos) instanceof EspControllerBlockEntity be) {
                be.setTelemetry(packet.pitch, packet.roll, packet.yaw, packet.odometer, packet.speed, packet.battery);
            }
        });
    }
}
