package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.Message;
import com.gacha.common.protocol.MessageAction;
import com.gacha.common.protocol.UserDTO;
import com.gacha.server.dao.CardDAO;
import com.gacha.server.dao.InventoryDAO;
import com.gacha.server.dao.SystemLogDAO;
import com.gacha.server.dao.UserDAO;
import com.gacha.server.service.AuthService;
import com.gacha.server.service.CardService;
import com.gacha.server.service.ExportImportService;
import com.gacha.server.service.UserService;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.*;

import com.gacha.server.config.HibernateUtil;
import com.gacha.server.entity.UserEntity;
import org.hibernate.Session;
import org.hibernate.Transaction;

/**
 * ClientHandler executes in a separate thread for each client.
 * Routes requests to appropriate Service/DAO layer methods.
 * 
 * Architecture: ClientHandler → Service → DAO → Database
 * (No direct SQL in ClientHandler — delegated to DAO/Service layer)
 */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private final GameServer server;
    private BufferedReader in;
    private PrintWriter out;
    private String username;
    private String role; // "ADMIN" or "USER"
    private volatile boolean connected = true;
    private final ServerState serverState;
    private final Gson gson = new Gson();

    // Service layer instances
    private final AuthService authService;
    private final CardService cardService;
    private final UserService userService;
    private final ExportImportService exportImportService;
    private final InventoryDAO inventoryDAO;
    private final UserDAO userDAO;
    private final SystemLogDAO logDAO;

    public ClientHandler(Socket socket, GameServer server) {
        this.socket = socket;
        this.server = server;
        this.serverState = ServerState.getInstance();
        this.authService = new AuthService();
        this.cardService = new CardService();
        this.userService = new UserService();
        this.exportImportService = new ExportImportService();
        this.inventoryDAO = new InventoryDAO();
        this.userDAO = new UserDAO();
        this.logDAO = new SystemLogDAO();
    }

    public String getUsername() {
        return username;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            String inputLine;
            while (connected && (inputLine = in.readLine()) != null) {
                if (inputLine.trim().isEmpty()) {
                    continue;
                }
                processMessage(inputLine);
            }
        } catch (IOException e) {
            System.out.println("[ClientHandler] Socket disconnected for user: " + (username != null ? username : "anonymous"));
        } finally {
            closeConnection();
        }
    }

    private void processMessage(String json) {
        try {
            Message msg = Message.fromJson(json);
            if (msg == null || msg.getAction() == null) {
                sendError("Invalid message structure.");
                return;
            }

            switch (msg.getAction()) {
                // --- Auth ---
                case MessageAction.LOGIN:
                    handleLogin(msg);
                    break;
                case MessageAction.REGISTER:
                    handleRegister(msg);
                    break;

                // --- Chat ---
                case MessageAction.CHAT:
                    handleChat(msg);
                    break;

                // --- Gacha (existing game features) ---
                case MessageAction.OPEN_CARD:
                    handleOpenCard(msg);
                    break;
                case MessageAction.GET_COLLECTION:
                    handleGetCollection(msg);
                    break;
                case MessageAction.GET_INVENTORY:
                    handleGetInventory(msg);
                    break;
                case MessageAction.GET_LEADERBOARD:
                    handleGetLeaderboard(msg);
                    break;
                case MessageAction.CHEAT_ADD_GEMS:
                    handleCheatAddGems(msg);
                    break;
                case MessageAction.CHEAT_ALL_CARDS:
                    handleCheatAllCards(msg);
                    break;
                case MessageAction.GET_LINEUP:
                    handleGetLineup(msg);
                    break;
                case MessageAction.SAVE_LINEUP:
                    handleSaveLineup(msg);
                    break;
                case "evaluate_lineup":
                    handleEvaluateLineup(msg);
                    break;
                case "stage_battle":
                    handleStageBattle(msg);
                    break;
                case "get_profile":
                    handleGetProfile(msg);
                    break;

                // --- CRUD Cards (Admin) ---
                case MessageAction.CARD_FIND_ALL:
                    handleCardFindAll(msg);
                    break;
                case MessageAction.CARD_CREATE:
                    handleCardCreate(msg);
                    break;
                case MessageAction.CARD_UPDATE:
                    handleCardUpdate(msg);
                    break;
                case MessageAction.CARD_DELETE:
                    handleCardDelete(msg);
                    break;
                case MessageAction.CARD_SEARCH:
                    handleCardSearch(msg);
                    break;

                // --- CRUD Users (Admin) ---
                case MessageAction.USER_FIND_ALL:
                    handleUserFindAll(msg);
                    break;
                case MessageAction.USER_CREATE:
                    handleUserCreate(msg);
                    break;
                case MessageAction.USER_UPDATE:
                    handleUserUpdate(msg);
                    break;
                case MessageAction.USER_DELETE:
                    handleUserDelete(msg);
                    break;
                case MessageAction.USER_SEARCH:
                    handleUserSearch(msg);
                    break;

                // --- Import/Export ---
                case MessageAction.EXPORT_CARDS_XML:
                    handleExportCardsXml(msg);
                    break;
                case MessageAction.IMPORT_CARDS_XML:
                    handleImportCardsXml(msg);
                    break;

                // --- Dashboard ---
                case MessageAction.GET_DASHBOARD:
                    handleGetDashboard(msg);
                    break;

                default:
                    sendError("Unsupported action: " + msg.getAction());
                    break;
            }
        } catch (Exception e) {
            System.err.println("[ClientHandler] Error processing message: " + e.getMessage());
            sendError("Server error: " + e.getMessage());
        }
    }

    // ==================== AUTH ====================

    private void handleLogin(Message msg) {
        String proposedName = msg.getSender();
        String password = (String) msg.getDataField("password");

        // Use AuthService for authentication
        AuthService.LoginResult result = authService.login(proposedName, password);

        if (result.success) {
            // Register in GameServer's client map
            boolean registered = server.registerClient(result.user.getUsername(), this);
            if (!registered) {
                Message response = new Message(MessageAction.LOGIN_RESULT)
                        .setStatus("error")
                        .setMessage("Tài khoản đang được đăng nhập ở nơi khác.");
                sendMessage(response.toJson());
                return;
            }

            this.username = result.user.getUsername();
            this.role = result.user.getRole();

            // Initialize player in-memory state
            serverState.registerPlayerIfAbsent(username);

            // Load inventory from DB to sync cache
            List<CardData> inventory = inventoryDAO.findAllByUsername(username);
            for (CardData card : inventory) {
                serverState.loadCardForPlayer(username, card);
            }

            // Load lineup from DB
            List<String> lineup = inventoryDAO.getLineup(username);
            serverState.updateLineup(username, lineup);

            // Sync gems from DB
            int dbGems = result.user.getGems();
            int memGems = serverState.getGems(username);
            if (dbGems != memGems) {
                serverState.addGems(username, dbGems - memGems);
            }

            int pityCount = serverState.getPityCount(username);

            Message response = new Message(MessageAction.LOGIN_RESULT)
                    .setStatus("success")
                    .setMessage("Đăng nhập thành công! Role: " + this.role);
            response.addDataField("currentPity", pityCount);
            response.addDataField("gems", serverState.getGems(username));
            response.addDataField("role", this.role);
            response.addDataField("username", this.username);
            sendMessage(response.toJson());
        } else {
            Message response = new Message(MessageAction.LOGIN_RESULT)
                    .setStatus("error")
                    .setMessage(result.message);
            sendMessage(response.toJson());
        }
    }

    private void handleRegister(Message msg) {
        String regUsername = (String) msg.getDataField("username");
        String regPassword = (String) msg.getDataField("password");
        String regEmail = (String) msg.getDataField("email");
        String regPhone = (String) msg.getDataField("phone");

        AuthService.LoginResult result = authService.register(regUsername, regPassword, regEmail, regPhone);

        Message response = new Message(MessageAction.REGISTER_RESULT)
                .setStatus(result.success ? "success" : "error")
                .setMessage(result.message);
        sendMessage(response.toJson());
    }

    // ==================== CHAT ====================

    private void handleChat(Message msg) {
        if (username == null) {
            sendError("Authentication required. Please login first.");
            return;
        }
        msg.setSender(username);

        String receiver = msg.getReceiver();
        if (receiver != null && !receiver.trim().isEmpty()) {
            boolean sent = server.sendPrivateMessage(receiver.trim(), msg);
            if (!sent) {
                sendError("User '" + receiver + "' is offline.");
            } else {
                sendMessage(msg.toJson());
            }
        } else {
            server.broadcastMessage(msg);
        }
    }

    // ==================== GACHA (EXISTING FEATURES) ====================

    private void handleOpenCard(Message msg) {
        if (username == null) {
            sendError("Authentication required.");
            return;
        }

        double countDouble = 1.0;
        Object countObj = msg.getDataField("count");
        if (countObj instanceof Number) {
            countDouble = ((Number) countObj).doubleValue();
        }
        int count = (int) countDouble;
        if (count != 1 && count != 10) count = 1;

        int cost = count * 160;
        boolean deducted = serverState.deductGems(username, cost);
        if (!deducted) {
            sendError("Không đủ Ngọc! Cần " + cost + " nhưng chỉ có " + serverState.getGems(username) + ".");
            return;
        }

        List<CardData> rolledCards = new ArrayList<>();
        List<Map<String, Object>> cardMetaList = new ArrayList<>();
        boolean gotLegendary = false;
        CardData legendaryCard = null;
        int totalRefunded = 0;

        for (int i = 0; i < count; i++) {
            CardData card = serverState.rollCard(username);
            ServerState.AddCardResult result = serverState.addCardToPlayer(username, card);
            rolledCards.add(card);

            // Save to DB via DAO
            if (!result.isMaxEidolonRefund) {
                inventoryDAO.addCard(username, card);
            }

            Map<String, Object> cardMeta = new HashMap<>();
            cardMeta.put("cardId", card.getCardId());
            cardMeta.put("isDuplicate", result.isDuplicate);
            cardMeta.put("currentEidolon", result.currentEidolon);
            cardMeta.put("isMaxEidolonRefund", result.isMaxEidolonRefund);

            if (result.isMaxEidolonRefund) {
                int refundAmount = 100;
                serverState.addGems(username, refundAmount);
                totalRefunded += refundAmount;
                cardMeta.put("refundAmount", refundAmount);
            } else {
                cardMeta.put("refundAmount", 0);
            }
            cardMetaList.add(cardMeta);

            if ("LEGENDARY".equals(card.getRarity())) {
                gotLegendary = true;
                legendaryCard = card;
            }
        }

        // HIBERNATE TRANSACTION: Update gems
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            try {
                UserEntity userEntity = session.createQuery(
                        "from UserEntity where username = :username", UserEntity.class)
                        .setParameter("username", username)
                        .uniqueResult();
                if (userEntity != null) {
                    userEntity.setGems(userEntity.getGems() - cost + totalRefunded);
                    session.merge(userEntity);
                }
                tx.commit();
            } catch (Exception e) {
                tx.rollback();
                System.err.println("[Hibernate-Warning] Gems transaction failed: " + e.getMessage());
            }
        }

        logDAO.log(username, "SUMMON", "Summoned " + count + " cards (cost: " + cost + ", refund: " + totalRefunded + ")", "SUCCESS");

        if (gotLegendary && legendaryCard != null) {
            server.broadcastSystemMessage("🌟 " + username + " summoned LEGENDARY: [" + legendaryCard.getName() + "]! 🌟");
        }

        int pityCount = serverState.getPityCount(username);
        int remainingGems = serverState.getGems(username);

        Message response = new Message(MessageAction.OPEN_CARD_RESULT)
                .setStatus("success")
                .setSender("SERVER");
        response.addDataField("cards", rolledCards);
        response.addDataField("cardMeta", cardMetaList);
        response.addDataField("currentPity", pityCount);
        response.addDataField("remainingGems", remainingGems);
        response.addDataField("totalRefunded", totalRefunded);
        sendMessage(response.toJson());
    }

    private void handleGetCollection(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        List<CardData> collection = serverState.getPlayerCollection(username);
        Message response = new Message(MessageAction.GET_COLLECTION_RESULT)
                .setStatus("success").setSender("SERVER");
        response.addDataField("cards", collection);
        sendMessage(response.toJson());
    }

    private void handleGetInventory(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        List<CardData> collection = serverState.getPlayerCollection(username);
        Message response = new Message(MessageAction.GET_INVENTORY_RESULT)
                .setStatus("success").setSender("SERVER").setData(collection);
        sendMessage(response.toJson());
    }

    private void handleGetLeaderboard(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        List<Map<String, Object>> entries = new ArrayList<>();
        List<UserDTO> topUsers = userService.getTopByPowerRating(100);
        int rank = 1;
        for (UserDTO u : topUsers) {
            Map<String, Object> entry = new HashMap<>();
            entry.put("rank", rank++);
            entry.put("username", u.getUsername());
            entry.put("level", u.getAccountLevel());
            entry.put("totalPower", u.getPowerRating());
            entries.add(entry);
        }

        Message response = new Message(MessageAction.GET_LEADERBOARD_RESULT)
                .setStatus("success").setSender("SERVER");
        response.addDataField("leaderboard", entries);
        response.addDataField("entries", entries);
        sendMessage(response.toJson());
    }

    private void handleCheatAddGems(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        serverState.addGems(username, 9999);
        int currentGems = serverState.getGems(username);
        userDAO.updateGems(username, currentGems);
        logDAO.log(username, "CHEAT_GEMS", "+9999 gems", "SUCCESS");

        Message response = new Message(MessageAction.CHEAT_RESULT).setStatus("success");
        response.addDataField("newGems", currentGems);
        sendMessage(response.toJson());
    }

    private void handleCheatAllCards(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        Map<String, CardData> allCards = CardDatabaseMock.getAllCards();
        int added = 0;
        for (CardData template : allCards.values()) {
            CardData copy = new CardData(template.getCardId(), template.getName(), template.getRarity(), 1,
                template.getAtk(), template.getDef(), template.getHp(), template.getPath(), template.getSpecialAbility());
            serverState.addCardToPlayer(username, copy);
            inventoryDAO.addCard(username, copy);
            added++;
        }
        logDAO.log(username, "CHEAT_ALL_CARDS", "Received all " + added + " cards", "SUCCESS");

        List<CardData> collection = serverState.getPlayerCollection(username);
        Message response = new Message(MessageAction.CHEAT_RESULT).setStatus("success");
        response.addDataField("cheatType", "all_cards");
        response.addDataField("cardsAdded", added);
        response.addDataField("collection", collection);
        sendMessage(response.toJson());
    }

    private void handleGetLineup(Message msg) {
        String user = (String) msg.getDataField("user");
        if (user == null) user = msg.getSender();
        if (user == null || user.trim().isEmpty()) user = this.username;

        List<String> slots = serverState.getLineup(user);
        Message response = new Message(MessageAction.GET_LINEUP_RESULT)
                .setStatus("success").setSender("SERVER");
        response.addDataField("slots", slots);
        sendMessage(response.toJson());
    }

    private void handleSaveLineup(Message msg) {
        String user = (String) msg.getDataField("user");
        if (user == null) user = msg.getSender();
        if (user == null || user.trim().isEmpty()) user = this.username;

        List<?> rawSlots = (List<?>) msg.getDataField("slots");
        if (rawSlots == null || rawSlots.size() != 4) {
            sendError("Đội hình không hợp lệ.");
            return;
        }

        Set<String> uniqueCards = new HashSet<>();
        List<String> cleanSlots = new ArrayList<>();
        for (Object obj : rawSlots) {
            if (obj != null) {
                String cardId = obj.toString().trim();
                if (cardId.isEmpty()) {
                    cleanSlots.add(null);
                } else {
                    if (uniqueCards.contains(cardId)) {
                        sendError("Đội hình không được chứa thẻ trùng!");
                        return;
                    }
                    uniqueCards.add(cardId);
                    cleanSlots.add(cardId);
                }
            } else {
                cleanSlots.add(null);
            }
        }

        // Verify ownership
        List<CardData> collection = serverState.getPlayerCollection(user);
        Set<String> ownedCardIds = new HashSet<>();
        for (CardData c : collection) ownedCardIds.add(c.getCardId());
        for (String cardId : uniqueCards) {
            if (!ownedCardIds.contains(cardId)) {
                sendError("Thẻ " + cardId + " không có trong kho!");
                return;
            }
        }

        int totalAtk = 0, totalDef = 0, totalHp = 0;
        List<CardData> cardsList = new ArrayList<>();
        for (String cardId : cleanSlots) {
            if (cardId != null) {
                CardData card = null;
                for (CardData c : collection) {
                    if (c.getCardId().equals(cardId)) { card = c; break; }
                }
                if (card == null) card = serverState.getCardTemplate(cardId);
                if (card != null) {
                    cardsList.add(card);
                    totalAtk += card.getAtk();
                    totalDef += card.getDef();
                    totalHp += card.getHp();
                }
            }
        }

        serverState.updateLineup(user, cleanSlots);
        LineupEvaluator.EvaluationResult eval = LineupEvaluator.evaluate(cardsList);

        // Save to DB via DAO
        inventoryDAO.saveLineup(user, cleanSlots);
        userDAO.updatePowerRating(user, eval.getFinalPower());

        Message response = new Message(MessageAction.SAVE_LINEUP_RESULT)
                .setStatus("success").setSender("SERVER");
        response.addDataField("totalAtk", totalAtk);
        response.addDataField("totalDef", totalDef);
        response.addDataField("totalHp", totalHp);

        Map<String, Object> evalData = new HashMap<>();
        evalData.put("finalPower", eval.getFinalPower());
        evalData.put("totalPower", eval.getFinalPower());
        evalData.put("tier", eval.getTier());
        evalData.put("synergyBonus", eval.getSynergyBonus());
        evalData.put("message", eval.getMessage());
        evalData.put("activeResonances", eval.getActiveResonances());
        response.addDataField("data", evalData);
        sendMessage(response.toJson());
    }

    private void handleEvaluateLineup(Message msg) {
        List<?> rawSlots = (List<?>) msg.getDataField("slots");
        if (rawSlots == null) { sendError("Đội hình trống."); return; }
        List<CardData> cardsList = new ArrayList<>();
        for (Object obj : rawSlots) {
            if (obj != null) {
                CardData template = serverState.getCardTemplate(obj.toString());
                if (template != null) cardsList.add(template);
            }
        }
        LineupEvaluator.EvaluationResult eval = LineupEvaluator.evaluate(cardsList);
        Message response = new Message("evaluate_lineup_result").setStatus("success").setSender("SERVER");
        Map<String, Object> evalData = new HashMap<>();
        evalData.put("finalPower", eval.getFinalPower());
        evalData.put("totalPower", eval.getFinalPower());
        evalData.put("tier", eval.getTier());
        evalData.put("synergyBonus", eval.getSynergyBonus());
        evalData.put("message", eval.getMessage());
        evalData.put("activeResonances", eval.getActiveResonances());
        response.addDataField("data", evalData);
        sendMessage(response.toJson());
    }

    private void handleStageBattle(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        List<String> slots = serverState.getLineup(username);
        List<CardData> playerLineup = new ArrayList<>();
        for (String cardId : slots) {
            if (cardId != null) {
                CardData template = serverState.getCardTemplate(cardId);
                if (template != null) playerLineup.add(template);
            }
        }

        StageBattleEngine.BattleResult result = StageBattleEngine.simulateBattle(playerLineup);
        int goldReward = 0, gemsReward = 0;
        if ("WIN".equals(result.getGameResult())) { goldReward = 2500; gemsReward = 50; }
        else if (result.getReachedWave() == 3) { goldReward = 500; }

        if (goldReward > 0 || gemsReward > 0) {
            try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                Transaction tx = session.beginTransaction();
                try {
                    UserEntity userEntity = session.createQuery(
                            "from UserEntity where username = :username", UserEntity.class)
                            .setParameter("username", username)
                            .uniqueResult();
                    if (userEntity != null) {
                        userEntity.setCurrency(userEntity.getCurrency() + goldReward);
                        userEntity.setGems(userEntity.getGems() + gemsReward);
                        session.merge(userEntity);
                    }
                    tx.commit();
                } catch (Exception e) {
                    tx.rollback();
                    System.err.println("[Hibernate] Failed to save rewards: " + e.getMessage());
                }
            }
            if (gemsReward > 0) serverState.addGems(username, gemsReward);
        }

        Message response = new Message("stage_battle_result").setStatus("success").setSender("SERVER");
        response.addDataField("gameResult", result.getGameResult());
        response.addDataField("reachedWave", result.getReachedWave());
        Map<String, Integer> rewardsMap = new HashMap<>();
        rewardsMap.put("gold", goldReward);
        rewardsMap.put("gems", gemsReward);
        response.addDataField("rewards", rewardsMap);
        response.addDataField("battleDetails", result.getBattleDetails());
        sendMessage(response.toJson());
    }

    private void handleGetProfile(Message msg) {
        String targetUser = (String) msg.getDataField("targetUser");
        if (targetUser == null || targetUser.trim().isEmpty()) { sendError("Target username empty."); return; }
        targetUser = targetUser.trim();

        UserDTO userProfile = userService.findByUsername(targetUser);
        if (userProfile == null) { sendError("User không tồn tại."); return; }

        List<String> slotIds = inventoryDAO.getLineup(targetUser);
        List<Map<String, Object>> lineupCards = new ArrayList<>();
        for (String cardId : slotIds) {
            if (cardId == null) { lineupCards.add(null); continue; }
            CardData template = serverState.getCardTemplate(cardId);
            if (template == null) { lineupCards.add(null); continue; }

            int quantity = inventoryDAO.getCardQuantity(targetUser, cardId);
            int currentEidolon = Math.min(6, Math.max(0, quantity - 1));

            Map<String, Object> cMap = new HashMap<>();
            cMap.put("cardId", cardId);
            cMap.put("name", template.getName());
            cMap.put("rarity", template.getRarity());
            cMap.put("atk", template.getAtk());
            cMap.put("def", template.getDef());
            cMap.put("hp", template.getHp());
            cMap.put("currentEidolon", currentEidolon);
            cMap.put("path", template.getPath() != null ? template.getPath().name() : "COMMON");
            cMap.put("imagePath", template.getImagePath());
            lineupCards.add(cMap);
        }

        Message response = new Message("get_profile_result").setStatus("success").setSender("SERVER");
        Map<String, Object> data = new HashMap<>();
        data.put("username", targetUser);
        data.put("accountLevel", userProfile.getAccountLevel());
        data.put("createdAt", userProfile.getCreatedAt());
        data.put("lineup", lineupCards);
        response.addDataField("data", data);
        sendMessage(response.toJson());
    }

    // ==================== CRUD CARDS (Admin) ====================

    private boolean requireAdmin() {
        if (username == null) { sendError("Authentication required."); return false; }
        if (!"ADMIN".equals(role)) { sendError("Chỉ Admin mới có quyền thực hiện thao tác này."); return false; }
        return true;
    }

    private void handleCardFindAll(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        int page = getIntField(msg, "page", 1);
        int pageSize = getIntField(msg, "pageSize", 20);
        List<CardData> cards = cardService.findAll(page, pageSize);
        int total = cardService.count();

        Message response = new Message(MessageAction.CARD_FIND_ALL_RESULT).setStatus("success");
        response.addDataField("cards", cards);
        response.addDataField("page", page);
        response.addDataField("pageSize", pageSize);
        response.addDataField("total", total);
        response.addDataField("totalPages", (int) Math.ceil((double) total / pageSize));
        sendMessage(response.toJson());
    }

    private void handleCardCreate(Message msg) {
        if (!requireAdmin()) return;
        Map<?, ?> cardMap = (Map<?, ?>) msg.getDataField("card");
        if (cardMap == null) { sendError("Thiếu dữ liệu thẻ."); return; }

        CardData card = gson.fromJson(gson.toJson(cardMap), CardData.class);
        String error = cardService.createCard(card, username);

        Message response = new Message(MessageAction.CARD_CREATE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Tạo thẻ thành công!");
            // Refresh server state card catalog
            serverState.refreshCatalog();
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleCardUpdate(Message msg) {
        if (!requireAdmin()) return;
        Map<?, ?> cardMap = (Map<?, ?>) msg.getDataField("card");
        if (cardMap == null) { sendError("Thiếu dữ liệu thẻ."); return; }

        CardData card = gson.fromJson(gson.toJson(cardMap), CardData.class);
        String error = cardService.updateCard(card, username);

        Message response = new Message(MessageAction.CARD_UPDATE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Cập nhật thẻ thành công!");
            serverState.refreshCatalog();
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleCardDelete(Message msg) {
        if (!requireAdmin()) return;
        String cardId = (String) msg.getDataField("cardId");
        if (cardId == null) { sendError("Thiếu Card ID."); return; }

        String error = cardService.deleteCard(cardId, username);

        Message response = new Message(MessageAction.CARD_DELETE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Xoá thẻ thành công!");
            serverState.refreshCatalog();
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleCardSearch(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        String keyword = (String) msg.getDataField("keyword");
        String rarity = (String) msg.getDataField("rarity");
        String path = (String) msg.getDataField("path");

        List<CardData> results;
        if (keyword != null && !keyword.trim().isEmpty()) {
            results = cardService.search(keyword);
        } else if (rarity != null && !rarity.trim().isEmpty() && !"ALL".equals(rarity)) {
            results = cardService.filterByRarity(rarity);
        } else if (path != null && !path.trim().isEmpty() && !"ALL".equals(path)) {
            results = cardService.filterByPath(path);
        } else {
            results = cardService.findAll(1, 100);
        }

        Message response = new Message(MessageAction.CARD_SEARCH_RESULT).setStatus("success");
        response.addDataField("cards", results);
        response.addDataField("total", results.size());
        sendMessage(response.toJson());
    }

    // ==================== CRUD USERS (Admin) ====================

    private void handleUserFindAll(Message msg) {
        if (!requireAdmin()) return;
        int page = getIntField(msg, "page", 1);
        int pageSize = getIntField(msg, "pageSize", 20);
        List<UserDTO> users = userService.findAll(page, pageSize);
        int total = userService.count();

        // Clear sensitive data before sending
        for (UserDTO u : users) {
            u.setPassword(null);
        }

        Message response = new Message(MessageAction.USER_FIND_ALL_RESULT).setStatus("success");
        response.addDataField("users", users);
        response.addDataField("page", page);
        response.addDataField("pageSize", pageSize);
        response.addDataField("total", total);
        response.addDataField("totalPages", (int) Math.ceil((double) total / pageSize));
        sendMessage(response.toJson());
    }

    private void handleUserCreate(Message msg) {
        if (!requireAdmin()) return;
        Map<?, ?> userMap = (Map<?, ?>) msg.getDataField("user");
        if (userMap == null) { sendError("Thiếu dữ liệu user."); return; }

        UserDTO user = gson.fromJson(gson.toJson(userMap), UserDTO.class);
        String error = userService.createUser(user, username);

        Message response = new Message(MessageAction.USER_CREATE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Tạo tài khoản thành công!");
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleUserUpdate(Message msg) {
        if (!requireAdmin()) return;
        Map<?, ?> userMap = (Map<?, ?>) msg.getDataField("user");
        if (userMap == null) { sendError("Thiếu dữ liệu user."); return; }

        UserDTO user = gson.fromJson(gson.toJson(userMap), UserDTO.class);
        String error = userService.updateUser(user, username);

        Message response = new Message(MessageAction.USER_UPDATE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Cập nhật tài khoản thành công!");
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleUserDelete(Message msg) {
        if (!requireAdmin()) return;
        int userId = getIntField(msg, "userId", -1);
        if (userId <= 0) { sendError("User ID không hợp lệ."); return; }

        String error = userService.deleteUser(userId, username);

        Message response = new Message(MessageAction.USER_DELETE_RESULT);
        if (error == null) {
            response.setStatus("success").setMessage("Xoá tài khoản thành công!");
        } else {
            response.setStatus("error").setMessage(error);
        }
        sendMessage(response.toJson());
    }

    private void handleUserSearch(Message msg) {
        if (!requireAdmin()) return;
        String keyword = (String) msg.getDataField("keyword");
        List<UserDTO> results = userService.search(keyword);
        for (UserDTO u : results) u.setPassword(null);

        Message response = new Message(MessageAction.USER_SEARCH_RESULT).setStatus("success");
        response.addDataField("users", results);
        sendMessage(response.toJson());
    }

    // ==================== IMPORT/EXPORT ====================

    private void handleExportCardsXml(Message msg) {
        if (username == null) { sendError("Auth required."); return; }
        String xml = exportImportService.exportCardsToXml(username);
        Message response = new Message(MessageAction.EXPORT_CARDS_XML_RESULT);
        if (xml != null) {
            response.setStatus("success").setMessage("Export thành công!");
            response.addDataField("xmlContent", xml);
        } else {
            response.setStatus("error").setMessage("Export thất bại.");
        }
        sendMessage(response.toJson());
    }

    private void handleImportCardsXml(Message msg) {
        if (!requireAdmin()) return;
        String xmlContent = (String) msg.getDataField("xmlContent");
        ExportImportService.ImportResult result = exportImportService.importCardsFromXml(xmlContent, username);

        Message response = new Message(MessageAction.IMPORT_CARDS_XML_RESULT);
        response.setStatus(result.success ? "success" : "error");
        response.setMessage(result.message);
        response.addDataField("importedCount", result.importedCount);
        if (result.success) {
            serverState.refreshCatalog();
        }
        sendMessage(response.toJson());
    }

    // ==================== DASHBOARD ====================

    private void handleGetDashboard(Message msg) {
        if (username == null) { sendError("Auth required."); return; }

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCards", cardService.count());
        stats.put("totalUsers", userService.count());
        stats.put("totalInventory", inventoryDAO.countAll());
        stats.put("onlineUsers", server.getOnlineCount());
        stats.put("commonCards", cardService.countByRarity("COMMON"));
        stats.put("rareCards", cardService.countByRarity("RARE"));
        stats.put("epicCards", cardService.countByRarity("EPIC"));
        stats.put("legendaryCards", cardService.countByRarity("LEGENDARY"));

        Message response = new Message(MessageAction.GET_DASHBOARD_RESULT).setStatus("success");
        response.addDataField("stats", stats);
        sendMessage(response.toJson());
    }

    // ==================== UTILITIES ====================

    public synchronized void sendMessage(String json) {
        if (connected && out != null) {
            out.println(json);
        }
    }

    private void sendError(String errorMsg) {
        Message error = new Message("error").setStatus("error").setMessage(errorMsg);
        sendMessage(error.toJson());
    }

    public synchronized void closeConnection() {
        if (!connected) return;
        connected = false;
        server.removeClient(this);
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            System.err.println("[ClientHandler] Close error: " + e.getMessage());
        }
    }

    private int getIntField(Message msg, String field, int defaultValue) {
        Object obj = msg.getDataField(field);
        if (obj instanceof Number) return ((Number) obj).intValue();
        if (obj instanceof String) {
            try { return Integer.parseInt((String) obj); } catch (Exception e) { /* ignore */ }
        }
        return defaultValue;
    }
}
