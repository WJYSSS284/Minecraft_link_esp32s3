package com.wjys.esplink.screen;

import com.wjys.esplink.ESPLink;
import com.wjys.esplink.block.EspControllerBlockEntity;
import com.wjys.esplink.connection.EspConnectionManager;
import com.wjys.esplink.connection.EspJsonMessage;
import com.wjys.esplink.item.RemoteControllerItem;
import com.wjys.esplink.network.ServerboundCarInputPacket;
import com.wjys.esplink.network.ServerboundTelemetryPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

@EventBusSubscriber(modid = ESPLink.MODID, value = Dist.CLIENT)
public class EspClientHandler {
    private static final Map<BlockPos, String> blockDeviceMap = new HashMap<>();
    private static final Map<BlockPos, Integer> lastRedstonePower = new HashMap<>();
    private static boolean lastForward, lastBackward, lastLeft, lastRight;
    private static boolean lastHorn, lastLights;
    private static int tickCounter;

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        tickCounter++;
        if (tickCounter % 10 != 0) return; // Run every 10 ticks (0.5s)

        LocalPlayer player = mc.player;

        // 1. Scan for nearby ESP Controller blocks
        BlockPos playerPos = player.blockPosition();
        int range = 32;
        for (BlockPos pos : BlockPos.betweenClosed(
                playerPos.offset(-range, -range, -range),
                playerPos.offset(range, range, range))) {
            if (mc.level.getBlockEntity(pos) instanceof EspControllerBlockEntity be) {
                String deviceId = be.getDeviceId();
                blockDeviceMap.put(pos.immutable(), deviceId);

                // Set message handler BEFORE creating connection so telemetry is not dropped
                Consumer<EspJsonMessage> telemetryHandler = msg -> {
                    if (msg.isTelemetry()) {
                        PacketDistributor.sendToServer(new ServerboundTelemetryPacket(
                                pos.immutable(),
                                msg.getPitch(), msg.getRoll(), msg.getYaw(),
                                msg.getOdometer(), msg.getSpeed(), msg.getBattery()
                        ));
                    }
                };

                // Manage TCP connection (handler set before connect)
                EspConnectionManager.getInstance().getOrCreateConnection(
                        deviceId, be.getIpAddress(), be.getPort(), telemetryHandler);

                // Check redstone input changes
                int currentPower = mc.level.getBestNeighborSignal(pos);
                Integer lastPower = lastRedstonePower.get(pos);
                if (lastPower == null || lastPower != currentPower) {
                    lastRedstonePower.put(pos.immutable(), currentPower);
                    if (currentPower > 0) {
                        int speed = Math.round(currentPower / 15f * 100);
                        EspConnectionManager.getInstance().sendCommand(deviceId,
                                EspJsonMessage.createDriveCommand(speed, 0));
                    } else {
                        EspConnectionManager.getInstance().sendCommand(deviceId,
                                EspJsonMessage.createStopCommand());
                    }
                }
            }
        }

        // 2. Handle remote controller input
        boolean holdingRemote = player.getMainHandItem().getItem() instanceof RemoteControllerItem
                || player.getOffhandItem().getItem() instanceof RemoteControllerItem;

        if (holdingRemote && mc.screen == null) {
            boolean forward = mc.options.keyUp.isDown();
            boolean backward = mc.options.keyDown.isDown();
            boolean left = mc.options.keyLeft.isDown();
            boolean right = mc.options.keyRight.isDown();
            boolean horn = mc.options.keyJump.isDown();
            boolean lights = mc.options.keySprint.isDown();

            boolean inputChanged = forward != lastForward || backward != lastBackward
                    || left != lastLeft || right != lastRight;

            if (inputChanged) {
                lastForward = forward;
                lastBackward = backward;
                lastLeft = left;
                lastRight = right;

                int speed = 0;
                if (forward) speed = 70;
                else if (backward) speed = -40;

                int steer = 0;
                if (left) steer = -30;
                if (right) steer = 30;

                // Send to all connected ESP32 devices
                for (String deviceId : new HashSet<>(blockDeviceMap.values())) {
                    EspConnectionManager.getInstance().sendCommand(deviceId,
                            EspJsonMessage.createDriveCommand(speed, steer));
                }

                // Send car input to server for entity control
                BlockPos targetPos = getLookedAtController(player);
                if (targetPos != null) {
                    PacketDistributor.sendToServer(new ServerboundCarInputPacket(
                            targetPos, forward, backward, left, right, false, false));
                }
            }

            if (horn && !lastHorn) {
                for (String deviceId : new HashSet<>(blockDeviceMap.values())) {
                    EspConnectionManager.getInstance().sendCommand(deviceId,
                            EspJsonMessage.createHornCommand());
                }
            }
            lastHorn = horn;

            if (lights && !lastLights) {
                for (String deviceId : new HashSet<>(blockDeviceMap.values())) {
                    EspConnectionManager.getInstance().sendCommand(deviceId,
                            EspJsonMessage.createLightsCommand(true));
                }
            }
            if (!lights && lastLights) {
                for (String deviceId : new HashSet<>(blockDeviceMap.values())) {
                    EspConnectionManager.getInstance().sendCommand(deviceId,
                            EspJsonMessage.createLightsCommand(false));
                }
            }
            lastLights = lights;
        } else {
            lastForward = lastBackward = lastLeft = lastRight = false;
            lastHorn = lastLights = false;
        }
    }

    @SubscribeEvent
    static void onRenderOverlay(RenderGuiLayerEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        boolean holdingRemote = mc.player.getMainHandItem().getItem() instanceof RemoteControllerItem
                || mc.player.getOffhandItem().getItem() instanceof RemoteControllerItem;

        if (holdingRemote && event.getName() == VanillaGuiLayers.CROSSHAIR) {
            renderRemoteHud(event.getGuiGraphics(), mc);
        }
    }

    private static void renderRemoteHud(GuiGraphics guiGraphics, Minecraft mc) {
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        RenderSystem.enableBlend();
        // Semi-transparent background panel
        guiGraphics.fill(width / 2 - 80, height - 75, width / 2 + 80, height - 5, 0x66000000);

        String statusLine = "ESP Remote Controller";
        guiGraphics.drawString(mc.font, statusLine, width / 2 - mc.font.width(statusLine) / 2,
                height - 70, 0xFFFFFF);

        // Draw controls indicator
        String controls = "W/S: Fwd/Back  A/D: Steer  SPACE: Horn  CTRL: Lights";
        guiGraphics.drawString(mc.font, controls, width / 2 - mc.font.width(controls) / 2,
                height - 55, 0xAAAAAA);

        // Speed and steering indicators
        int speedPct = lastForward ? 70 : (lastBackward ? -40 : 0);
        String speedStr = "Speed: " + speedPct + "%";
        int speedColor = speedPct > 0 ? 0x00FF00 : (speedPct < 0 ? 0xFF4444 : 0xFFFFFF);
        guiGraphics.drawString(mc.font, speedStr, width / 2 - 80, height - 40, speedColor);

        String connCount = "Devices: " + EspConnectionManager.getInstance().getConnectionCount();
        guiGraphics.drawString(mc.font, connCount, width / 2 + 20, height - 40, 0xAAAAAA);

        RenderSystem.disableBlend();
    }

    @Nullable
    private static BlockPos getLookedAtController(LocalPlayer player) {
        HitResult hit = player.pick(5, 0, false);
        if (hit instanceof BlockHitResult blockHit) {
            BlockPos pos = blockHit.getBlockPos();
            if (player.level().getBlockEntity(pos) instanceof EspControllerBlockEntity) {
                return pos;
            }
        }
        return null;
    }

    public static void cleanup() {
        EspConnectionManager.getInstance().disconnectAll();
        blockDeviceMap.clear();
        lastRedstonePower.clear();
    }
}
