package com.gacha.server;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.Message;
import com.gacha.common.protocol.MessageAction;
import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class TestBattleSocket {
    private static final Gson gson = new Gson();

    public static void main(String[] args) {
        String testUser = "Trainer_" + new Random().nextInt(100000);
        System.out.println("=== Starting Dynamic Socket Battle Test for user: " + testUser + " ===");
        try (Socket socket = new Socket("localhost", 9020);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true)) {

            // 1. Send Login Message
            System.out.println("[TEST] Sending Login Message...");
            Message loginMsg = new Message(MessageAction.LOGIN).setSender(testUser);
            out.println(loginMsg.toJson());

            Message loginResponse = null;
            String line;
            while ((line = in.readLine()) != null) {
                System.out.println("[TEST] Received line: " + line);
                Message msg = Message.fromJson(line);
                if (MessageAction.LOGIN_RESULT.equals(msg.getAction())) {
                    loginResponse = msg;
                    break;
                }
            }

            if (loginResponse == null || !"success".equals(loginResponse.getStatus())) {
                System.err.println("Login failed!");
                return;
            }

            // 2. Cheat gems & roll 10-rolls multiple times to populate inventory
            System.out.println("[TEST] Cheat adding gems to roll cards...");
            Message cheatMsg = new Message(MessageAction.CHEAT_ADD_GEMS);
            out.println(cheatMsg.toJson());
            System.out.println("[TEST] Cheat response: " + in.readLine());

            System.out.println("[TEST] Summoning 10 cards...");
            Message summonMsg = new Message(MessageAction.OPEN_CARD);
            summonMsg.addDataField("count", 10);
            out.println(summonMsg.toJson());
            String summonLine = in.readLine();
            System.out.println("[TEST] Summon response: " + summonLine.substring(0, Math.min(150, summonLine.length())) + "...");

            // 3. Request inventory / collection
            System.out.println("[TEST] Requesting inventory...");
            Message getInvMsg = new Message(MessageAction.GET_INVENTORY);
            out.println(getInvMsg.toJson());
            
            Message invResponse = null;
            while ((line = in.readLine()) != null) {
                System.out.println("[TEST] Received line during inv: " + line.substring(0, Math.min(100, line.length())) + "...");
                Message msg = Message.fromJson(line);
                if (MessageAction.GET_INVENTORY_RESULT.equals(msg.getAction())) {
                    invResponse = msg;
                    break;
                }
            }

            // Parse returned inventory card list
            List<?> rawCards = (List<?>) invResponse.getData();
            List<String> ownedCardIds = new ArrayList<>();
            if (rawCards != null) {
                for (Object obj : rawCards) {
                    String cardJson = gson.toJson(obj);
                    CardData card = gson.fromJson(cardJson, CardData.class);
                    ownedCardIds.add(card.getCardId());
                }
            }
            System.out.println("[TEST] Owned card IDs: " + ownedCardIds);

            if (ownedCardIds.isEmpty()) {
                System.err.println("Inventory is empty! Cannot test lineup save.");
                return;
            }

            // Take up to 4 unique card IDs for the lineup
            List<String> slots = new ArrayList<>();
            for (String cardId : ownedCardIds) {
                if (!slots.contains(cardId) && slots.size() < 4) {
                    slots.add(cardId);
                }
            }
            while (slots.size() < 4) {
                slots.add(null);
            }

            // 4. Save lineup using owned cards
            System.out.println("[TEST] Saving lineup with slots: " + slots);
            Message saveLineupMsg = new Message(MessageAction.SAVE_LINEUP);
            saveLineupMsg.addDataField("slots", slots);
            out.println(saveLineupMsg.toJson());
            
            Message saveResponse = null;
            while ((line = in.readLine()) != null) {
                System.out.println("[TEST] Received line during save: " + line.substring(0, Math.min(150, line.length())) + "...");
                Message msg = Message.fromJson(line);
                if (MessageAction.SAVE_LINEUP_RESULT.equals(msg.getAction())) {
                    saveResponse = msg;
                    break;
                }
            }

            if (saveResponse == null || !"success".equals(saveResponse.getStatus())) {
                System.err.println("Save lineup failed!");
                return;
            }

            // 5. Send Stage Battle Request
            System.out.println("[TEST] Sending 'stage_battle' message...");
            Message battleMsg = new Message("stage_battle");
            out.println(battleMsg.toJson());

            // 6. Read Stage Battle Result
            Message battleResult = null;
            while ((line = in.readLine()) != null) {
                System.out.println("[TEST] Received line during battle: " + line.substring(0, Math.min(150, line.length())) + "...");
                Message msg = Message.fromJson(line);
                if ("stage_battle_result".equals(msg.getAction())) {
                    battleResult = msg;
                    break;
                }
            }
            
            System.out.println("Result Action: " + battleResult.getAction());
            System.out.println("Result Status: " + battleResult.getStatus());
            
            String gameResult = (String) battleResult.getDataField("gameResult");
            double reachedWave = ((Number) battleResult.getDataField("reachedWave")).doubleValue();
            Map<?, ?> rewards = (Map<?, ?>) battleResult.getDataField("rewards");
            
            System.out.println("======================================");
            System.out.println("Battle Game Result: " + gameResult);
            System.out.println("Reached Wave: " + (int) reachedWave);
            System.out.println("Rewards Map: " + rewards);
            System.out.println("======================================");
            
            if (gameResult != null && (gameResult.equals("WIN") || gameResult.equals("LOSE"))) {
                System.out.println("✅ TEST PASSED: Stage Battle Engine & API integrated successfully!");
            } else {
                System.err.println("❌ TEST FAILED: gameResult field is missing or invalid!");
            }

        } catch (Exception e) {
            System.err.println("❌ TEST ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
