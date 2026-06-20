package com.gacha.server.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;

/**
 * SystemLogEntity maps to the 'system_logs' table in the database.
 * Used for logging administrative and system activities.
 */
@Entity
@Table(name = "system_logs")
public class SystemLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    @Column(name = "log_timestamp", nullable = false, insertable = false, updatable = false)
    private Timestamp logTimestamp;

    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Column(name = "detail")
    private String detail;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "SUCCESS";

    public SystemLogEntity() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Timestamp getLogTimestamp() { return logTimestamp; }
    public void setLogTimestamp(Timestamp logTimestamp) { this.logTimestamp = logTimestamp; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
