package com.gacha.server.service;

import com.gacha.common.protocol.CardData;
import com.gacha.server.dao.CardDAO;
import com.gacha.server.dao.SystemLogDAO;

import java.util.List;

/**
 * CardService handles business logic for card management.
 * Provides CRUD operations with input validation and logging.
 */
public class CardService {

    private final CardDAO cardDAO;
    private final SystemLogDAO logDAO;

    public CardService() {
        this.cardDAO = new CardDAO();
        this.logDAO = new SystemLogDAO();
    }

    /**
     * Get all cards with pagination.
     */
    public List<CardData> findAll(int page, int pageSize) {
        return cardDAO.findAll(page, pageSize);
    }

    /**
     * Get all active cards (for gacha system).
     */
    public List<CardData> findAllActive() {
        return cardDAO.findAllActive();
    }

    /**
     * Find card by ID.
     */
    public CardData findById(String id) {
        return cardDAO.findById(id);
    }

    /**
     * Create a new card (Admin only).
     * Validates: ID not empty, name not empty, valid rarity, positive stats.
     */
    public String createCard(CardData card, String adminUsername) {
        // Validation
        if (card.getCardId() == null || card.getCardId().trim().isEmpty()) {
            return "Card ID không được để trống.";
        }
        if (card.getName() == null || card.getName().trim().isEmpty()) {
            return "Tên thẻ không được để trống.";
        }
        if (card.getRarity() == null || card.getRarity().trim().isEmpty()) {
            return "Rarity không được để trống.";
        }
        String rarity = card.getRarity().toUpperCase();
        if (!rarity.equals("COMMON") && !rarity.equals("RARE") && 
            !rarity.equals("EPIC") && !rarity.equals("LEGENDARY")) {
            return "Rarity phải là: COMMON, RARE, EPIC, hoặc LEGENDARY.";
        }
        if (card.getAtk() < 0 || card.getDef() < 0 || card.getHp() <= 0) {
            return "Chỉ số ATK, DEF phải >= 0 và HP phải > 0.";
        }

        // Check duplicate ID
        if (cardDAO.existsById(card.getCardId().trim())) {
            return "Card ID '" + card.getCardId() + "' đã tồn tại.";
        }

        boolean success = cardDAO.insert(card);
        if (success) {
            logDAO.log(adminUsername, "CREATE_CARD", "Created card: " + card.getCardId() + " (" + card.getName() + ")", "SUCCESS");
            return null; // null = no error
        }
        return "Lỗi khi tạo thẻ. Vui lòng thử lại.";
    }

    /**
     * Update an existing card (Admin only).
     */
    public String updateCard(CardData card, String adminUsername) {
        if (card.getCardId() == null || card.getCardId().trim().isEmpty()) {
            return "Card ID không được để trống.";
        }
        if (card.getName() == null || card.getName().trim().isEmpty()) {
            return "Tên thẻ không được để trống.";
        }
        if (card.getAtk() < 0 || card.getDef() < 0 || card.getHp() <= 0) {
            return "Chỉ số ATK, DEF phải >= 0 và HP phải > 0.";
        }

        if (!cardDAO.existsById(card.getCardId())) {
            return "Card ID '" + card.getCardId() + "' không tồn tại.";
        }

        boolean success = cardDAO.update(card);
        if (success) {
            logDAO.log(adminUsername, "UPDATE_CARD", "Updated card: " + card.getCardId(), "SUCCESS");
            return null;
        }
        return "Lỗi khi cập nhật thẻ.";
    }

    /**
     * Delete a card (Admin only — soft delete).
     */
    public String deleteCard(String cardId, String adminUsername) {
        if (cardId == null || cardId.trim().isEmpty()) {
            return "Card ID không được để trống.";
        }

        if (!cardDAO.existsById(cardId)) {
            return "Card ID '" + cardId + "' không tồn tại.";
        }

        boolean success = cardDAO.delete(cardId);
        if (success) {
            logDAO.log(adminUsername, "DELETE_CARD", "Deleted card: " + cardId, "SUCCESS");
            return null;
        }
        return "Lỗi khi xoá thẻ.";
    }

    /**
     * Search cards by keyword.
     */
    public List<CardData> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return cardDAO.findAll(1, 100);
        }
        return cardDAO.search(keyword.trim());
    }

    /**
     * Filter cards by rarity.
     */
    public List<CardData> filterByRarity(String rarity) {
        return cardDAO.filterByRarity(rarity);
    }

    /**
     * Filter cards by path.
     */
    public List<CardData> filterByPath(String path) {
        return cardDAO.filterByPath(path);
    }

    /**
     * Count total active cards.
     */
    public int count() {
        return cardDAO.count();
    }

    /**
     * Count cards by rarity (for dashboard).
     */
    public int countByRarity(String rarity) {
        return cardDAO.countByRarity(rarity);
    }
}
