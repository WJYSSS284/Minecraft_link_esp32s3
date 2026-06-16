/*
 * ESP_Link - 极简测试固件 (ESP32-S3 点灯验证通讯)
 * 
 * 引脚: 内置LED = GPIO 48 (ESP32-S3-DevKitC)
 *       如果是普通ESP32，改为 GPIO 2
 * 
 * 用法:
 *   1. 修改下方 WIFI_SSID / WIFI_PASSWORD
 *   2. 烧录到 ESP32-S3
 *   3. 打开串口监视器(115200)，等连接WiFi后看到IP
 *   4. 在MC中放置ESP控制器方块，右键输入该IP，点Connect
 *   5. 手持遥控器按 Ctrl 键 → LED 亮/灭
 *   6. 串口监视器会打印收到的JSON
 */

#include <WiFi.h>
#include <ArduinoJson.h>

// ===== 配置 =====
const char* WIFI_SSID     = "WIFI_SSID"; //wifi名字 只支持2.4g哦
const char* WIFI_PASSWORD = "WIFI_PASSWORD"; //WiFi 密码
const int   TCP_PORT      = 8888;
const int   LED_PIN       = 3;   // ESP32-S3 内置LED; 普通ESP32改GPIO 2

// ===== 全局对象 =====
WiFiServer  server(TCP_PORT);
WiFiClient  client;
StaticJsonDocument<256> doc;
char jsonBuf[256];

bool  ledState = false;
unsigned long lastTelemetry = 0;

// ============================================================
void setup() {
  Serial.begin(115200);
  delay(500);
  Serial.println("\n===== ESP_Link Test Firmware =====");
  
  pinMode(LED_PIN, OUTPUT);
  digitalWrite(LED_PIN, LOW);

  // 连接 WiFi
  Serial.print("Connecting WiFi");
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  int retry = 0;
  while (WiFi.status() != WL_CONNECTED && retry < 60) {
    delay(500); Serial.print("."); retry++;
  }

  if (WiFi.status() == WL_CONNECTED) {
    Serial.println("\nWiFi OK!");
    Serial.print("IP Address: ");
    Serial.println(WiFi.localIP());          // <-- 把这个IP填到MC里
  } else {
    Serial.println("\nWiFi FAILED!");
  }

  server.begin();
  Serial.printf("TCP Server listening on port %d\n", TCP_PORT);
}

// ============================================================
void loop() {
  handleClient();

  // 每500ms发一次遥测（心跳）
  if (millis() - lastTelemetry > 500) {
    sendTelemetry();
    lastTelemetry = millis();
  }
  delay(5);
}

// ============================================================
void handleClient() {
  if (!client || !client.connected()) {
    client = server.accept();
    if (client) {
      Serial.println("[TCP] Client connected!");
    }
    return;
  }

  while (client.available()) {
    String line = client.readStringUntil('\n');
    line.trim();
    if (line.length() == 0) continue;

    Serial.print("[TCP] Recv: ");
    Serial.println(line);

    DeserializationError err = deserializeJson(doc, line);
    if (err) {
      Serial.printf("[TCP] JSON error: %s\n", err.c_str());
      continue;
    }

    const char* cmd = doc["cmd"] | "";

    if (strcmp(cmd, "lights") == 0) {
      bool on = doc["lights"] | false;
      ledState = on;
      digitalWrite(LED_PIN, on ? HIGH : LOW);
      Serial.printf("[CMD] Lights -> %s\n", on ? "ON" : "OFF");
    }
    else if (strcmp(cmd, "drive") == 0) {
      int speed = doc["speed"] | 0;
      int steer = doc["steering"] | 0;
      Serial.printf("[CMD] Drive speed=%d steering=%d (ignored in test)\n", speed, steer);
    }
    else if (strcmp(cmd, "stop") == 0) {
      Serial.println("[CMD] Stop (ignored in test)");
    }
    else if (strcmp(cmd, "horn") == 0) {
      Serial.println("[CMD] Horn (ignored in test)");
    }
    else {
      Serial.printf("[CMD] Unknown command: %s\n", cmd);
    }
  }
}

// ============================================================
void sendTelemetry() {
  if (!client || !client.connected()) return;

  doc.clear();
  doc["type"]     = "telemetry";
  doc["speed"]    = 0;
  doc["pitch"]    = 0;
  doc["roll"]     = 0;
  doc["yaw"]      = 0;
  doc["odometer"] = 0;
  doc["battery"]  = 3.3;

  serializeJson(doc, jsonBuf, sizeof(jsonBuf));
  client.println(jsonBuf);
}
