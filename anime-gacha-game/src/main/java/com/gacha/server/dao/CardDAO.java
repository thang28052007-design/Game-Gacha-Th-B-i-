package com.gacha.server.dao;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import com.gacha.server.config.HibernateUtil;
import com.gacha.server.entity.CardEntity;
import org.hibernate.Session;
import org.hibernate.Transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * CardDAO handles all database operations for the cards table using Hibernate.
 */
public class CardDAO {

    /**
     * Find all cards with pagination.
     */
    public List<CardData> findAll(int page, int pageSize) {
        List<CardData> cards = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<CardEntity> entities = session.createQuery(
                    "from CardEntity where status = 'ACTIVE' order by id asc", CardEntity.class)
                    .setFirstResult((page - 1) * pageSize)
                    .setMaxResults(pageSize)
                    .getResultList();

            for (CardEntity entity : entities) {
                cards.add(mapEntityToCard(entity));
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] findAll error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Find all cards (no pagination) for gacha system.
     */
    public List<CardData> findAllActive() {
        List<CardData> cards = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<CardEntity> entities = session.createQuery(
                    "from CardEntity where status = 'ACTIVE' order by id asc", CardEntity.class)
                    .getResultList();

            for (CardEntity entity : entities) {
                cards.add(mapEntityToCard(entity));
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] findAllActive error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Find card by ID.
     */
    public CardData findById(String id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CardEntity entity = session.get(CardEntity.class, id);
            if (entity != null) {
                return mapEntityToCard(entity);
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] findById error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Insert a new card.
     */
    public boolean insert(CardData card) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                CardEntity entity = mapCardToEntity(card);
                session.persist(entity);
                tx.commit();
                return true;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[CardDAO] insert error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Update an existing card.
     */
    public boolean update(CardData card) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                CardEntity entity = session.get(CardEntity.class, card.getCardId());
                if (entity != null) {
                    entity.setName(card.getName());
                    entity.setRarity(card.getRarity());
                    entity.setPath(card.getPath() != null ? card.getPath().name() : "HUY_DIET");
                    entity.setAtk(card.getAtk());
                    entity.setDef(card.getDef());
                    entity.setHp(card.getHp());
                    entity.setSpecialAbility(card.getSpecialAbility() != null ? card.getSpecialAbility().name() : "NONE");
                    
                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[CardDAO] update error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Delete a card (soft delete — set status to INACTIVE).
     */
    public boolean delete(String id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                CardEntity entity = session.get(CardEntity.class, id);
                if (entity != null) {
                    entity.setStatus("INACTIVE");
                    session.merge(entity);
                    tx.commit();
                    return true;
                }
                tx.commit();
                return false;
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[CardDAO] delete error: " + e.getMessage());
                return false;
            }
        }
    }

    /**
     * Search cards by keyword (matches name or id).
     */
    public List<CardData> search(String keyword) {
        List<CardData> cards = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<CardEntity> entities = session.createQuery(
                    "from CardEntity where status = 'ACTIVE' and (lower(name) like :pattern or lower(id) like :pattern) order by id asc", CardEntity.class)
                    .setParameter("pattern", "%" + keyword.toLowerCase() + "%")
                    .getResultList();

            for (CardEntity entity : entities) {
                cards.add(mapEntityToCard(entity));
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] search error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Filter cards by rarity.
     */
    public List<CardData> filterByRarity(String rarity) {
        List<CardData> cards = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<CardEntity> entities = session.createQuery(
                    "from CardEntity where status = 'ACTIVE' and rarity = :rarity order by id asc", CardEntity.class)
                    .setParameter("rarity", rarity.toUpperCase())
                    .getResultList();

            for (CardEntity entity : entities) {
                cards.add(mapEntityToCard(entity));
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] filterByRarity error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Filter cards by path.
     */
    public List<CardData> filterByPath(String path) {
        List<CardData> cards = new ArrayList<>();
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            List<CardEntity> entities = session.createQuery(
                    "from CardEntity where status = 'ACTIVE' and path = :path order by id asc", CardEntity.class)
                    .setParameter("path", path.toUpperCase())
                    .getResultList();

            for (CardEntity entity : entities) {
                cards.add(mapEntityToCard(entity));
            }
        } catch (Exception e) {
            System.err.println("[CardDAO] filterByPath error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Count total active cards.
     */
    public int count() {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(c) from CardEntity c where c.status = 'ACTIVE'", Long.class)
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[CardDAO] count error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count cards by rarity.
     */
    public int countByRarity(String rarity) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Long count = session.createQuery(
                    "select count(c) from CardEntity c where c.status = 'ACTIVE' and c.rarity = :rarity", Long.class)
                    .setParameter("rarity", rarity.toUpperCase())
                    .getSingleResult();
            return count != null ? count.intValue() : 0;
        } catch (Exception e) {
            System.err.println("[CardDAO] countByRarity error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Check if a card exists by ID.
     */
    public boolean existsById(String id) {
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            CardEntity entity = session.get(CardEntity.class, id);
            return entity != null;
        } catch (Exception e) {
            System.err.println("[CardDAO] existsById error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Maps a CardEntity to a CardData object.
     */
    private CardData mapEntityToCard(CardEntity entity) {
        if (entity == null) return null;
        CardPath cardPath;
        try {
            cardPath = CardPath.valueOf(entity.getPath());
        } catch (Exception e) {
            cardPath = CardPath.HUY_DIET;
        }

        SpecialAbility ability;
        try {
            ability = SpecialAbility.valueOf(entity.getSpecialAbility());
        } catch (Exception e) {
            ability = SpecialAbility.NONE;
        }

        return new CardData(entity.getId(), entity.getName(), entity.getRarity(), 1,
                entity.getAtk(), entity.getDef(), entity.getHp(), cardPath, ability);
    }

    /**
     * Maps a CardData object to a CardEntity object.
     */
    private CardEntity mapCardToEntity(CardData card) {
        if (card == null) return null;
        CardEntity entity = new CardEntity();
        entity.setId(card.getCardId());
        entity.setName(card.getName());
        entity.setRarity(card.getRarity());
        entity.setPath(card.getPath() != null ? card.getPath().name() : "HUY_DIET");
        entity.setAtk(card.getAtk());
        entity.setDef(card.getDef());
        entity.setHp(card.getHp());
        entity.setSpecialAbility(card.getSpecialAbility() != null ? card.getSpecialAbility().name() : "NONE");
        entity.setStatus("ACTIVE");
        return entity;
    }
}
