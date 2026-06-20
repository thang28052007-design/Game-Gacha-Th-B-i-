package com.gacha.server.dao;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import com.gacha.server.config.HibernateUtil;
import com.gacha.server.entity.*;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * InventoryDAO handles all database operations for the inventory table using Hibernate.
 */
public class InventoryDAO {

    /**
     * Find all inventory items for a user with pagination.
     */
    public List<CardData> findByUsername(String username, int page, int pageSize) {
        List<CardData> items = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Object[]> results = session.createQuery(
                    "select i, c from InventoryEntity i join CardEntity c on i.cardId = c.id " +
                    "where i.username = :username order by c.rarity desc, c.name asc", Object[].class)
                    .setParameter("username", username)
                    .setFirstResult((page - 1) * pageSize)
                    .setMaxResults(pageSize)
                    .getResultList();

            for (Object[] row : results) {
                InventoryEntity i = (InventoryEntity) row[0];
                CardEntity c = (CardEntity) row[1];
                items.add(mapEntityToCard(i, c));
            }
        } catch (Exception e) {
            System.err.println("[InventoryDAO] findByUsername error: " + e.getMessage());
        }
        return items;
    }

    /**
     * Find all inventory items for a user (no pagination).
     */
    public List<CardData> findAllByUsername(String username) {
        List<CardData> items = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<Object[]> results = session.createQuery(
                    "select i, c from InventoryEntity i join CardEntity c on i.cardId = c.id " +
                    "where i.username = :username order by c.rarity desc, c.name asc", Object[].class)
                    .setParameter("username", username)
                    .getResultList();

            for (Object[] row : results) {
                InventoryEntity i = (InventoryEntity) row[0];
                CardEntity c = (CardEntity) row[1];
                items.add(mapEntityToCard(i, c));
            }
        } catch (Exception e) {
            System.err.println("[InventoryDAO] findAllByUsername error: " + e.getMessage());
        }
        return items;
    }

    /**
     * Add a card to player's inventory (or increment quantity if already owned).
     */
    public boolean addCard(String username, CardData card) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                InventoryId id = new InventoryId(username, card.getCardId());
                InventoryEntity entity = session.get(InventoryEntity.class, id);
                if (entity != null) {
                    entity.setQuantity(entity.getQuantity() + 1);
                    session.merge(entity);
                } else {
                    entity = new InventoryEntity();
                    entity.setUsername(username);
                    entity.setCardId(card.getCardId());
                    entity.setQuantity(1);
                    entity.setAtk(card.getAtk());
                    entity.setDef(card.getDef());
                    entity.setHp(card.getHp());
                    session.persist(entity);
                }
                tx.commit();
                return true;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[InventoryDAO] addCard error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Remove a card from player's inventory.
     */
    public boolean removeCard(String username, String cardId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                InventoryId id = new InventoryId(username, cardId);
                InventoryEntity entity = session.get(InventoryEntity.class, id);
                if (entity != null) {
                    session.remove(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[InventoryDAO] removeCard error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Get quantity of a specific card for a user.
     */
    public int getCardQuantity(String username, String cardId) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            InventoryId id = new InventoryId(username, cardId);
            InventoryEntity entity = session.get(InventoryEntity.class, id);
            return entity != null ? entity.getQuantity() : 0;
        } catch (Exception e) {
            System.err.println("[InventoryDAO] getCardQuantity error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count total inventory items for a user.
     */
    public int countByUsername(String username) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(i) from InventoryEntity i where i.username = :username", Long.class)
                    .setParameter("username", username)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[InventoryDAO] countByUsername error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count total inventory entries across all users (for dashboard).
     */
    public int countAll() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(i) from InventoryEntity i", Long.class)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[InventoryDAO] countAll error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Save lineup to database.
     */
    public boolean saveLineup(String username, List<String> slots) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                PlayerLineupEntity entity = session.get(PlayerLineupEntity.class, username);
                if (entity == null) {
                    entity = new PlayerLineupEntity();
                    entity.setUsername(username);
                }
                entity.setSlot1(slots.size() > 0 ? slots.get(0) : null);
                entity.setSlot2(slots.size() > 1 ? slots.get(1) : null);
                entity.setSlot3(slots.size() > 2 ? slots.get(2) : null);
                entity.setSlot4(slots.size() > 3 ? slots.get(3) : null);

                session.merge(entity);
                tx.commit();
                return true;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[InventoryDAO] saveLineup error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Get lineup for a user.
     */
    public List<String> getLineup(String username) {
        List<String> slots = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            PlayerLineupEntity entity = session.get(PlayerLineupEntity.class, username);
            if (entity != null) {
                slots.add(entity.getSlot1());
                slots.add(entity.getSlot2());
                slots.add(entity.getSlot3());
                slots.add(entity.getSlot4());
            } else {
                for (int i = 0; i < 4; i++) slots.add(null);
            }
        } catch (Exception e) {
            System.err.println("[InventoryDAO] getLineup error: " + e.getMessage());
            slots.clear();
            for (int i = 0; i < 4; i++) slots.add(null);
        }
        return slots;
    }

    /**
     * Maps an InventoryEntity and CardEntity to a CardData object.
     */
    private CardData mapEntityToCard(InventoryEntity i, CardEntity c) {
        CardPath path;
        try {
            path = CardPath.valueOf(c.getPath());
        } catch (Exception e) {
            path = CardPath.HUY_DIET;
        }

        SpecialAbility ability;
        try {
            ability = SpecialAbility.valueOf(c.getSpecialAbility());
        } catch (Exception e) {
            ability = SpecialAbility.NONE;
        }

        return new CardData(i.getCardId(), c.getName(), c.getRarity(), i.getQuantity(),
                i.getAtk(), i.getDef(), i.getHp(), path, ability);
    }
}
