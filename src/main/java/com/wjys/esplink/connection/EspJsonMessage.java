package com.wjys.esplink.connection;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;

public class EspJsonMessage {
    private static final Gson GSON = new GsonBuilder().create();

    @SerializedName("cmd")
    private String cmd;

    @SerializedName("speed")
    private int speed;

    @SerializedName("steering")
    private int steering;

    @SerializedName("lights")
    private Boolean lights;

    @SerializedName("horn")
    private Boolean horn;

    // --- Telemetry fields (ESP32 -> Game) ---
    @SerializedName("type")
    private String type;

    @SerializedName("pitch")
    private float pitch;

    @SerializedName("roll")
    private float roll;

    @SerializedName("yaw")
    private float yaw;

    @SerializedName("odometer")
    private float odometer;

    @SerializedName("battery")
    private float battery;

    public static EspJsonMessage createCommand(String cmd, int speed, int steering,
                                                Boolean lights, Boolean horn) {
        EspJsonMessage msg = new EspJsonMessage();
        msg.cmd = cmd;
        msg.speed = speed;
        msg.steering = steering;
        msg.lights = lights;
        msg.horn = horn;
        return msg;
    }

    public static EspJsonMessage createDriveCommand(int speed, int steering) {
        return createCommand("drive", speed, steering, null, null);
    }

    public static EspJsonMessage createStopCommand() {
        return createCommand("stop", 0, 0, null, null);
    }

    public static EspJsonMessage createLightsCommand(boolean on) {
        return createCommand("lights", 0, 0, on, null);
    }

    public static EspJsonMessage createHornCommand() {
        return createCommand("horn", 0, 0, null, true);
    }

    public boolean isTelemetry() {
        return "telemetry".equals(type);
    }

    public String getCmd() { return cmd; }
    public int getSpeed() { return speed; }
    public int getSteering() { return steering; }
    public Boolean getLights() { return lights; }
    public Boolean getHorn() { return horn; }
    public float getPitch() { return pitch; }
    public float getRoll() { return roll; }
    public float getYaw() { return yaw; }
    public float getOdometer() { return odometer; }
    public float getBattery() { return battery; }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static EspJsonMessage fromJson(String json) {
        return GSON.fromJson(json, EspJsonMessage.class);
    }
}
