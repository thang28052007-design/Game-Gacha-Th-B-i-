package com.gacha.server.entity;

import jakarta.persistence.*;

/**
 * PlayerLineupEntity maps to the 'player_lineups' table in the database.
 * Represents the 4 selected active lineup slots for a user.
 */
@Entity
@Table(name = "player_lineups")
public class PlayerLineupEntity {

    @Id
    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "slot_1", length = 100)
    private String slot1;

    @Column(name = "slot_2", length = 100)
    private String slot2;

    @Column(name = "slot_3", length = 100)
    private String slot3;

    @Column(name = "slot_4", length = 100)
    private String slot4;

    public PlayerLineupEntity() {}

    // Getters and Setters
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getSlot1() { return slot1; }
    public void setSlot1(String slot1) { this.slot1 = slot1; }

    public String getSlot2() { return slot2; }
    public void setSlot2(String slot2) { this.slot2 = slot2; }

    public String getSlot3() { return slot3; }
    public void setSlot3(String slot3) { this.slot3 = slot3; }

    public String getSlot4() { return slot4; }
    public void setSlot4(String slot4) { this.slot4 = slot4; }
}
