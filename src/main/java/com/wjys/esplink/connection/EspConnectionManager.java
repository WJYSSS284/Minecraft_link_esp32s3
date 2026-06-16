package com.wjys.esplink.connection;

import com.wjys.esplink.ESPLink;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class EspConnectionManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EspConnectionManager INSTANCE = new EspConnectionManager();

    private final Map<String, EspConnection> connections = new ConcurrentHashMap<>();
    private Consumer<String> globalStatusChangeHandler;

    public static EspConnectionManager getInstance() {
        return INSTANCE;
    }

    public void setGlobalStatusChangeHandler(Consumer<String> handler) {
        this.globalStatusChangeHandler = handler;
    }

    public EspConnection getOrCreateConnection(String deviceId, String host, int port) {
        return getOrCreateConnection(deviceId, host, port, null);
    }

    public EspConnection getOrCreateConnection(String deviceId, String host, int port,
                                                Consumer<EspJsonMessage> handler) {
        EspConnection conn = connections.get(deviceId);
        if (conn == null) {
            conn = new EspConnection(deviceId, host, port);
            conn.setMessageHandler(handler);
            conn.setOnStatusChange(() -> {
                if (globalStatusChangeHandler != null) {
                    globalStatusChangeHandler.accept(deviceId);
                }
            });
            connections.put(deviceId, conn);
            conn.connect();
        } else {
            if (handler != null) {
                conn.setMessageHandler(handler);
            }
            String currentHost = conn.getHost();
            int currentPort = conn.getPort();
            if (!currentHost.equals(host) || currentPort != port) {
                conn.updateAddress(host, port);
            } else if (!conn.isConnected()) {
                conn.manualReconnect();
            }
        }
        return conn;
    }

    public void setMessageHandler(String deviceId, Consumer<EspJsonMessage> handler) {
        EspConnection conn = connections.get(deviceId);
        if (conn != null) {
            conn.setMessageHandler(handler);
        }
    }

    public void sendCommand(String deviceId, EspJsonMessage msg) {
        EspConnection conn = connections.get(deviceId);
        if (conn != null) {
            conn.sendCommand(msg);
        }
    }

    public void disconnect(String deviceId) {
        EspConnection conn = connections.remove(deviceId);
        if (conn != null) {
            conn.disconnect();
        }
    }

    public void disconnectAll() {
        connections.values().forEach(EspConnection::disconnect);
        connections.clear();
    }

    public boolean isConnected(String deviceId) {
        EspConnection conn = connections.get(deviceId);
        return conn != null && conn.isConnected();
    }

    public EspConnection getConnection(String deviceId) {
        return connections.get(deviceId);
    }

    public int getConnectionCount() {
        return (int) connections.values().stream().filter(EspConnection::isConnected).count();
    }
}
