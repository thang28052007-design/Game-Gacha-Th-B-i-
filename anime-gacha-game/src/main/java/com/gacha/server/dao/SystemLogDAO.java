package com.gacha.server.dao;

import com.gacha.server.config.HibernateUtil;
import com.gacha.server.entity.SystemLogEntity;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SystemLogDAO handles logging of all system activities to the system_logs table using Hibernate.
 */
public class SystemLogDAO {

    /**
     * Insert a log entry.
     */
    public void log(String username, String action, String detail, String status) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                SystemLogEntity log = new SystemLogEntity();
                log.setUsername(username);
                log.setAction(action);
                log.setDetail(detail);
                log.setStatus(status);
                
                session.persist(log);
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                throw e;
            }
        } catch (Exception e) {
            // Fallback to console if DB logging fails
            System.err.println("[SystemLogDAO-Fallback] " + 
                new Timestamp(System.currentTimeMillis()) + " | " + 
                username + " | " + action + " | " + detail + " | " + status);
            System.err.println("[SystemLogDAO] DB log error: " + e.getMessage());
        }
    }

    /**
     * Find all log entries with pagination (newest first).
     */
    public List<Map<String, Object>> findAll(int page, int pageSize) {
        List<Map<String, Object>> logs = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<SystemLogEntity> entities = session.createQuery(
                    "from SystemLogEntity order by logTimestamp desc", SystemLogEntity.class)
                    .setFirstResult((page - 1) * pageSize)
                    .setMaxResults(pageSize)
                    .getResultList();

            for (SystemLogEntity entity : entities) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("id", entity.getId());
                entry.put("timestamp", entity.getLogTimestamp() != null ? entity.getLogTimestamp().toString() : "");
                entry.put("username", entity.getUsername());
                entry.put("action", entity.getAction());
                entry.put("detail", entity.getDetail());
                entry.put("status", entity.getStatus());
                logs.add(entry);
            }
        } catch (Exception e) {
            System.err.println("[SystemLogDAO] findAll error: " + e.getMessage());
        }
        return logs;
    }

    /**
     * Count total log entries.
     */
    public int count() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(s) from SystemLogEntity s", Long.class)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[SystemLogDAO] count error: " + e.getMessage());
        }
        return 0;
    }
}
