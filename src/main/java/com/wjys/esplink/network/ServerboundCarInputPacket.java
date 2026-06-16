package com.wjys.esplink.network;

import com.wjys.esplink.ESPLink;
import com.wjys.esplink.entity.EspCarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerboundCarInputPacket(
        BlockPos controllerPos,
        boolean forward,
        boolean backward,
        boolean left,
        boolean right,
        boolean horn,
        boolean lights
) implements CustomPacketPayload {

    public static final Type<ServerboundCarInputPacket> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ESPLink.MODID, "car_input"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundCarInputPacket> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ServerboundCarInputPacket decode(RegistryFriendlyByteBuf buf) {
                    BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
                    int flags = buf.readByte();
                    return new ServerboundCarInputPacket(
                            pos,
                            (flags & 1) != 0,
                            (flags & 2) != 0,
                            (flags & 4) != 0,
                            (flags & 8) != 0,
                            (flags & 16) != 0,
                            (flags & 32) != 0
                    );
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ServerboundCarInputPacket p) {
                    BlockPos.STREAM_CODEC.encode(buf, p.controllerPos);
                    int flags = 0;
                    if (p.forward) flags |= 1;
                    if (p.backward) flags |= 2;
                    if (p.left) flags |= 4;
                    if (p.right) flags |= 8;
                    if (p.horn) flags |= 16;
                    if (p.lights) flags |= 32;
                    buf.writeByte(flags);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundCarInputPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().getVehicle() instanceof EspCarEntity car) {
                car.setInputs(packet.forward, packet.backward, packet.left, packet.right);
                if (packet.horn) car.honk();
                if (packet.lights) car.toggleLights();
            }
        });
    }
}
