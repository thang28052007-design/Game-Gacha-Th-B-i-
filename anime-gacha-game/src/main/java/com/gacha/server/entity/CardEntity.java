package com.gacha.server.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;

/**
 * CardEntity maps to the 'cards' table in the database.
 * Used exclusively on the server side for Hibernate ORM.
 */
@Entity
@Table(name = "cards")
public class CardEntity {

    @Id
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "rarity", nullable = false, length = 20)
    private String rarity;

    @Column(name = "path", nullable = false, length = 20)
    private String path;

    @Column(name = "atk", nullable = false)
    private int atk;

    @Column(name = "def", nullable = false)
    private int def;

    @Column(name = "hp", nullable = false)
    private int hp;

    @Column(name = "special_ability", nullable = false, length = 20)
    private String specialAbility = "NONE";

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Timestamp createdAt;

    public CardEntity() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getRarity() { return rarity; }
    public void setRarity(String rarity) { this.rarity = rarity; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public int getAtk() { return atk; }
    public void setAtk(int atk) { this.atk = atk; }

    public int getDef() { return def; }
    public void setDef(int def) { this.def = def; }

    public int getHp() { return hp; }
    public void setHp(int hp) { this.hp = hp; }

    public String getSpecialAbility() { return specialAbility; }
    public void setSpecialAbility(String specialAbility) { this.specialAbility = specialAbility; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
