package com.gacha.client.controller;

import com.gacha.client.component.CardView;
import com.gacha.client.UIAnimationUtils;
import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import com.google.gson.Gson;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.List;
import java.util.Map;

/**
 * ProfileController displays profile statistics and lineup showcase for a player,
 * applying the neon pulsing border effect for E6 cards.
 */
public class ProfileController {

    @FXML private Label usernameLabel;
    @FXML private Label levelLabel;
    @FXML private Label powerLabel;
    @FXML private Label dateLabel;

    @FXML private StackPane slot1;
    @FXML private StackPane slot2;
    @FXML private StackPane slot3;
    @FXML private StackPane slot4;

    private final Gson gson = new Gson();

    @FXML
    public void initialize() {
        // Initialization if needed
    }

    /**
     * Populates the view with player profile data from the server.
     */
    @SuppressWarnings("unchecked")
    public void setProfileData(Map<String, Object> data) {
        if (data == null) return;

        String username = (String) data.get("username");
        int accountLevel = ((Number) data.get("accountLevel")).intValue();
        String createdAt = (String) data.get("createdAt");
        List<?> lineupList = (List<?>) data.get("lineup");

        usernameLabel.setText(username);
        levelLabel.setText("Lv. " + accountLevel);
        dateLabel.setText(createdAt != null ? createdAt.split(" ")[0] : "Chưa rõ");

        // Clear existing slots content
        StackPane[] slots = {slot1, slot2, slot3, slot4};
        for (StackPane slot : slots) {
            slot.getChildren().clear();
        }

        int totalPower = 0;
        int activeCardsCount = 0;

        if (lineupList != null) {
            for (int i = 0; i < Math.min(lineupList.size(), 4); i++) {
                Object obj = lineupList.get(i);
                if (obj == null) continue;

                Map<String, Object> cardMap = (Map<String, Object>) obj;
                try {
                    String cardId = (String) cardMap.get("cardId");
                    String name = (String) cardMap.get("name");
                    String rarity = (String) cardMap.get("rarity");
                    int atk = ((Number) cardMap.get("atk")).intValue();
                    int def = ((Number) cardMap.get("def")).intValue();
                    int hp = ((Number) cardMap.get("hp")).intValue();
                    int currentEidolon = ((Number) cardMap.get("currentEidolon")).intValue();
                    String pathStr = (String) cardMap.get("path");

                    CardPath path = CardPath.valueOf(pathStr != null ? pathStr : "COMMON");
                    CardData card = new CardData(cardId, name, rarity, 1, atk, def, hp, path, SpecialAbility.NONE);

                    // Instantiate CardView component
                    CardView cardView = new CardView(105, 165);
                    cardView.setCardData(card);

                    // If E6, apply the neon border and pulse effect
                    if (currentEidolon == 6) {
                        cardView.getStyleClass().add("card-e6-neon");
                        // Rhythmic yellow glow pulse
                        UIAnimationUtils.addGlowPulse(cardView, Color.web("#FFC425"));
                    }

                    slots[i].getChildren().add(cardView);

                    // Add base stats to calculation for display
                    double baseScore = atk + def + (hp / 2.0);
                    double rarityMult = getRarityMultiplier(rarity);
                    totalPower += (int) (baseScore * rarityMult);
                    activeCardsCount++;
                } catch (Exception e) {
                    System.err.println("[ProfileController] Error parsing showcase card: " + e.getMessage());
                }
            }
        }

        // Apply a multiplier simulation similar to LineupEvaluator for local power display
        if (activeCardsCount > 0) {
            powerLabel.setText(totalPower + " LP");
        } else {
            powerLabel.setText("0 LP");
        }
    }

    private double getRarityMultiplier(String rarity) {
        if (rarity == null) return 1.0;
        switch (rarity.toUpperCase()) {
            case "LEGENDARY": return 2.0;
            case "EPIC": return 1.5;
            case "RARE": return 1.2;
            default: return 1.0;
        }
    }

    @FXML
    private void handleClose() {
        Stage stage = (Stage) usernameLabel.getScene().getWindow();
        stage.close();
    }
}
