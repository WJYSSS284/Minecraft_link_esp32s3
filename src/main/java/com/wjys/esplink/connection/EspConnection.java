package com.wjys.esplink.connection;

import com.wjys.esplink.ESPLink;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public class EspConnection {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int RECONNECT_DELAY_MS = 3000;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;
    private static final int READ_BUFFER_SIZE = 4096;

    private final String deviceId;
    private String host;
    private int port;
    private Socket socket;
    private BufferedWriter writer;
    private BufferedReader reader;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final AtomicBoolean autoReconnect = new AtomicBoolean(true);
    private int reconnectAttempts = 0;
    private Thread readThread;
    private ScheduledExecutorService reconnectExecutor;
    private Consumer<EspJsonMessage> messageHandler;
    private Runnable onStatusChange;

    public EspConnection(String deviceId, String host, int port) {
        this.deviceId = deviceId;
        this.host = host;
        this.port = port;
        this.reconnectExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ESP-Reconnect-" + deviceId);
            t.setDaemon(true);
            return t;
        });
    }

    public void setMessageHandler(Consumer<EspJsonMessage> handler) {
        this.messageHandler = handler;
    }

    public void setOnStatusChange(Runnable onStatusChange) {
        this.onStatusChange = onStatusChange;
    }

    public synchronized void connect() {
        if (running.get()) return;
        running.set(true);
        autoReconnect.set(true);
        doConnect();
    }

    private void doConnect() {
        try {
            socket = new Socket();
            socket.setTcpNoDelay(true);
            socket.setKeepAlive(true);
            socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);

            writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

            connected.set(true);
            reconnectAttempts = 0;
            LOGGER.info("[ESP-Link] Connected to {} ({})", deviceId, host + ":" + port);
            notifyStatusChange();

            readThread = new Thread(this::readLoop, "ESP-Read-" + deviceId);
            readThread.setDaemon(true);
            readThread.start();
        } catch (IOException e) {
            LOGGER.warn("[ESP-Link] Failed to connect to {}: {}", deviceId, e.getMessage());
            connected.set(false);
            notifyStatusChange();
            scheduleReconnect();
        }
    }

    private void readLoop() {
        try {
            String line;
            while (connected.get() && (line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                try {
                    EspJsonMessage msg = EspJsonMessage.fromJson(line.trim());
                    if (msg.isTelemetry() && messageHandler != null) {
                        messageHandler.accept(msg);
                    }
                } catch (Exception e) {
                    LOGGER.debug("[ESP-Link] Failed to parse message: {}", line);
                }
            }
        } catch (IOException e) {
            if (connected.get()) {
                LOGGER.warn("[ESP-Link] Read error for {}: {}", deviceId, e.getMessage());
            }
        } finally {
            handleDisconnect();
        }
    }

    public synchronized void sendCommand(EspJsonMessage msg) {
        if (!connected.get() || writer == null) return;
        try {
            writer.write(msg.toJson());
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            LOGGER.warn("[ESP-Link] Send error for {}: {}", deviceId, e.getMessage());
            handleDisconnect();
        }
    }

    public synchronized void disconnect() {
        autoReconnect.set(false);
        running.set(false);
        closeResources();
    }

    private void handleDisconnect() {
        closeResources();
        connected.set(false);
        notifyStatusChange();
        if (running.get()) {
            scheduleReconnect();
        }
    }

    private void closeResources() {
        try { if (reader != null) reader.close(); } catch (IOException ignored) {}
        try { if (writer != null) writer.close(); } catch (IOException ignored) {}
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
        reader = null;
        writer = null;
        socket = null;
    }

    private void scheduleReconnect() {
        if (!autoReconnect.get() || !running.get()) return;
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            LOGGER.warn("[ESP-Link] Max reconnect attempts reached for {}", deviceId);
            running.set(false);
            return;
        }
        reconnectAttempts++;
        LOGGER.info("[ESP-Link] Reconnecting {} in {}ms (attempt {}/{})",
                deviceId, RECONNECT_DELAY_MS, reconnectAttempts, MAX_RECONNECT_ATTEMPTS);
        reconnectExecutor.schedule(() -> {
            if (running.get() && autoReconnect.get()) {
                doConnect();
            }
        }, RECONNECT_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    public void manualReconnect() {
        closeResources();
        connected.set(false);
        reconnectAttempts = 0;
        running.set(true);
        autoReconnect.set(true);
        doConnect();
    }

    public void updateAddress(String host, int port) {
        boolean wasConnected = connected.get();
        if (wasConnected) disconnect();
        this.host = host;
        this.port = port;
        reconnectAttempts = 0;
        running.set(true);
        autoReconnect.set(true);
        doConnect();
    }

    private void notifyStatusChange() {
        if (onStatusChange != null) {
            onStatusChange.run();
        }
    }

    public boolean isConnected() { return connected.get(); }
    public int getReconnectAttempts() { return reconnectAttempts; }
    public String getDeviceId() { return deviceId; }
    public String getHost() { return host; }
    public int getPort() { return port; }
}
