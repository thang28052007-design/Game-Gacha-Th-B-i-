package com.gacha.client.network;

import com.gacha.common.protocol.Message;

/**
 * Interface to receive network callbacks. Callbacks are automatically
 * routed to the JavaFX Application thread if updating the UI.
 */
public interface NetworkListener {
    void onMessageReceived(Message message);
    void onConnected();
    void onDisconnected(String reason);
}
