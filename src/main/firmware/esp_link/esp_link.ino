/*
 * ESP_Link - ESP32 Firmware for Minecraft RC Car Bridge
 * 
 * Hardware Connections:
 *   Motor Driver (L298N):
 *     - ENA (PWM)  -> GPIO 25
 *     - IN1        -> GPIO 26
 *     - IN2        -> GPIO 27
 *     - ENB (PWM)  -> GPIO 14 (optional, for 4WD)
 *     - IN3        -> GPIO 12
 *     - IN4        -> GPIO 13
 *   Steering Servo:
 *     - Signal     -> GPIO 32
 *   Lights:
 *     - LED        -> GPIO 33
 *   Horn (Buzzer):
 *     - Signal     -> GPIO 15
 *   MPU6050 Gyro (I2C):
 *     - SDA        -> GPIO 21
 *     - SCL        -> GPIO 22
 *   Odometer (Encoder):
 *     - Signal A   -> GPIO 34 (interrupt)
 *   Battery Voltage:
 *     - ADC        -> GPIO 35 (via voltage divider)
 * 
 * Configure WiFi credentials below before uploading.
 */

#include <WiFi.h>
#include <Wire.h>
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>
#include <ESP32Servo.h>
#include <ArduinoJson.h>

// ========== WiFi Configuration ==========
const char* WIFI_SSID = "YOUR_WIFI_SSID";
const char* WIFI_PASSWORD = "YOUR_WIFI_PASSWORD";
const int TCP_PORT = 8888;

// ========== Pin Definitions ==========
// Motor A (rear drive)
const int MOTOR_ENA = 25;   // PWM speed
const int MOTOR_IN1 = 26;   // Direction
const int MOTOR_IN2 = 27;   // Direction

// Motor B (front drive, optional for 4WD)
const int MOTOR_ENB = 14;
const int MOTOR_IN3 = 12;
const int MOTOR_IN4 = 13;

// Steering Servo
const int SERVO_PIN = 32;

// Lights
const int LIGHTS_PIN = 33;

// Horn (Buzzer)
const int HORN_PIN = 15;

// Odometer (Encoder)
const int ENCODER_PIN = 34;

// Battery voltage divider (ADC)
const int BATTERY_PIN = 35;
const float VOLTAGE_DIVIDER_RATIO = 2.0f;  // R1=10k, R2=10k -> ratio = 2
const float ADC_REF_VOLTAGE = 3.3f;
const int ADC_RESOLUTION = 4095;

// ========== Constants ==========
const int SERVO_CENTER = 90;
const int SERVO_MIN = 45;
const int SERVO_MAX = 135;
const int PWM_FREQ = 5000;
const int PWM_RESOLUTION = 8;  // 0-255
const int TELEMETRY_INTERVAL_MS = 200;

// ========== Objects ==========
Adafruit_MPU6050 mpu;
Servo steeringServo;
WiFiServer tcpServer(TCP_PORT);
WiFiClient client;

// ========== State Variables ==========
int currentSpeed = 0;       // -100 to 100
int currentSteering = 0;    // -100 to 100
bool lightsOn = false;
bool hornActive = false;
unsigned long lastTelemetryTime = 0;
unsigned long hornEndTime = 0;

// Odometer
volatile long encoderPulses = 0;
float totalDistance = 0;
const float WHEEL_CIRCUMFERENCE = 0.215f;  // meters (approx 6.8cm radius * 2 * PI)
const int PULSES_PER_REVOLUTION = 20;

// ========== JSON Buffer ==========
StaticJsonDocument<256> jsonDoc;
char jsonBuffer[256];

void IRAM_ATTR encoderISR() {
    encoderPulses++;
}

void setup() {
    Serial.begin(115200);
    Serial.println("\n[ESP_Link] Starting...");

    // Initialize pins
    ledcAttach(MOTOR_ENA, PWM_FREQ, PWM_RESOLUTION);
    ledcAttach(MOTOR_ENB, PWM_FREQ, PWM_RESOLUTION);
    pinMode(MOTOR_IN1, OUTPUT);
    pinMode(MOTOR_IN2, OUTPUT);
    pinMode(MOTOR_IN3, OUTPUT);
    pinMode(MOTOR_IN4, OUTPUT);
    pinMode(LIGHTS_PIN, OUTPUT);
    pinMode(HORN_PIN, OUTPUT);
    pinMode(ENCODER_PIN, INPUT_PULLUP);
    
    // Initialize PWM channels
    ledcWrite(MOTOR_ENA, 0);
    ledcWrite(MOTOR_ENB, 0);

    // Stop motors
    stopMotors();

    // Initialize servo
    steeringServo.attach(SERVO_PIN);
    steeringServo.write(SERVO_CENTER);

    // Initialize lights off
    digitalWrite(LIGHTS_PIN, LOW);
    digitalWrite(HORN_PIN, LOW);

    // Initialize encoder interrupt
    attachInterrupt(digitalPinToInterrupt(ENCODER_PIN), encoderISR, RISING);

    // Initialize MPU6050
    Wire.begin(21, 22);
    if (mpu.begin()) {
        mpu.setAccelerometerRange(MPU6050_RANGE_8_G);
        mpu.setGyroRange(MPU6050_RANGE_500_DEG);
        mpu.setFilterBandwidth(MPU6050_BAND_21_HZ);
        Serial.println("[ESP_Link] MPU6050 initialized");
    } else {
        Serial.println("[ESP_Link] MPU6050 not found - continuing without gyro");
    }

    // Connect to WiFi
    Serial.print("[ESP_Link] Connecting to WiFi");
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
    int wifiAttempts = 0;
    while (WiFi.status() != WL_CONNECTED && wifiAttempts < 30) {
        delay(500);
        Serial.print(".");
        wifiAttempts++;
    }
    
    if (WiFi.status() == WL_CONNECTED) {
        Serial.println("\n[ESP_Link] WiFi connected!");
        Serial.print("[ESP_Link] IP: ");
        Serial.println(WiFi.localIP());
    } else {
        Serial.println("\n[ESP_Link] WiFi failed! Continuing...");
    }

    // Start TCP server
    tcpServer.begin();
    Serial.printf("[ESP_Link] TCP Server on port %d\n", TCP_PORT);
}

void loop() {
    // Handle TCP clients
    handleClient();

    // Handle horn timeout
    if (hornActive && millis() > hornEndTime) {
        hornActive = false;
        digitalWrite(HORN_PIN, LOW);
    }

    // Send telemetry
    if (millis() - lastTelemetryTime > TELEMETRY_INTERVAL_MS) {
        sendTelemetry();
        lastTelemetryTime = millis();
    }

    // Update odometer
    updateOdometer();

    delay(5);
}

void handleClient() {
    if (!client || !client.connected()) {
        client = tcpServer.accept();
        if (client) {
            Serial.println("[ESP_Link] Client connected");
        }
        return;
    }

    while (client.available()) {
        String line = client.readStringUntil('\n');
        line.trim();
        if (line.length() == 0) continue;

        Serial.print("[ESP_Link] Received: ");
        Serial.println(line);

        DeserializationError error = deserializeJson(jsonDoc, line);
        if (error) {
            Serial.print("[ESP_Link] JSON parse error: ");
            Serial.println(error.c_str());
            continue;
        }

        processCommand(jsonDoc);
    }
}

void processCommand(JsonDocument& doc) {
    const char* cmd = doc["cmd"] | "";

    if (strcmp(cmd, "drive") == 0) {
        int speed = doc["speed"] | 0;
        int steering = doc["steering"] | 0;
        setSpeed(speed);
        setSteering(steering);
        Serial.printf("[ESP_Link] Drive: speed=%d, steering=%d\n", speed, steering);
    }
    else if (strcmp(cmd, "stop") == 0) {
        setSpeed(0);
        setSteering(0);
        Serial.println("[ESP_Link] Stop");
    }
    else if (strcmp(cmd, "lights") == 0) {
        bool on = doc["lights"] | false;
        setLights(on);
        Serial.printf("[ESP_Link] Lights: %s\n", on ? "ON" : "OFF");
    }
    else if (strcmp(cmd, "horn") == 0) {
        activateHorn();
        Serial.println("[ESP_Link] Horn");
    }
    else {
        // Check individual fields for backward compatibility
        if (doc.containsKey("speed")) {
            setSpeed(doc["speed"]);
        }
        if (doc.containsKey("steering")) {
            setSteering(doc["steering"]);
        }
        if (doc.containsKey("lights")) {
            setLights(doc["lights"]);
        }
        if (doc.containsKey("horn") && doc["horn"].as<bool>()) {
            activateHorn();
        }
    }
}

void setSpeed(int speed) {
    currentSpeed = constrain(speed, -100, 100);
    int pwm = abs(currentSpeed) * 255 / 100;

    if (currentSpeed > 0) {
        // Forward
        digitalWrite(MOTOR_IN1, HIGH);
        digitalWrite(MOTOR_IN2, LOW);
        digitalWrite(MOTOR_IN3, HIGH);
        digitalWrite(MOTOR_IN4, LOW);
    } else if (currentSpeed < 0) {
        // Backward
        digitalWrite(MOTOR_IN1, LOW);
        digitalWrite(MOTOR_IN2, HIGH);
        digitalWrite(MOTOR_IN3, LOW);
        digitalWrite(MOTOR_IN4, HIGH);
    } else {
        // Stop
        stopMotors();
    }

    ledcWrite(MOTOR_ENA, pwm);
    ledcWrite(MOTOR_ENB, pwm);
}

void stopMotors() {
    digitalWrite(MOTOR_IN1, LOW);
    digitalWrite(MOTOR_IN2, LOW);
    digitalWrite(MOTOR_IN3, LOW);
    digitalWrite(MOTOR_IN4, LOW);
    ledcWrite(MOTOR_ENA, 0);
    ledcWrite(MOTOR_ENB, 0);
}

void setSteering(int steering) {
    currentSteering = constrain(steering, -100, 100);
    int angle = SERVO_CENTER + (currentSteering * (SERVO_MAX - SERVO_CENTER) / 100);
    angle = constrain(angle, SERVO_MIN, SERVO_MAX);
    steeringServo.write(angle);
}

void setLights(bool on) {
    lightsOn = on;
    digitalWrite(LIGHTS_PIN, on ? HIGH : LOW);
}

void activateHorn() {
    hornActive = true;
    hornEndTime = millis() + 300;
    digitalWrite(HORN_PIN, HIGH);
}

void updateOdometer() {
    noInterrupts();
    long pulses = encoderPulses;
    encoderPulses = 0;
    interrupts();
    
    if (pulses > 0) {
        float distance = (float)pulses / PULSES_PER_REVOLUTION * WHEEL_CIRCUMFERENCE;
        totalDistance += distance;
    }
}

void sendTelemetry() {
    if (!client || !client.connected()) return;

    jsonDoc.clear();
    jsonDoc["type"] = "telemetry";

    // Read MPU6050
    sensors_event_t a, g, temp;
    if (mpu.getEvent(&a, &g, &temp)) {
        // Calculate orientation from accelerometer (simplified)
        float pitch = atan2(-a.acceleration.x, 
            sqrt(a.acceleration.y * a.acceleration.y + a.acceleration.z * a.acceleration.z)) * 180.0 / PI;
        float roll = atan2(a.acceleration.y, a.acceleration.z) * 180.0 / PI;
        
        jsonDoc["pitch"] = roundf(pitch * 10) / 10.0f;
        jsonDoc["roll"] = roundf(roll * 10) / 10.0f;
        jsonDoc["yaw"] = 0;  // Requires sensor fusion for accurate yaw
    } else {
        jsonDoc["pitch"] = 0;
        jsonDoc["roll"] = 0;
        jsonDoc["yaw"] = 0;
    }

    // Odometer
    jsonDoc["odometer"] = roundf(totalDistance * 100) / 100.0f;

    // Current speed (estimated from motor PWM)
    jsonDoc["speed"] = currentSpeed;

    // Battery voltage
    int adcValue = analogRead(BATTERY_PIN);
    float voltage = (float)adcValue / ADC_RESOLUTION * ADC_REF_VOLTAGE * VOLTAGE_DIVIDER_RATIO;
    jsonDoc["battery"] = roundf(voltage * 10) / 10.0f;

    // Serialize and send
    serializeJson(jsonDoc, jsonBuffer, sizeof(jsonBuffer));
    client.println(jsonBuffer);
}
