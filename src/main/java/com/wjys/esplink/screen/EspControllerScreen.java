package com.wjys.esplink.screen;

import com.wjys.esplink.block.EspControllerBlockEntity;
import com.wjys.esplink.block.EspControllerMenu;
import com.wjys.esplink.connection.EspConnectionManager;
import com.wjys.esplink.network.ServerboundUpdateConfigPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;

public class EspControllerScreen extends AbstractContainerScreen<EspControllerMenu> {
    private EditBox ipField;
    private EditBox portField;
    private EditBox deviceIdField;
    private final BlockPos blockPos;

    private static final int FIELD_WIDTH = 140;
    private static final int FIELD_HEIGHT = 20;

    public EspControllerScreen(EspControllerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 200;
        this.imageHeight = 180;
        this.blockPos = menu.getBlockPos();
    }

    private EspControllerBlockEntity getBlockEntity() {
        if (minecraft == null || minecraft.level == null) return null;
        BlockEntity be = minecraft.level.getBlockEntity(blockPos);
        if (be instanceof EspControllerBlockEntity controller) {
            return controller;
        }
        return null;
    }

    @Override
    protected void init() {
        super.init();
        EspControllerBlockEntity be = getBlockEntity();
        int x = leftPos + 50;
        int y = topPos + 20;

        ipField = new EditBox(font, x, y, FIELD_WIDTH, FIELD_HEIGHT, Component.literal("IP"));
        ipField.setValue(be != null ? be.getIpAddress() : "192.168.1.100");
        addRenderableWidget(ipField);

        y += 25;
        portField = new EditBox(font, x, y, FIELD_WIDTH, FIELD_HEIGHT, Component.literal("Port"));
        portField.setValue(be != null ? String.valueOf(be.getPort()) : "8888");
        portField.setFilter(s -> s.matches("\\d*"));
        addRenderableWidget(portField);

        y += 25;
        deviceIdField = new EditBox(font, x, y, FIELD_WIDTH, FIELD_HEIGHT, Component.literal("Device ID"));
        deviceIdField.setValue(be != null ? be.getDeviceId() : "esp_car_1");
        addRenderableWidget(deviceIdField);

        y += 30;
        addRenderableWidget(Button.builder(
                Component.translatable("gui.esplink.connect"),
                btn -> applySettings()
        ).pos(x + 30, y).size(80, 20).build());
    }

    private void applySettings() {
        String ip = ipField.getValue();
        String portStr = portField.getValue();
        String deviceId = deviceIdField.getValue();
        int port = portStr.isEmpty() ? 8888 : Integer.parseInt(portStr);

        PacketDistributor.sendToServer(new ServerboundUpdateConfigPacket(blockPos, ip, port, deviceId));
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        EspControllerBlockEntity be = getBlockEntity();

        guiGraphics.drawString(font, Component.literal("IP:"), 10, 24, 0x404040);
        guiGraphics.drawString(font, Component.literal("Port:"), 10, 49, 0x404040);
        guiGraphics.drawString(font, Component.literal("ID:"), 10, 74, 0x404040);

        if (be != null) {
            boolean connected = EspConnectionManager.getInstance().isConnected(be.getDeviceId());
            String status = connected
                    ? Component.translatable("gui.esplink.connected").getString()
                    : Component.translatable("gui.esplink.disconnected").getString();
            int color = connected ? 0x00AA00 : 0xAA0000;
            guiGraphics.drawString(font, "Status: " + status, 10, 100, color);

            if (connected) {
                guiGraphics.drawString(font, String.format("Speed: %.1f", be.getSpeed()), 10, 115, 0x404040);
                guiGraphics.drawString(font, String.format("Battery: %.1fV", be.getBattery()), 10, 128, 0x404040);
                guiGraphics.drawString(font, String.format("Yaw: %.1f", be.getYaw()), 10, 141, 0x404040);
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        guiGraphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        guiGraphics.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFF8B8B8B);
    }
}
