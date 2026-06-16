package com.wjys.esplink.network;

import com.wjys.esplink.ESPLink;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = ESPLink.MODID)
public class EspNetwork {

    @SubscribeEvent
    static void register(final RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(
                ServerboundTelemetryPacket.TYPE,
                ServerboundTelemetryPacket.STREAM_CODEC,
                ServerboundTelemetryPacket::handle
        );

        registrar.playToServer(
                ServerboundCarInputPacket.TYPE,
                ServerboundCarInputPacket.STREAM_CODEC,
                ServerboundCarInputPacket::handle
        );

        registrar.playToServer(
                ServerboundUpdateConfigPacket.TYPE,
                ServerboundUpdateConfigPacket.STREAM_CODEC,
                ServerboundUpdateConfigPacket::handle
        );
    }
}
