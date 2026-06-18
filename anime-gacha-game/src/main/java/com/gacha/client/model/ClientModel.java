package com.gacha.client.model;

import com.gacha.client.network.NetworkListener;
import com.gacha.client.network.NetworkManager;
import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.Message;
import com.gacha.common.protocol.MessageAction;
import com.google.gson.Gson;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.*;

import java.util.*;

/**
 * ClientModel is the single source of truth for the game client state.
 * It coordinates with NetworkManager to receive raw server messages,
 * decodes/parses them into domain objects, and exposes them as
 * Observable properties for JavaFX Controllers to bind to.
 */
public class ClientModel implements NetworkListener {

    private static ClientModel instance;

    // --- Observable properties representing Client State ---
    private final BooleanProperty connected = new SimpleBooleanProperty(false);
    private final StringProperty username = new SimpleStringProperty("");
    private final StringProperty role = new SimpleStringProperty("USER"); // ADMIN or USER
    private final IntegerProperty gems = new SimpleIntegerProperty(0);
    private final IntegerProperty pity = new SimpleIntegerProperty(0);
    private final StringProperty status = new SimpleStringProperty("OFFLINE");
    private final StringProperty statusStyle = new SimpleStringProperty("-fx-text-fill: #ff2e3a; -fx-font-weight: bold;");

    // Dashboard stats
    private final ObjectProperty<Map<String, Object>> dashboardData = new SimpleObjectProperty<>(null);

    // Card management results (for CRUD callbacks)
    private final ObjectProperty<List<?>> cardManagementData = new SimpleObjectProperty<>(null);
    private final ObjectProperty<List<?>> userManagementData = new SimpleObjectProperty<>(null);
    private final StringProperty crudResultMessage = new SimpleStringProperty("");
    private final StringProperty exportXmlContent = new SimpleStringProperty("");
    private final ObjectProperty<Map<String, Object>> paginationInfo = new SimpleObjectProperty<>(null);
    
    // Inventory and Cards
    private final ObservableList<CardData> collection = FXCollections.observableArrayList();
    private final Map<String, CardData> cardLookup = new HashMap<>();
    
    // Current Lineup Slots (4 slots, elements can be null or cardId)
    private final ObservableList<String> lineupSlots = FXCollections.observableArrayList(Arrays.asList(new String[4]));
    private final IntegerProperty lineupPower = new SimpleIntegerProperty(0);
    private final StringProperty lineupTier = new SimpleStringProperty("C");
    private final StringProperty lineupSynergyMessage = new SimpleStringProperty("Chưa có thông tin đánh giá đội hình.");
    private final ObservableList<Map<String, Object>> activeResonances = FXCollections.observableArrayList();
    
    // Leaderboard
    private final ObservableList<LeaderboardRow> leaderboard = FXCollections.observableArrayList();
    
    // Chat Logs (Each message as a single String appended)
    private final ObservableList<String> chatLogs = FXCollections.observableArrayList();

    // Battle Result Data Wrapper
    public static class BattleResult {
        public final String gameResult;
        public final int reachedWave;
        public final int goldReward;
        public final int gemsReward;
        public final List<String> battleLogs;

        public BattleResult(String gameResult, int reachedWave, int goldReward, int gemsReward, List<String> battleLogs) {
            this.gameResult = gameResult;
            this.reachedWave = reachedWave;
            this.goldReward = goldReward;
            this.gemsReward = gemsReward;
            this.battleLogs = battleLogs;
        }
    }
    
    private final ObjectProperty<BattleResult> battleResult = new SimpleObjectProperty<>(null);
    
    // Summon Result Data Wrapper
    public static class SummonResult {
        public final List<CardData> cards;
        public final List<Map<String, Object>> cardMetas;
        public final int remainingGems;
        public final int totalRefunded;
        public final int newPity;

        public SummonResult(List<CardData> cards, List<Map<String, Object>> cardMetas, int remainingGems, int totalRefunded, int newPity) {
            this.cards = cards;
            this.cardMetas = cardMetas;
            this.remainingGems = remainingGems;
            this.totalRefunded = totalRefunded;
            this.newPity = newPity;
        }
    }
    
    private final ObjectProperty<SummonResult> summonResult = new SimpleObjectProperty<>(null);

    // Profile Details Data Wrapper (Updates popup view)
    private final ObjectProperty<Map<String, Object>> profileData = new SimpleObjectProperty<>(null);

    // Error triggers (Displays floating labels or alert logs)
    private final StringProperty errorMessage = new SimpleStringProperty("");

    private final NetworkManager networkManager;
    private final Gson gson = new Gson();

    private ClientModel() {
        networkManager = NetworkManager.getInstance();
        networkManager.addListener(this);
    }

    public static synchronized ClientModel getInstance() {
        if (instance == null) {
            instance = new ClientModel();
        }
        return instance;
    }

    // --- Business Logic API Methods (called by Controllers to request actions) ---

    public void connect(String host, int port) throws Exception {
        networkManager.connect(host, port);
    }

    public void disconnect() {
        networkManager.disconnect();
    }

    public void login(String username) {
        this.username.set(username);
        Message loginMsg = new Message(MessageAction.LOGIN).setSender(username);
        networkManager.sendMessage(loginMsg);
    }

    public void sendMessage(String content, String receiver) {
        Message chatMsg = new Message(MessageAction.CHAT).setMessage(content);
        if (receiver != null && !receiver.trim().isEmpty()) {
            chatMsg.setReceiver(receiver);
        }
        networkManager.sendMessage(chatMsg);
    }

    public void requestProfile(String targetUser) {
        Message profileMsg = new Message("get_profile").addDataField("targetUser", targetUser);
        networkManager.sendMessage(profileMsg);
    }

    public void summon(int count) {
        Message openMsg = new Message(MessageAction.OPEN_CARD);
        openMsg.addDataField("count", count);
        networkManager.sendMessage(openMsg);
    }

    public void refreshInventory() {
        networkManager.sendMessage(new Message(MessageAction.GET_INVENTORY));
    }

    public void refreshLeaderboard() {
        networkManager.sendMessage(new Message(MessageAction.GET_LEADERBOARD));
    }

    public void refreshLineup() {
        networkManager.sendMessage(new Message(MessageAction.GET_LINEUP));
    }

    public void addGemsCheat() {
        networkManager.sendMessage(new Message(MessageAction.CHEAT_ADD_GEMS));
    }

    public void addAllCardsCheat() {
        networkManager.sendMessage(new Message(MessageAction.CHEAT_ALL_CARDS));
    }

    public void saveLineup(List<String> slots) {
        Message saveMsg = new Message(MessageAction.SAVE_LINEUP);
        saveMsg.addDataField("slots", slots);
        networkManager.sendMessage(saveMsg);
    }

    public void evaluateLineup(List<String> slots) {
        Message evalMsg = new Message("evaluate_lineup");
        evalMsg.addDataField("slots", slots);
        networkManager.sendMessage(evalMsg);
    }

    public void startBattle() {
        Message msg = new Message("stage_battle");
        networkManager.sendMessage(msg);
    }

    // --- CRUD Cards (Admin) ---
    public void requestCardFindAll(int page, int pageSize) {
        Message msg = new Message(MessageAction.CARD_FIND_ALL);
        msg.addDataField("page", page);
        msg.addDataField("pageSize", pageSize);
        networkManager.sendMessage(msg);
    }

    public void requestCardCreate(Map<String, Object> cardData) {
        Message msg = new Message(MessageAction.CARD_CREATE);
        msg.addDataField("card", cardData);
        networkManager.sendMessage(msg);
    }

    public void requestCardUpdate(Map<String, Object> cardData) {
        Message msg = new Message(MessageAction.CARD_UPDATE);
        msg.addDataField("card", cardData);
        networkManager.sendMessage(msg);
    }

    public void requestCardDelete(String cardId) {
        Message msg = new Message(MessageAction.CARD_DELETE);
        msg.addDataField("cardId", cardId);
        networkManager.sendMessage(msg);
    }

    public void requestCardSearch(String keyword, String rarity, String path) {
        Message msg = new Message(MessageAction.CARD_SEARCH);
        msg.addDataField("keyword", keyword);
        msg.addDataField("rarity", rarity);
        msg.addDataField("path", path);
        networkManager.sendMessage(msg);
    }

    // --- CRUD Users (Admin) ---
    public void requestUserFindAll(int page, int pageSize) {
        Message msg = new Message(MessageAction.USER_FIND_ALL);
        msg.addDataField("page", page);
        msg.addDataField("pageSize", pageSize);
        networkManager.sendMessage(msg);
    }

    public void requestUserCreate(Map<String, Object> userData) {
        Message msg = new Message(MessageAction.USER_CREATE);
        msg.addDataField("user", userData);
        networkManager.sendMessage(msg);
    }

    public void requestUserUpdate(Map<String, Object> userData) {
        Message msg = new Message(MessageAction.USER_UPDATE);
        msg.addDataField("user", userData);
        networkManager.sendMessage(msg);
    }

    public void requestUserDelete(int userId) {
        Message msg = new Message(MessageAction.USER_DELETE);
        msg.addDataField("userId", userId);
        networkManager.sendMessage(msg);
    }

    public void requestUserSearch(String keyword) {
        Message msg = new Message(MessageAction.USER_SEARCH);
        msg.addDataField("keyword", keyword);
        networkManager.sendMessage(msg);
    }

    // --- Import/Export ---
    public void requestExportCardsXml() {
        networkManager.sendMessage(new Message(MessageAction.EXPORT_CARDS_XML));
    }

    public void requestImportCardsXml(String xmlContent) {
        Message msg = new Message(MessageAction.IMPORT_CARDS_XML);
        msg.addDataField("xmlContent", xmlContent);
        networkManager.sendMessage(msg);
    }

    // --- Dashboard ---
    public void requestDashboard() {
        networkManager.sendMessage(new Message(MessageAction.GET_DASHBOARD));
    }

    // --- NetworkListener Implementation ---

    @Override
    public void onConnected() {
        Platform.runLater(() -> {
            connected.set(true);
            status.set("CONNECTING");
            statusStyle.set("-fx-text-fill: #FFC425; -fx-font-weight: bold;");
            chatLogs.add("[SYSTEM]: TCP connection established. Authenticating...\n");
        });
    }

    @Override
    public void onDisconnected(String reason) {
        Platform.runLater(() -> {
            connected.set(false);
            status.set("OFFLINE");
            statusStyle.set("-fx-text-fill: #ff2e3a; -fx-font-weight: bold;");
            gems.set(0);
            pity.set(0);
            collection.clear();
            cardLookup.clear();
            for (int i = 0; i < 4; i++) {
                lineupSlots.set(i, null);
            }
            lineupPower.set(0);
            lineupTier.set("C");
            lineupSynergyMessage.set("Chưa có thông tin đánh giá đội hình.");
            activeResonances.clear();
            leaderboard.clear();
            chatLogs.add("[SYSTEM]: " + reason + "\n");
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onMessageReceived(Message message) {
        String action = message.getAction();
        if (MessageAction.LOGIN_RESULT.equals(action)) {
            if ("success".equals(message.getStatus())) {
                Platform.runLater(() -> {
                    chatLogs.add("[SYSTEM]: " + message.getMessage() + "\n");
                    status.set("ONLINE");
                    statusStyle.set("-fx-text-fill: #a0ffc0; -fx-font-weight: bold;");
                    
                    double pityVal = 0;
                    Object pityObj = message.getDataField("currentPity");
                    if (pityObj instanceof Number) {
                        pityVal = ((Number) pityObj).doubleValue();
                    }
                    pity.set((int) pityVal);

                    double gemsVal = 0;
                    Object gemsObj = message.getDataField("gems");
                    if (gemsObj instanceof Number) {
                        gemsVal = ((Number) gemsObj).doubleValue();
                    }
                    gems.set((int) gemsVal);
                    
                    refreshInventory();
                    refreshLeaderboard();
                    refreshLineup();
                });
            } else {
                Platform.runLater(() -> {
                    chatLogs.add("[SYSTEM]: Login Failed: " + message.getMessage() + "\n");
                    disconnect();
                });
            }
        } else if (MessageAction.CHAT.equals(action)) {
            String sender = message.getSender();
            String content = message.getMessage();
            String receiver = message.getReceiver();

            Platform.runLater(() -> {
                if (receiver != null && !receiver.trim().isEmpty()) {
                    if (username.get().equals(sender)) {
                        chatLogs.add("[To " + receiver + "]: " + content + "\n");
                    } else {
                        chatLogs.add("[From " + sender + "]: " + content + "\n");
                    }
                } else {
                    chatLogs.add("[" + sender + "]: " + content + "\n");
                }
            });
        } else if (MessageAction.OPEN_CARD_RESULT.equals(action)) {
            if ("success".equals(message.getStatus())) {
                List<?> rawCards = (List<?>) message.getDataField("cards");
                List<CardData> cards = new ArrayList<>();
                if (rawCards != null) {
                    for (Object obj : rawCards) {
                        String json = gson.toJson(obj);
                        cards.add(gson.fromJson(json, CardData.class));
                    }
                }

                List<?> rawMeta = (List<?>) message.getDataField("cardMeta");
                List<Map<String, Object>> cardMetas = new ArrayList<>();
                if (rawMeta != null) {
                    for (Object obj : rawMeta) {
                        if (obj instanceof Map) {
                            cardMetas.add((Map<String, Object>) obj);
                        }
                    }
                }

                double gemsVal = 0;
                Object gemsObj = message.getDataField("remainingGems");
                if (gemsObj instanceof Number) {
                    gemsVal = ((Number) gemsObj).doubleValue();
                }
                final int remainingGems = (int) gemsVal;

                double refundedVal = 0;
                Object refundedObj = message.getDataField("totalRefunded");
                if (refundedObj instanceof Number) {
                    refundedVal = ((Number) refundedObj).doubleValue();
                }
                final int totalRefunded = (int) refundedVal;

                double pityVal = 0;
                Object pityObj = message.getDataField("currentPity");
                if (pityObj instanceof Number) {
                    pityVal = ((Number) pityObj).doubleValue();
                }
                final int newPity = (int) pityVal;

                Platform.runLater(() -> {
                    pity.set(newPity);
                    summonResult.set(new SummonResult(cards, cardMetas, remainingGems, totalRefunded, newPity));
                    refreshInventory();
                    refreshLeaderboard();
                });
            } else {
                Platform.runLater(() -> {
                    errorMessage.set("Summon Failed: " + message.getMessage());
                });
            }
        } else if (MessageAction.GET_COLLECTION_RESULT.equals(action) || MessageAction.GET_INVENTORY_RESULT.equals(action)) {
            List<?> rawCards = (List<?>) message.getDataField("cards");
            if (rawCards == null) {
                rawCards = (List<?>) message.getData();
            }
            List<CardData> cards = new ArrayList<>();
            if (rawCards != null) {
                for (Object obj : rawCards) {
                    String json = gson.toJson(obj);
                    CardData cd = gson.fromJson(json, CardData.class);
                    cards.add(cd);
                }
            }
            Platform.runLater(() -> {
                collection.setAll(cards);
                cardLookup.clear();
                for (CardData cd : cards) {
                    cardLookup.put(cd.getCardId(), cd);
                }
            });
        } else if ("get_profile_result".equals(action)) {
            if ("success".equals(message.getStatus())) {
                Map<String, Object> data = (Map<String, Object>) message.getDataField("data");
                Platform.runLater(() -> {
                    profileData.set(data);
                });
            } else {
                Platform.runLater(() -> {
                    chatLogs.add("[SYSTEM]: Lỗi xem hồ sơ: " + message.getMessage() + "\n");
                });
            }
        } else if (MessageAction.CHEAT_RESULT.equals(action)) {
            String cheatType = (String) message.getDataField("cheatType");
            if ("all_cards".equals(cheatType)) {
                double added = 0;
                Object addedObj = message.getDataField("cardsAdded");
                if (addedObj instanceof Number) added = ((Number) addedObj).doubleValue();

                List<?> rawCards = (List<?>) message.getDataField("collection");
                List<CardData> cards = new ArrayList<>();
                if (rawCards != null) {
                    for (Object obj : rawCards) {
                        String json = gson.toJson(obj);
                        cards.add(gson.fromJson(json, CardData.class));
                    }
                }
                final int finalAdded = (int) added;
                Platform.runLater(() -> {
                    collection.setAll(cards);
                    cardLookup.clear();
                    for (CardData cd : cards) {
                        cardLookup.put(cd.getCardId(), cd);
                    }
                    chatLogs.add("[SYSTEM]: 🎴 CHEAT: Đã nhận " + finalAdded + " nhân vật! Vào My Collection để xem.\n");
                });
            } else {
                double gemsVal = 0;
                Object gemsObj = message.getDataField("newGems");
                if (gemsObj instanceof Number) gemsVal = ((Number) gemsObj).doubleValue();
                final int newGems = (int) gemsVal;
                Platform.runLater(() -> {
                    gems.set(newGems);
                    chatLogs.add("[SYSTEM]: 🔮 Cheat Activated: +9999 Ngọc! 💎\n");
                });
            }
        } else if ("error".equals(action)) {
            Platform.runLater(() -> {
                chatLogs.add("[SYSTEM]: Error from server: " + message.getMessage() + "\n");
                errorMessage.set("Error: " + message.getMessage());
            });
        } else if (MessageAction.GET_LINEUP_RESULT.equals(action)) {
            List<?> slots = (List<?>) message.getDataField("slots");
            Platform.runLater(() -> {
                if (slots != null && slots.size() == 4) {
                    for (int i = 0; i < 4; i++) {
                        Object val = slots.get(i);
                        lineupSlots.set(i, (val != null) ? val.toString() : null);
                    }
                }
            });
        } else if (MessageAction.SAVE_LINEUP_RESULT.equals(action)) {
            double totalAtk = 0;
            double totalDef = 0;
            double totalHp = 0;
            Object atkObj = message.getDataField("totalAtk");
            Object defObj = message.getDataField("totalDef");
            Object hpObj = message.getDataField("totalHp");
            if (atkObj instanceof Number) totalAtk = ((Number) atkObj).doubleValue();
            if (defObj instanceof Number) totalDef = ((Number) defObj).doubleValue();
            if (hpObj instanceof Number) totalHp = ((Number) hpObj).doubleValue();
            
            final int finalAtk = (int) totalAtk;
            final int finalDef = (int) totalDef;
            final int finalHp = (int) totalHp;

            Map<?, ?> evalData = (Map<?, ?>) message.getDataField("data");
            
            Platform.runLater(() -> {
                chatLogs.add("[SYSTEM]: Đã đồng bộ đội hình thành công! (T.ATK: " + finalAtk + " | T.DEF: " + finalDef + " | T.HP: " + finalHp + ")\n");
                if (evalData != null) {
                    updateEvaluation(evalData);
                }
            });
        } else if ("evaluate_lineup_result".equals(action)) {
            Map<?, ?> evalData = (Map<?, ?>) message.getDataField("data");
            if (evalData != null) {
                Platform.runLater(() -> {
                    updateEvaluation(evalData);
                });
            }
        } else if (MessageAction.GET_LEADERBOARD_RESULT.equals(action)) {
            List<?> rawEntries = (List<?>) message.getDataField("leaderboard");
            if (rawEntries == null) {
                rawEntries = (List<?>) message.getDataField("entries");
            }
            List<LeaderboardRow> rows = new ArrayList<>();
            if (rawEntries != null) {
                for (Object obj : rawEntries) {
                    if (obj instanceof Map) {
                        Map<String, Object> map = (Map<String, Object>) obj;
                        try {
                            int rank = ((Number) map.get("rank")).intValue();
                            String uname = (String) map.get("username");
                            int lvl = ((Number) map.get("level")).intValue();
                            int pwr = ((Number) map.get("totalPower")).intValue();
                            rows.add(new LeaderboardRow(rank, uname, lvl, pwr));
                        } catch (Exception e) {
                            System.err.println("[ClientModel] Error parsing row data: " + e.getMessage());
                        }
                    }
                }
            }
            Platform.runLater(() -> {
                leaderboard.setAll(rows);
            });
        } else if ("stage_battle_result".equals(action)) {
            if ("success".equals(message.getStatus())) {
                String gameResult = (String) message.getDataField("gameResult");
                double reachedWaveDouble = 1;
                Object rwObj = message.getDataField("reachedWave");
                if (rwObj instanceof Number) reachedWaveDouble = ((Number) rwObj).doubleValue();
                int reachedWave = (int) reachedWaveDouble;

                double goldRewardDouble = 0;
                double gemsRewardDouble = 0;
                Map<?, ?> rewards = (Map<?, ?>) message.getDataField("rewards");
                if (rewards != null) {
                    Object goldObj = rewards.get("gold");
                    Object gemsObj = rewards.get("gems");
                    if (goldObj instanceof Number) goldRewardDouble = ((Number) goldObj).doubleValue();
                    if (gemsObj instanceof Number) gemsRewardDouble = ((Number) gemsObj).doubleValue();
                }
                int goldReward = (int) goldRewardDouble;
                int gemsReward = (int) gemsRewardDouble;

                List<?> rawDetails = (List<?>) message.getDataField("battleDetails");
                List<String> combinedLogs = new ArrayList<>();
                if (rawDetails != null) {
                    for (Object detail : rawDetails) {
                        Map<?, ?> waveLogMap = (Map<?, ?>) detail;
                        List<?> logsList = (List<?>) waveLogMap.get("logs");
                        if (logsList != null) {
                            for (Object logLine : logsList) {
                                combinedLogs.add(logLine.toString());
                            }
                        }
                    }
                }
                Platform.runLater(() -> {
                    battleResult.set(new BattleResult(gameResult, reachedWave, goldReward, gemsReward, combinedLogs));
                    refreshInventory();
                    refreshLeaderboard();
                });
            } else {
                Platform.runLater(() -> {
                    errorMessage.set("Battle Error: " + message.getMessage());
                });
            }
        } else if (MessageAction.CARD_FIND_ALL_RESULT.equals(action) || MessageAction.CARD_SEARCH_RESULT.equals(action)) {
            List<?> rawCards = (List<?>) message.getDataField("cards");
            List<CardData> cards = new ArrayList<>();
            if (rawCards != null) {
                for (Object obj : rawCards) {
                    String json = gson.toJson(obj);
                    cards.add(gson.fromJson(json, CardData.class));
                }
            }
            Map<String, Object> pageInfo = new HashMap<>();
            Object totalObj = message.getDataField("total");
            Object pageObj = message.getDataField("page");
            Object totalPagesObj = message.getDataField("totalPages");
            if (totalObj instanceof Number) pageInfo.put("total", ((Number) totalObj).intValue());
            if (pageObj instanceof Number) pageInfo.put("page", ((Number) pageObj).intValue());
            if (totalPagesObj instanceof Number) pageInfo.put("totalPages", ((Number) totalPagesObj).intValue());
            Platform.runLater(() -> {
                cardManagementData.set(cards);
                paginationInfo.set(pageInfo);
            });
        } else if (MessageAction.USER_FIND_ALL_RESULT.equals(action) || MessageAction.USER_SEARCH_RESULT.equals(action)) {
            List<?> rawUsers = (List<?>) message.getDataField("users");
            Platform.runLater(() -> {
                userManagementData.set(rawUsers);
                Map<String, Object> pageInfo = new HashMap<>();
                Object totalObj = message.getDataField("total");
                if (totalObj instanceof Number) pageInfo.put("total", ((Number) totalObj).intValue());
                paginationInfo.set(pageInfo);
            });
        } else if (MessageAction.CARD_CREATE_RESULT.equals(action) || MessageAction.CARD_UPDATE_RESULT.equals(action)
                || MessageAction.CARD_DELETE_RESULT.equals(action)) {
            Platform.runLater(() -> {
                String msg = ("success".equals(message.getStatus()) ? "✅ " : "❌ ") + message.getMessage();
                crudResultMessage.set(msg);
                chatLogs.add("[SYSTEM]: " + msg + "\n");
            });
        } else if (MessageAction.USER_CREATE_RESULT.equals(action) || MessageAction.USER_UPDATE_RESULT.equals(action)
                || MessageAction.USER_DELETE_RESULT.equals(action)) {
            Platform.runLater(() -> {
                String msg = ("success".equals(message.getStatus()) ? "✅ " : "❌ ") + message.getMessage();
                crudResultMessage.set(msg);
                chatLogs.add("[SYSTEM]: " + msg + "\n");
            });
        } else if (MessageAction.EXPORT_CARDS_XML_RESULT.equals(action)) {
            Platform.runLater(() -> {
                if ("success".equals(message.getStatus())) {
                    String xml = (String) message.getDataField("xmlContent");
                    exportXmlContent.set(xml);
                    chatLogs.add("[SYSTEM]: ✅ Export XML thành công!\n");
                } else {
                    chatLogs.add("[SYSTEM]: ❌ Export thất bại: " + message.getMessage() + "\n");
                }
            });
        } else if (MessageAction.IMPORT_CARDS_XML_RESULT.equals(action)) {
            Platform.runLater(() -> {
                String msg = ("success".equals(message.getStatus()) ? "✅ " : "❌ ") + message.getMessage();
                crudResultMessage.set(msg);
                chatLogs.add("[SYSTEM]: " + msg + "\n");
            });
        } else if (MessageAction.GET_DASHBOARD_RESULT.equals(action)) {
            Map<?, ?> stats = (Map<?, ?>) message.getDataField("stats");
            if (stats != null) {
                Map<String, Object> statsMap = new HashMap<>();
                for (Map.Entry<?, ?> entry : stats.entrySet()) {
                    statsMap.put(entry.getKey().toString(), entry.getValue());
                }
                Platform.runLater(() -> dashboardData.set(statsMap));
            }
        }
    }

    private void updateEvaluation(Map<?, ?> evalData) {
        double finalPower = ((Number) evalData.get("finalPower")).doubleValue();
        String tier = (String) evalData.get("tier");
        String synergyBonus = (String) evalData.get("synergyBonus");
        String msgStr = (String) evalData.get("message");
        List<?> activeRes = (List<?>) evalData.get("activeResonances");

        lineupPower.set((int) finalPower);
        lineupTier.set(tier);
        lineupSynergyMessage.set(msgStr + " (Synergy: " + synergyBonus + ")");
        
        List<Map<String, Object>> resList = new ArrayList<>();
        if (activeRes != null) {
            for (Object obj : activeRes) {
                if (obj instanceof Map) {
                    resList.add((Map<String, Object>) obj);
                }
            }
        }
        activeResonances.setAll(resList);
    }

    // --- Setters / Getters / Property Accessors ---

    public BooleanProperty connectedProperty() { return connected; }
    public StringProperty usernameProperty() { return username; }
    public StringProperty roleProperty() { return role; }
    public IntegerProperty gemsProperty() { return gems; }
    public IntegerProperty pityProperty() { return pity; }
    public StringProperty statusProperty() { return status; }
    public StringProperty statusStyleProperty() { return statusStyle; }
    
    public ObservableList<CardData> getCollection() { return collection; }
    public Map<String, CardData> getCardLookup() { return cardLookup; }
    
    public ObservableList<String> getLineupSlots() { return lineupSlots; }
    public IntegerProperty lineupPowerProperty() { return lineupPower; }
    public StringProperty lineupTierProperty() { return lineupTier; }
    public StringProperty lineupSynergyMessageProperty() { return lineupSynergyMessage; }
    public ObservableList<Map<String, Object>> getActiveResonances() { return activeResonances; }
    
    public ObservableList<LeaderboardRow> getLeaderboard() { return leaderboard; }
    
    public ObservableList<String> getChatLogs() { return chatLogs; }
    
    public ObjectProperty<BattleResult> battleResultProperty() { return battleResult; }
    public ObjectProperty<SummonResult> summonResultProperty() { return summonResult; }
    public ObjectProperty<Map<String, Object>> profileDataProperty() { return profileData; }
    public StringProperty errorMessageProperty() { return errorMessage; }

    public ObjectProperty<Map<String, Object>> dashboardDataProperty() { return dashboardData; }
    public ObjectProperty<List<?>> cardManagementDataProperty() { return cardManagementData; }
    public ObjectProperty<List<?>> userManagementDataProperty() { return userManagementData; }
    public StringProperty crudResultMessageProperty() { return crudResultMessage; }
    public StringProperty exportXmlContentProperty() { return exportXmlContent; }
    public ObjectProperty<Map<String, Object>> paginationInfoProperty() { return paginationInfo; }

    public boolean isAdmin() { return "ADMIN".equals(role.get()); }
}
