package com.gacha.server.dao;

import com.gacha.common.protocol.UserDTO;
import com.gacha.server.config.HibernateUtil;
import com.gacha.server.entity.UserEntity;
import com.gacha.server.security.AESUtil;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * UserDAO handles all database operations for the users table using Hibernate.
 */
public class UserDAO {

    /**
     * Find all users with pagination.
     */
    public List<UserDTO> findAll(int page, int pageSize) {
        List<UserDTO> users = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<UserEntity> entities = session.createQuery(
                    "from UserEntity order by id asc", UserEntity.class)
                    .setFirstResult((page - 1) * pageSize)
                    .setMaxResults(pageSize)
                    .getResultList();

            for (UserEntity entity : entities) {
                users.add(mapEntityToUser(entity));
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] findAll error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Find user by ID.
     */
    public UserDTO findById(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            UserEntity entity = session.get(UserEntity.class, id);
            if (entity != null) {
                return mapEntityToUser(entity);
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] findById error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Find user by username.
     */
    public UserDTO findByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            UserEntity entity = session.createQuery(
                    "from UserEntity where username = :username", UserEntity.class)
                    .setParameter("username", username)
                    .uniqueResult();
            if (entity != null) {
                return mapEntityToUser(entity);
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] findByUsername error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get the stored password hash for authentication.
     */
    public String getPasswordHash(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            UserEntity entity = session.createQuery(
                    "from UserEntity where username = :username", UserEntity.class)
                    .setParameter("username", username)
                    .uniqueResult();
            if (entity != null) {
                return entity.getPasswordHash();
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] getPasswordHash error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Insert a new user. Email and phone are encrypted before storage.
     */
    public boolean insert(UserDTO user, String passwordHash) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = mapDTOToEntity(user, passwordHash);
                session.persist(entity);
                tx.commit();
                return true;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] insert error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Update user profile (does NOT update password).
     */
    public boolean update(UserDTO user) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.get(UserEntity.class, user.getId());
                if (entity != null) {
                    entity.setEmailEncrypted(user.getEmail() != null ? AESUtil.encrypt(user.getEmail()) : null);
                    entity.setPhoneEncrypted(user.getPhone() != null ? AESUtil.encrypt(user.getPhone()) : null);
                    entity.setRole(user.getRole());
                    entity.setGems(user.getGems());
                    entity.setAccountLevel(user.getAccountLevel());
                    entity.setStatus(user.getStatus() != null ? user.getStatus() : "ACTIVE");

                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] update error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Update user password hash.
     */
    public boolean updatePassword(int userId, String newPasswordHash) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.get(UserEntity.class, userId);
                if (entity != null) {
                    entity.setPasswordHash(newPasswordHash);
                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] updatePassword error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Delete user by ID.
     */
    public boolean delete(int id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.get(UserEntity.class, id);
                if (entity != null) {
                    session.remove(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] delete error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Search users by keyword (matches username or role).
     */
    public List<UserDTO> search(String keyword) {
        List<UserDTO> users = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<UserEntity> entities = session.createQuery(
                    "from UserEntity where lower(username) like :pattern or lower(role) like :pattern order by id asc", UserEntity.class)
                    .setParameter("pattern", "%" + keyword.toLowerCase() + "%")
                    .getResultList();

            for (UserEntity entity : entities) {
                users.add(mapEntityToUser(entity));
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] search error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Count total number of users.
     */
    public int count() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(u) from UserEntity u", Long.class)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[UserDAO] count error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Increment login attempts counter.
     */
    public void incrementLoginAttempts(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (entity != null) {
                    entity.setLoginAttempts(entity.getLoginAttempts() + 1);
                    session.merge(entity);
                }
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] incrementLoginAttempts error: " + e.getMessage());
            }
        }
    }

    /**
     * Reset login attempts counter after successful login.
     */
    public void resetLoginAttempts(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (entity != null) {
                    entity.setLoginAttempts(0);
                    entity.setLockedUntil(null);
                    entity.setStatus("ACTIVE");
                    session.merge(entity);
                }
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] resetLoginAttempts error: " + e.getMessage());
            }
        }
    }

    /**
     * Lock account temporarily for a specified duration.
     */
    public void lockAccount(String username, Timestamp until) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (entity != null) {
                    entity.setLockedUntil(until);
                    entity.setStatus("LOCKED");
                    session.merge(entity);
                }
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] lockAccount error: " + e.getMessage());
            }
        }
    }

    /**
     * Update gems for a user.
     */
    public boolean updateGems(String username, int gems) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (entity != null) {
                    entity.setGems(gems);
                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] updateGems error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Update power rating for a user.
     */
    public boolean updatePowerRating(String username, int powerRating) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity entity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (entity != null) {
                    entity.setPowerRating(powerRating);
                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[UserDAO] updatePowerRating error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Check if a user exists by username.
     */
    public boolean existsByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            UserEntity entity = session.createQuery(
                    "from UserEntity where username = :username", UserEntity.class)
                    .setParameter("username", username)
                    .uniqueResult();
            return entity != null;
        } catch (Exception e) {
            System.err.println("[UserDAO] existsByUsername error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get top N users by power rating for leaderboard.
     */
    public List<UserDTO> getTopByPowerRating(int limit) {
        List<UserDTO> users = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<UserEntity> entities = session.createQuery(
                    "from UserEntity order by powerRating desc", UserEntity.class)
                    .setMaxResults(limit)
                    .getResultList();

            for (UserEntity entity : entities) {
                users.add(mapEntityToUser(entity));
            }
        } catch (Exception e) {
            System.err.println("[UserDAO] getTopByPowerRating error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Maps a UserEntity to a UserDTO object.
     * Decrypts email and phone fields for display.
     */
    private UserDTO mapEntityToUser(UserEntity entity) {
        if (entity == null) return null;
        UserDTO user = new UserDTO();
        user.setId(entity.getId());
        user.setUsername(entity.getUsername());
        user.setEmail(AESUtil.decrypt(entity.getEmailEncrypted()));
        user.setPhone(AESUtil.decrypt(entity.getPhoneEncrypted()));
        user.setRole(entity.getRole());
        user.setGems(entity.getGems());
        user.setAccountLevel(entity.getAccountLevel());
        user.setPowerRating(entity.getPowerRating());
        user.setLoginAttempts(entity.getLoginAttempts());
        user.setLockedUntil(entity.getLockedUntil() != null ? entity.getLockedUntil().toString() : null);
        user.setStatus(entity.getStatus());
        user.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null);
        return user;
    }

    /**
     * Maps a UserDTO to a UserEntity object.
     */
    private UserEntity mapDTOToEntity(UserDTO user, String passwordHash) {
        if (user == null) return null;
        UserEntity entity = new UserEntity();
        entity.setId(user.getId());
        entity.setUsername(user.getUsername());
        if (passwordHash != null) {
            entity.setPasswordHash(passwordHash);
        }
        entity.setEmailEncrypted(user.getEmail() != null ? AESUtil.encrypt(user.getEmail()) : null);
        entity.setPhoneEncrypted(user.getPhone() != null ? AESUtil.encrypt(user.getPhone()) : null);
        entity.setRole(user.getRole() != null ? user.getRole() : "USER");
        entity.setGems(user.getGems());
        entity.setAccountLevel(user.getAccountLevel());
        entity.setPowerRating(user.getPowerRating());
        entity.setLoginAttempts(user.getLoginAttempts());
        if (user.getLockedUntil() != null) {
            try {
                entity.setLockedUntil(Timestamp.valueOf(user.getLockedUntil()));
            } catch (Exception e) {
                // Invalid format
            }
        }
        entity.setStatus(user.getStatus() != null ? user.getStatus() : "ACTIVE");
        return entity;
    }
}
