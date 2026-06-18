package com.gacha.server.dao;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import com.gacha.server.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * CardDAO handles all database operations for the cards table.
 * Implements CRUD operations: findAll, findById, insert, update, delete, search.
 * Supports filtering by rarity and path, and sorting.
 */
public class CardDAO {

    /**
     * Find all cards with pagination.
     */
    public List<CardData> findAll(int page, int pageSize) {
        List<CardData> cards = new ArrayList<>();
        String sql = "SELECT * FROM cards WHERE status = 'ACTIVE' ORDER BY id ASC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, pageSize);
            stmt.setInt(2, (page - 1) * pageSize);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cards.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] findAll error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Find all cards (no pagination) for gacha system.
     */
    public List<CardData> findAllActive() {
        List<CardData> cards = new ArrayList<>();
        String sql = "SELECT * FROM cards WHERE status = 'ACTIVE' ORDER BY id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                cards.add(mapResultSetToCard(rs));
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] findAllActive error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Find card by ID.
     */
    public CardData findById(String id) {
        String sql = "SELECT * FROM cards WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToCard(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] findById error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Insert a new card.
     */
    public boolean insert(CardData card) {
        String sql = "INSERT INTO cards (id, name, rarity, path, atk, def, hp, special_ability) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, card.getCardId());
            stmt.setString(2, card.getName());
            stmt.setString(3, card.getRarity());
            stmt.setString(4, card.getPath() != null ? card.getPath().name() : "HUY_DIET");
            stmt.setInt(5, card.getAtk());
            stmt.setInt(6, card.getDef());
            stmt.setInt(7, card.getHp());
            stmt.setString(8, card.getSpecialAbility() != null ? card.getSpecialAbility().name() : "NONE");
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[CardDAO] insert error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update an existing card.
     */
    public boolean update(CardData card) {
        String sql = "UPDATE cards SET name = ?, rarity = ?, path = ?, atk = ?, def = ?, hp = ?, " +
                     "special_ability = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, card.getName());
            stmt.setString(2, card.getRarity());
            stmt.setString(3, card.getPath() != null ? card.getPath().name() : "HUY_DIET");
            stmt.setInt(4, card.getAtk());
            stmt.setInt(5, card.getDef());
            stmt.setInt(6, card.getHp());
            stmt.setString(7, card.getSpecialAbility() != null ? card.getSpecialAbility().name() : "NONE");
            stmt.setString(8, card.getCardId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[CardDAO] update error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete a card (soft delete — set status to INACTIVE).
     */
    public boolean delete(String id) {
        String sql = "UPDATE cards SET status = 'INACTIVE' WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[CardDAO] delete error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Search cards by keyword (matches name or id).
     */
    public List<CardData> search(String keyword) {
        List<CardData> cards = new ArrayList<>();
        String sql = "SELECT * FROM cards WHERE status = 'ACTIVE' AND " +
                     "(LOWER(name) LIKE ? OR LOWER(id) LIKE ?) ORDER BY id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            String pattern = "%" + keyword.toLowerCase() + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cards.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] search error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Filter cards by rarity.
     */
    public List<CardData> filterByRarity(String rarity) {
        List<CardData> cards = new ArrayList<>();
        String sql = "SELECT * FROM cards WHERE status = 'ACTIVE' AND rarity = ? ORDER BY id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, rarity.toUpperCase());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cards.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] filterByRarity error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Filter cards by path.
     */
    public List<CardData> filterByPath(String path) {
        List<CardData> cards = new ArrayList<>();
        String sql = "SELECT * FROM cards WHERE status = 'ACTIVE' AND path = ? ORDER BY id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, path.toUpperCase());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    cards.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] filterByPath error: " + e.getMessage());
        }
        return cards;
    }

    /**
     * Count total active cards.
     */
    public int count() {
        String sql = "SELECT COUNT(*) FROM cards WHERE status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] count error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count cards by rarity.
     */
    public int countByRarity(String rarity) {
        String sql = "SELECT COUNT(*) FROM cards WHERE status = 'ACTIVE' AND rarity = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, rarity.toUpperCase());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] countByRarity error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Check if a card exists by ID.
     */
    public boolean existsById(String id) {
        String sql = "SELECT 1 FROM cards WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("[CardDAO] existsById error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Maps a ResultSet row to a CardData object.
     */
    private CardData mapResultSetToCard(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String name = rs.getString("name");
        String rarity = rs.getString("rarity");
        int atk = rs.getInt("atk");
        int def = rs.getInt("def");
        int hp = rs.getInt("hp");

        CardPath path;
        try {
            path = CardPath.valueOf(rs.getString("path"));
        } catch (Exception e) {
            path = CardPath.HUY_DIET;
        }

        SpecialAbility ability;
        try {
            ability = SpecialAbility.valueOf(rs.getString("special_ability"));
        } catch (Exception e) {
            ability = SpecialAbility.NONE;
        }

        return new CardData(id, name, rarity, 1, atk, def, hp, path, ability);
    }
}
