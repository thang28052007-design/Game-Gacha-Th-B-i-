package com.gacha.common.protocol;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * Standard TCP message container serialized to and from JSON.
 */
public class Message {
    private String action;
    private String sender;
    private String receiver;
    private String status;
    private String message;
    private Object data;

    private static final Gson gson = new GsonBuilder().disableHtmlEscaping().create();

    public Message() {}

    public Message(String action) {
        this.action = action;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getSender() {
        return sender;
    }

    public Message setSender(String sender) {
        this.sender = sender;
        return this;
    }

    public String getReceiver() {
        return receiver;
    }

    public Message setReceiver(String receiver) {
        this.receiver = receiver;
        return this;
    }

    public String getStatus() {
        return status;
    }

    public Message setStatus(String status) {
        this.status = status;
        return this;
    }

    public String getMessage() {
        return message;
    }

    public Message setMessage(String message) {
        this.message = message;
        return this;
    }

    public Object getData() {
        return data;
    }

    public Message setData(Object data) {
        this.data = data;
        return this;
    }

    @SuppressWarnings("unchecked")
    public Message addDataField(String key, Object value) {
        if (this.data == null || !(this.data instanceof Map)) {
            this.data = new HashMap<String, Object>();
        }
        ((Map<String, Object>) this.data).put(key, value);
        return this;
    }

    @SuppressWarnings("unchecked")
    public Object getDataField(String key) {
        if (this.data instanceof Map) {
            return ((Map<String, Object>) this.data).get(key);
        }
        return null;
    }

    public String toJson() {
        return gson.toJson(this);
    }

    public static Message fromJson(String json) {
        return gson.fromJson(json, Message.class);
    }

    @Override
    public String toString() {
        return "Message{" +
                "action='" + action + '\'' +
                ", sender='" + sender + '\'' +
                ", receiver='" + receiver + '\'' +
                ", status='" + status + '\'' +
                ", message='" + message + '\'' +
                ", data=" + data +
                '}';
    }
}
