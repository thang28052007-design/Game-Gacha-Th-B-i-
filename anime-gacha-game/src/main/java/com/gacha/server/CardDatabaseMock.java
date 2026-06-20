package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * CardDatabaseMock is a static helper database container for the server,
 * containing static initialization of all 39 anime cards, stats, paths and special abilities.
 */
public class CardDatabaseMock {

    private static final Map<String, CardData> ALL_CARDS = new HashMap<>();
    private static final Map<String, List<CardData>> CARDS_BY_RARITY = new HashMap<>();
    private static final Random RANDOM = new Random();

    static {
        // Initialize rarity sub-lists
        CARDS_BY_RARITY.put("COMMON", new ArrayList<>());
        CARDS_BY_RARITY.put("RARE", new ArrayList<>());
        CARDS_BY_RARITY.put("EPIC", new ArrayList<>());
        CARDS_BY_RARITY.put("LEGENDARY", new ArrayList<>());

        // --- 1. NHÓM HỦY DIỆT (PATH: HUY_DIET, SPECIALABILITY: NONE) ---
        // Common
        registerCard(new CardData("HD_C1", "Kafka", "COMMON", 1, 280, 80, 140, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_C2", "Jing Yuan", "COMMON", 1, 290, 70, 140, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_C3", "Blade", "COMMON", 1, 275, 85, 140, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_C4", "Yao Guang", "COMMON", 1, 300, 60, 140, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_C5", "Hysilen", "COMMON", 1, 285, 75, 140, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_C6", "Sparxie", "COMMON", 1, 270, 90, 140, CardPath.HUY_DIET, SpecialAbility.NONE));

        // Rare
        registerCard(new CardData("HD_R1", "Jingliu", "RARE", 1, 460, 120, 220, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_R2", "Dr.Ratio", "RARE", 1, 480, 100, 220, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_R3", "Boothill", "RARE", 1, 450, 130, 220, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_R4", "Saber", "RARE", 1, 470, 110, 220, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_R5", "Evernight", "RARE", 1, 490, 90, 220, CardPath.HUY_DIET, SpecialAbility.NONE));

        // Epic
        registerCard(new CardData("HD_E1", "The Herta", "EPIC", 1, 750, 200, 350, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_E2", "Archer", "EPIC", 1, 780, 170, 350, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_E3", "Anaxa", "EPIC", 1, 730, 220, 350, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_E4", "Feixiao", "EPIC", 1, 800, 150, 350, CardPath.HUY_DIET, SpecialAbility.NONE));

        // Legendary
        registerCard(new CardData("HD_L1", "Castorice", "LEGENDARY", 1, 1300, 300, 600, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_L2", "Phainon", "LEGENDARY", 1, 1350, 250, 600, CardPath.HUY_DIET, SpecialAbility.NONE));
        registerCard(new CardData("HD_L3", "Silver Wofl Lv999", "LEGENDARY", 1, 1400, 200, 600, CardPath.HUY_DIET, SpecialAbility.NONE));


        // --- 2. NHÓM TRÙ PHÚ (PATH: TRU_PHU, SPECIALABILITY: HEAL) ---
        // Common
        registerCard(new CardData("TP_C1", "Ruan Mei", "COMMON", 1, 80, 120, 300, CardPath.TRU_PHU, SpecialAbility.HEAL));
        registerCard(new CardData("TP_C2", "Fugue", "COMMON", 1, 90, 110, 300, CardPath.TRU_PHU, SpecialAbility.HEAL));

        // Rare
        registerCard(new CardData("TP_R1", "Lingsha", "RARE", 1, 130, 190, 480, CardPath.TRU_PHU, SpecialAbility.HEAL));
        registerCard(new CardData("TP_R2", "Bailu", "RARE", 1, 120, 200, 480, CardPath.TRU_PHU, SpecialAbility.HEAL));

        // Epic
        registerCard(new CardData("TP_E1", "Hyacine", "EPIC", 1, 200, 320, 780, CardPath.TRU_PHU, SpecialAbility.HEAL));

        // Legendary
        registerCard(new CardData("TP_L1", "Huo Huo", "LEGENDARY", 1, 350, 550, 1300, CardPath.TRU_PHU, SpecialAbility.HEAL));


        // --- 3. NHÓM BẢO HỘ (PATH: BAO_HO, SPECIALABILITY: NONE) ---
        // Common
        registerCard(new CardData("BH_C1", "Dang Heng", "COMMON", 1, 70, 230, 200, CardPath.BAO_HO, SpecialAbility.NONE));
        registerCard(new CardData("BH_C2", "Black Swan", "COMMON", 1, 80, 220, 200, CardPath.BAO_HO, SpecialAbility.NONE));

        // Rare
        registerCard(new CardData("BH_R1", "Gepard", "RARE", 1, 110, 370, 320, CardPath.BAO_HO, SpecialAbility.NONE));

        // Epic
        registerCard(new CardData("BH_E1", "Fire Fly", "EPIC", 1, 180, 620, 500, CardPath.BAO_HO, SpecialAbility.NONE));
        registerCard(new CardData("BH_E2", "Argenty", "EPIC", 1, 160, 640, 500, CardPath.BAO_HO, SpecialAbility.NONE));

        // Legendary
        registerCard(new CardData("BH_L1", "Aventurine", "LEGENDARY", 1, 250, 1100, 850, CardPath.BAO_HO, SpecialAbility.NONE));
        registerCard(new CardData("BH_L2", "Fuxuan", "LEGENDARY", 1, 300, 1050, 850, CardPath.BAO_HO, SpecialAbility.NONE));


        // --- 4. NHÓM HÒA HỢP (PATH: HOA_HOP, SPECIALABILITY: BUFF) ---
        // Common
        registerCard(new CardData("HH_C1", "Bronya", "COMMON", 1, 120, 180, 200, CardPath.HOA_HOP, SpecialAbility.BUFF));
        registerCard(new CardData("HH_C2", "Sunday", "COMMON", 1, 110, 190, 200, CardPath.HOA_HOP, SpecialAbility.BUFF));
        registerCard(new CardData("HH_C3", "Tribie", "COMMON", 1, 130, 170, 200, CardPath.HOA_HOP, SpecialAbility.BUFF));

        // Rare
        registerCard(new CardData("HH_R1", "Cyrene", "RARE", 1, 180, 280, 340, CardPath.HOA_HOP, SpecialAbility.BUFF));
        registerCard(new CardData("HH_R2", "Cipher", "RARE", 1, 200, 260, 340, CardPath.HOA_HOP, SpecialAbility.BUFF));

        // Epic
        registerCard(new CardData("HH_E1", "Cerydra", "EPIC", 1, 300, 450, 550, CardPath.HOA_HOP, SpecialAbility.BUFF));

        // Legendary
        registerCard(new CardData("HH_L1", "Sparkle", "LEGENDARY", 1, 500, 750, 950, CardPath.HOA_HOP, SpecialAbility.BUFF));
        registerCard(new CardData("HH_L2", "Robin", "LEGENDARY", 1, 480, 770, 950, CardPath.HOA_HOP, SpecialAbility.BUFF));
    }

    private static void registerCard(CardData card) {
        ALL_CARDS.put(card.getCardId(), card);
        CARDS_BY_RARITY.get(card.getRarity().toUpperCase()).add(card);
    }

    /**
     * Gets a copy of all mock cards mapped by their ID.
     */
    public static Map<String, CardData> getAllCards() {
        return new HashMap<>(ALL_CARDS);
    }

    /**
     * Retrieves a single CardData template by ID.
     */
    public static CardData getCardById(String cardId) {
        return ALL_CARDS.get(cardId);
    }

    /**
     * Selects a random card belonging to a specific rarity class.
     * Returns a fresh copy of the card data.
     *
     * @param rarity Rarity string: COMMON, RARE, EPIC, or LEGENDARY
     * @return A random CardData object of the specified rarity, or null if not found.
     */
    public static CardData getRandomCardByRarity(String rarity) {
        if (rarity == null) return null;
        String rKey = rarity.toUpperCase();
        List<CardData> list = CARDS_BY_RARITY.get(rKey);
        
        if (list == null || list.isEmpty()) {
            return null;
        }

        CardData template = list.get(RANDOM.nextInt(list.size()));
        
        // Return a fresh cloned instance
        return new CardData(template.getCardId(), template.getName(), template.getRarity(), 1,
                template.getAtk(), template.getDef(), template.getHp(), template.getPath(), template.getSpecialAbility());
    }

    /**
     * Refreshes the card catalog from the database.
     * Called when admin creates/updates/deletes cards through CRUD operations.
     */
    public static synchronized void refreshFromDatabase() {
        try {
            com.gacha.server.dao.CardDAO cardDAO = new com.gacha.server.dao.CardDAO();
            List<CardData> dbCards = cardDAO.findAllActive();
            
            ALL_CARDS.clear();
            CARDS_BY_RARITY.get("COMMON").clear();
            CARDS_BY_RARITY.get("RARE").clear();
            CARDS_BY_RARITY.get("EPIC").clear();
            CARDS_BY_RARITY.get("LEGENDARY").clear();

            for (CardData card : dbCards) {
                registerCard(card);
            }
            System.out.println("[CardDatabaseMock] Refreshed from database: " + ALL_CARDS.size() + " cards loaded.");
        } catch (Exception e) {
            System.err.println("[CardDatabaseMock] Failed to refresh from database: " + e.getMessage());
        }
    }
}
