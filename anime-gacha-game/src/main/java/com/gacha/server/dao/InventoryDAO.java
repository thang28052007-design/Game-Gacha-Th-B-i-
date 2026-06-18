package com.gacha.server.dao;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import com.gacha.server.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * InventoryDAO handles all database operations for the inventory table.
 * Manages the cards that each player owns (their collection).
 */
public class InventoryDAO {

    /**
     * Find all inventory items for a user with pagination.
     */
    public List<CardData> findByUsername(String username, int page, int pageSize) {
        List<CardData> items = new ArrayList<>();
        String sql = "SELECT i.*, c.name, c.rarity, c.path, c.special_ability " +
                     "FROM inventory i JOIN cards c ON i.card_id = c.id " +
                     "WHERE i.username = ? ORDER BY c.rarity DESC, c.name ASC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setInt(2, pageSize);
            stmt.setInt(3, (page - 1) * pageSize);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] findByUsername error: " + e.getMessage());
        }
        return items;
    }

    /**
     * Find all inventory items for a user (no pagination).
     */
    public List<CardData> findAllByUsername(String username) {
        List<CardData> items = new ArrayList<>();
        String sql = "SELECT i.*, c.name, c.rarity, c.path, c.special_ability " +
                     "FROM inventory i JOIN cards c ON i.card_id = c.id " +
                     "WHERE i.username = ? ORDER BY c.rarity DESC, c.name ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(mapResultSetToCard(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] findAllByUsername error: " + e.getMessage());
        }
        return items;
    }

    /**
     * Add a card to player's inventory (or increment quantity if already owned).
     * Uses ON CONFLICT for upsert.
     */
    public boolean addCard(String username, CardData card) {
        String sql;
        if (DatabaseConnection.isMySQL()) {
            sql = "INSERT INTO inventory (username, card_id, quantity, atk, def, hp) " +
                  "VALUES (?, ?, 1, ?, ?, ?) " +
                  "ON DUPLICATE KEY UPDATE quantity = quantity + 1";
        } else {
            sql = "INSERT INTO inventory (username, card_id, quantity, atk, def, hp) " +
                  "VALUES (?, ?, 1, ?, ?, ?) " +
                  "ON CONFLICT (username, card_id) DO UPDATE SET quantity = quantity + 1";
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, card.getCardId());
            stmt.setInt(3, card.getAtk());
            stmt.setInt(4, card.getDef());
            stmt.setInt(5, card.getHp());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] addCard error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Remove a card from player's inventory.
     */
    public boolean removeCard(String username, String cardId) {
        String sql = "DELETE FROM inventory WHERE username = ? AND card_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, cardId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] removeCard error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get quantity of a specific card for a user.
     */
    public int getCardQuantity(String username, String cardId) {
        String sql = "SELECT quantity FROM inventory WHERE username = ? AND card_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, cardId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("quantity");
                }
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] getCardQuantity error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count total inventory items for a user.
     */
    public int countByUsername(String username) {
        String sql = "SELECT COUNT(*) FROM inventory WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] countByUsername error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Count total inventory entries across all users (for dashboard).
     */
    public int countAll() {
        String sql = "SELECT COUNT(*) FROM inventory";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] countAll error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Save lineup to database.
     */
    public boolean saveLineup(String username, List<String> slots) {
        String sql;
        if (DatabaseConnection.isMySQL()) {
            sql = "INSERT INTO player_lineups (username, slot_1, slot_2, slot_3, slot_4) " +
                  "VALUES (?, ?, ?, ?, ?) " +
                  "ON DUPLICATE KEY UPDATE slot_1 = VALUES(slot_1), slot_2 = VALUES(slot_2), " +
                  "slot_3 = VALUES(slot_3), slot_4 = VALUES(slot_4)";
        } else {
            sql = "INSERT INTO player_lineups (username, slot_1, slot_2, slot_3, slot_4) " +
                  "VALUES (?, ?, ?, ?, ?) " +
                  "ON CONFLICT (username) DO UPDATE SET slot_1 = EXCLUDED.slot_1, " +
                  "slot_2 = EXCLUDED.slot_2, slot_3 = EXCLUDED.slot_3, slot_4 = EXCLUDED.slot_4";
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, slots.size() > 0 ? slots.get(0) : null);
            stmt.setString(3, slots.size() > 1 ? slots.get(1) : null);
            stmt.setString(4, slots.size() > 2 ? slots.get(2) : null);
            stmt.setString(5, slots.size() > 3 ? slots.get(3) : null);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] saveLineup error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Get lineup for a user.
     */
    public List<String> getLineup(String username) {
        List<String> slots = new ArrayList<>();
        String sql = "SELECT slot_1, slot_2, slot_3, slot_4 FROM player_lineups WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    slots.add(rs.getString("slot_1"));
                    slots.add(rs.getString("slot_2"));
                    slots.add(rs.getString("slot_3"));
                    slots.add(rs.getString("slot_4"));
                } else {
                    slots.add(null);
                    slots.add(null);
                    slots.add(null);
                    slots.add(null);
                }
            }
        } catch (SQLException e) {
            System.err.println("[InventoryDAO] getLineup error: " + e.getMessage());
            slots.clear();
            for (int i = 0; i < 4; i++) slots.add(null);
        }
        return slots;
    }

    /**
     * Maps a ResultSet row (joined with cards table) to a CardData object.
     */
    private CardData mapResultSetToCard(ResultSet rs) throws SQLException {
        String cardId = rs.getString("card_id");
        String name = rs.getString("name");
        String rarity = rs.getString("rarity");
        int quantity = rs.getInt("quantity");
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

        return new CardData(cardId, name, rarity, quantity, atk, def, hp, path, ability);
    }
}
