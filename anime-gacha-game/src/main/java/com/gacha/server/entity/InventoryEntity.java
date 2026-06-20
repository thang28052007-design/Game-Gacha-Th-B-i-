package com.gacha.server.entity;

import jakarta.persistence.*;

/**
 * InventoryEntity maps to the 'inventory' table in the database.
 * Represents cards owned by a player.
 */
@Entity
@Table(name = "inventory")
@IdClass(InventoryId.class)
public class InventoryEntity {

    @Id
    @Column(name = "username", length = 100)
    private String username;

    @Id
    @Column(name = "card_id", length = 100)
    private String cardId;

    @Column(name = "quantity", nullable = false)
    private int quantity = 1;

    @Column(name = "atk", nullable = false)
    private int atk;

    @Column(name = "def", nullable = false)
    private int def;

    @Column(name = "hp", nullable = false)
    private int hp;

    public InventoryEntity() {}

    // Getters and Setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getCardId() { return cardId; }
    public void setCardId(String cardId) { this.cardId = cardId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public int getAtk() { return atk; }
    public void setAtk(int atk) { this.atk = atk; }

    public int getDef() { return def; }
    public void setDef(int def) { this.def = def; }

    public int getHp() { return hp; }
    public void setHp(int hp) { this.hp = hp; }
}
