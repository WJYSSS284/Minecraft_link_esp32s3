package com.wjys.esplink.block;

import com.wjys.esplink.ESPLink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class EspControllerBlockEntity extends BlockEntity {
    private String ipAddress = "192.168.1.100";
    private int port = 8888;
    private String deviceId = "esp_car_1";

    private float pitch;
    private float roll;
    private float yaw;
    private float odometer;
    private float speed;
    private float battery;
    private boolean connected;

    @Nullable
    private UUID boundCarUuid;

    public EspControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ESPLink.ESP_CONTROLLER_BE.get(), pos, state);
    }

    public void setConnectionConfig(String ip, int port, String deviceId) {
        this.ipAddress = ip;
        this.port = port;
        this.deviceId = deviceId;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setTelemetry(float pitch, float roll, float yaw, float odometer, float speed, float battery) {
        this.pitch = pitch;
        this.roll = roll;
        this.yaw = yaw;
        this.odometer = odometer;
        this.speed = speed;
        this.battery = battery;
        this.connected = true;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
        if (!connected) {
            this.speed = 0;
        }
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setBoundCar(@Nullable UUID uuid) {
        this.boundCarUuid = uuid;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("IpAddress", ipAddress);
        tag.putInt("Port", port);
        tag.putString("DeviceId", deviceId);
        tag.putFloat("Pitch", pitch);
        tag.putFloat("Roll", roll);
        tag.putFloat("Yaw", yaw);
        tag.putFloat("Odometer", odometer);
        tag.putFloat("Speed", speed);
        tag.putFloat("Battery", battery);
        tag.putBoolean("Connected", connected);
        if (boundCarUuid != null) {
            tag.putUUID("BoundCar", boundCarUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ipAddress = tag.getString("IpAddress");
        port = tag.getInt("Port");
        deviceId = tag.getString("DeviceId");
        pitch = tag.getFloat("Pitch");
        roll = tag.getFloat("Roll");
        yaw = tag.getFloat("Yaw");
        odometer = tag.getFloat("Odometer");
        speed = tag.getFloat("Speed");
        battery = tag.getFloat("Battery");
        connected = tag.getBoolean("Connected");
        if (tag.hasUUID("BoundCar")) {
            boundCarUuid = tag.getUUID("BoundCar");
        } else {
            boundCarUuid = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            loadAdditional(tag, registries);
        }
    }

    public String getIpAddress() { return ipAddress; }
    public int getPort() { return port; }
    public String getDeviceId() { return deviceId; }
    public float getPitch() { return pitch; }
    public float getRoll() { return roll; }
    public float getYaw() { return yaw; }
    public float getOdometer() { return odometer; }
    public float getSpeed() { return speed; }
    public float getBattery() { return battery; }
    public boolean isConnected() { return connected; }
    @Nullable public UUID getBoundCarUuid() { return boundCarUuid; }

    // Redstone input power (written by server tick, read by client)
    private int lastRedstoneInput;

    public int getLastRedstoneInput() { return lastRedstoneInput; }

    public static void tick(Level level, BlockPos pos, BlockState state, EspControllerBlockEntity be) {
        if (!level.isClientSide) {
            be.lastRedstoneInput = level.getBestNeighborSignal(pos);
        }
    }
}
