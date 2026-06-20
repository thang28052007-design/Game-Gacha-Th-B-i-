package com.gacha.server.entity;

import java.io.Serializable;
import java.util.Objects;

/**
 * Composite ID class for InventoryEntity mapping.
 */
public class InventoryId implements Serializable {
    private String username;
    private String cardId;

    public InventoryId() {}

    public InventoryId(String username, String cardId) {
        this.username = username;
        this.cardId = cardId;
    }

    // Getters, setters, equals, and hashCode
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getCardId() { return cardId; }
    public void setCardId(String cardId) { this.cardId = cardId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InventoryId that = (InventoryId) o;
        return Objects.equals(username, that.username) &&
               Objects.equals(cardId, that.cardId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username, cardId);
    }
}
