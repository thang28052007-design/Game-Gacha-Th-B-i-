package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ServerState simulates a database/in-memory data store for the game,
 * maintaining card catalogs, player inventories, pity trackers, gems, and leaderboard calculations.
 */
public class ServerState {
    private static ServerState instance;

    // Card Catalog divided by rarity
    private final List<CardData> legendaryCards = new ArrayList<>();
    private final List<CardData> epicCards = new ArrayList<>();
    private final List<CardData> rareCards = new ArrayList<>();
    private final List<CardData> commonCards = new ArrayList<>();

    // Map: username -> (cardId -> CardData)
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, CardData>> userInventories = new ConcurrentHashMap<>();
    
    // Map: username -> score
    private final ConcurrentHashMap<String, Integer> userScores = new ConcurrentHashMap<>();

    // Map: username -> pityCount
    private final ConcurrentHashMap<String, Integer> userPities = new ConcurrentHashMap<>();

    // Map: username -> gems
    private final ConcurrentHashMap<String, Integer> userGems = new ConcurrentHashMap<>();

    // Map: username -> list of 4 card IDs
    private final ConcurrentHashMap<String, List<String>> userLineups = new ConcurrentHashMap<>();

    private static final int PITY_THRESHOLD = 80;
    private static final int INITIAL_GEMS = 1000;

    private ServerState() {
        initializeCatalog();
    }

    public static synchronized ServerState getInstance() {
        if (instance == null) {
            instance = new ServerState();
        }
        return instance;
    }

    private void initializeCatalog() {
        legendaryCards.clear();
        epicCards.clear();
        rareCards.clear();
        commonCards.clear();

        for (CardData card : CardDatabaseMock.getAllCards().values()) {
            String rarity = card.getRarity() != null ? card.getRarity().toUpperCase() : "COMMON";
            switch (rarity) {
                case "LEGENDARY":
                    legendaryCards.add(card);
                    break;
                case "EPIC":
                    epicCards.add(card);
                    break;
                case "RARE":
                    rareCards.add(card);
                    break;
                case "COMMON":
                default:
                    commonCards.add(card);
                    break;
            }
        }
    }

    /**
     * Executes server-side gacha rate algorithm for a specific user, evaluating Pity mechanics.
     */
    public synchronized CardData rollCard(String username) {
        registerPlayerIfAbsent(username);
        
        int pityCount = userPities.get(username);
        CardData template;

        // Pity condition: 81st roll is guaranteed Legendary (reaches threshold of 80 previous non-legendary rolls)
        if (pityCount >= PITY_THRESHOLD) {
            System.out.println("[SERVER] Pity Triggered! Guaranteeing Legendary for: " + username);
            template = getRandomCard(legendaryCards);
        } else {
            double roll = Math.random() * 100.0;
            if (roll < 1.0) {
                template = getRandomCard(legendaryCards);
            } else if (roll < 6.0) {
                template = getRandomCard(epicCards);
            } else if (roll < 26.0) {
                template = getRandomCard(rareCards);
            } else {
                template = getRandomCard(commonCards);
            }
        }

        // Adjust Pity State
        if ("LEGENDARY".equals(template.getRarity())) {
            userPities.put(username, 0); // Reset pity counter
            System.out.println("[SERVER] User " + username + " rolled LEGENDARY! Pity reset to 0.");
        } else {
            userPities.put(username, pityCount + 1); // Increment pity counter
            System.out.println("[SERVER] User " + username + " pity count incremented to " + (pityCount + 1));
        }

        // Return a fresh copy of the card data with full stats
        return new CardData(template.getCardId(), template.getName(), template.getRarity(), 1,
                template.getAtk(), template.getDef(), template.getHp(), template.getPath(), template.getSpecialAbility());
    }

    private CardData getRandomCard(List<CardData> list) {
        int index = (int) (Math.random() * list.size());
        return list.get(index);
    }

    /**
     * Registers a player in-memory on login if they do not exist.
     */
    public void registerPlayerIfAbsent(String username) {
        userInventories.putIfAbsent(username, new ConcurrentHashMap<>());
        userScores.putIfAbsent(username, 0);
        userPities.putIfAbsent(username, 0);
        userGems.putIfAbsent(username, INITIAL_GEMS);
        if (!userLineups.containsKey(username)) {
            List<String> defaultLineup = new ArrayList<>();
            defaultLineup.add(null);
            defaultLineup.add(null);
            defaultLineup.add(null);
            defaultLineup.add(null);
            userLineups.put(username, defaultLineup);
        }
    }

    /**
     * Result of adding a card to a player's inventory.
     * Contains duplicate/eidolon status for max-eidolon refund logic.
     */
    public static class AddCardResult {
        public final boolean isDuplicate;
        public final int currentEidolon;       // eidolon level after add (0-6, where quantity-1 = eidolon)
        public final boolean isMaxEidolonRefund; // true if card was already at E6 (quantity=7)

        public AddCardResult(boolean isDuplicate, int currentEidolon, boolean isMaxEidolonRefund) {
            this.isDuplicate = isDuplicate;
            this.currentEidolon = currentEidolon;
            this.isMaxEidolonRefund = isMaxEidolonRefund;
        }
    }

    /**
     * Max eidolon level. Quantity 7 = E6 (first copy = E0, each dupe = +1 eidolon).
     */
    private static final int MAX_EIDOLON_QUANTITY = 7; // E0=1, E1=2, ... E6=7

    /**
     * Loads an existing card (with specified quantity and stats) from database into player's cache.
     */
    public synchronized void loadCardForPlayer(String username, CardData card) {
        registerPlayerIfAbsent(username);
        ConcurrentHashMap<String, CardData> inventory = userInventories.get(username);
        inventory.put(card.getCardId(), card);
        recalculateScore(username);
    }

    /**
     * Adds rolled card to player's inventory and recalculates their score.
     * Returns an {@link AddCardResult} indicating whether the card is a duplicate
     * and whether the player has hit max eidolon (E6), triggering a gem refund.
     */
    public synchronized AddCardResult addCardToPlayer(String username, CardData card) {
        registerPlayerIfAbsent(username);
        
        ConcurrentHashMap<String, CardData> inventory = userInventories.get(username);
        CardData owned = inventory.get(card.getCardId());

        boolean isDuplicate = (owned != null);
        boolean isMaxEidolonRefund = false;
        int currentEidolon = 0;

        if (owned == null) {
            // First copy — E0
            inventory.put(card.getCardId(), card);
            currentEidolon = 0;
        } else if (owned.getQuantity() >= MAX_EIDOLON_QUANTITY) {
            // Already at max eidolon (E6) — do NOT increment, flag for refund
            isMaxEidolonRefund = true;
            currentEidolon = 6;
            System.out.println("[SERVER] Card " + card.getCardId() + " already at MAX EIDOLON (E6) for user " + username + ". Refund triggered.");
        } else {
            // Duplicate but not maxed — increment eidolon
            owned.incrementQuantity();
            currentEidolon = owned.getQuantity() - 1; // quantity 2 = E1, 3 = E2, etc.
        }

        recalculateScore(username);
        return new AddCardResult(isDuplicate, currentEidolon, isMaxEidolonRefund);
    }

    private void recalculateScore(String username) {
        ConcurrentHashMap<String, CardData> inventory = userInventories.get(username);
        if (inventory == null) return;

        int score = 0;
        for (CardData card : inventory.values()) {
            int baseValue = getRarityScore(card.getRarity());
            score += baseValue * card.getQuantity();
        }
        userScores.put(username, score);
    }

    public int getRarityScore(String rarity) {
        switch (rarity) {
            case "LEGENDARY": return 500;
            case "EPIC": return 100;
            case "RARE": return 30;
            default: return 10;
        }
    }

    public int getPityCount(String username) {
        registerPlayerIfAbsent(username);
        return userPities.get(username);
    }

    public int getGems(String username) {
        registerPlayerIfAbsent(username);
        return userGems.get(username);
    }

    public synchronized void addGems(String username, int amount) {
        registerPlayerIfAbsent(username);
        int current = userGems.get(username);
        userGems.put(username, current + amount);
        System.out.println("[SERVER] User " + username + " gems increased by " + amount + ". New balance: " + (current + amount));
    }

    public synchronized boolean deductGems(String username, int amount) {
        registerPlayerIfAbsent(username);
        int current = userGems.get(username);
        if (current < amount) {
            return false;
        }
        userGems.put(username, current - amount);
        System.out.println("[SERVER] User " + username + " gems deducted by " + amount + ". New balance: " + (current - amount));
        return true;
    }

    public List<CardData> getPlayerCollection(String username) {
        registerPlayerIfAbsent(username);
        ConcurrentHashMap<String, CardData> inventory = userInventories.get(username);
        return new ArrayList<>(inventory.values());
    }

    public List<Map<String, Object>> getLeaderboard() {
        List<Map<String, Object>> leaderboard = new ArrayList<>();
        
        for (Map.Entry<String, Integer> entry : userScores.entrySet()) {
            Map<String, Object> map = new HashMap<>();
            map.put("username", entry.getKey());
            map.put("score", entry.getValue());
            leaderboard.add(map);
        }

        // Sort by score descending, then alphabetically by username
        leaderboard.sort((a, b) -> {
            int scoreA = (int) a.get("score");
            int scoreB = (int) b.get("score");
            if (scoreB != scoreA) {
                return Integer.compare(scoreB, scoreA);
            }
            return ((String) a.get("username")).compareTo((String) b.get("username"));
        });

        return leaderboard;
    }

    public synchronized List<String> getLineup(String username) {
        registerPlayerIfAbsent(username);
        return new ArrayList<>(userLineups.get(username));
    }

    public synchronized void updateLineup(String username, List<String> slots) {
        registerPlayerIfAbsent(username);
        userLineups.put(username, new ArrayList<>(slots));
    }

    public CardData getCardTemplate(String cardId) {
        return CardDatabaseMock.getCardById(cardId);
    }

    /**
     * Refreshes the in-memory card catalog from the database.
     * Called when admin creates/updates/deletes cards.
     */
    public synchronized void refreshCatalog() {
        CardDatabaseMock.refreshFromDatabase();
        initializeCatalog();
        System.out.println("[ServerState] Card catalog refreshed from database.");
    }
}
