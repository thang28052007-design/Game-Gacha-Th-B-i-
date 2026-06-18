package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.component.CardView;
import com.gacha.common.protocol.CardData;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.animation.FadeTransition;
import javafx.animation.Animation;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LineupManagementController handles the tactical team lineup (max 4 slots),
 * loading inventory cards, dragging or clicking them into slots,
 * and saving changes. It binds directly to the ClientModel.
 */
public class LineupManagementController {

    @FXML private StackPane slot1;
    @FXML private StackPane slot2;
    @FXML private StackPane slot3;
    @FXML private StackPane slot4;

    @FXML private ScrollPane inventoryScrollPane;
    @FXML private FlowPane inventoryFlowPane;
    @FXML private FlowPane resonanceFlowPane;

    @FXML private Label totalStatsLabel;
    @FXML private Label statusLabel;
    @FXML private Button saveBtn;

    @FXML private Label powerLabel;
    @FXML private Label tierLabel;
    @FXML private StackPane tierContainer;
    @FXML private Label synergyMessageLabel;
    @FXML private ComboBox<String> rarityFilter;
    @FXML private ComboBox<String> pathFilter;

    private ClientModel model;

    private final String[] selectedSlots = new String[4];
    private final StackPane[] slotPanes = new StackPane[4];
    private List<CardData> inventoryList = new ArrayList<>();
    private final Map<String, CardData> cardLookup = new HashMap<>();

    private int activeSlotIndex = -1; // -1 means no slot specifically active for selection

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();

        slotPanes[0] = slot1;
        slotPanes[1] = slot2;
        slotPanes[2] = slot3;
        slotPanes[3] = slot4;

        // Initialize filters
        rarityFilter.getItems().addAll("ALL", "LEGENDARY", "EPIC", "RARE", "COMMON");
        rarityFilter.getSelectionModel().selectFirst();
        pathFilter.getItems().addAll("ALL", "BAO_HO", "TRU_PHU", "HUY_DIET", "HOA_HOP");
        pathFilter.getSelectionModel().selectFirst();

        // Listen for filter actions to update available inventory
        rarityFilter.setOnAction(event -> renderInventory());
        pathFilter.setOnAction(event -> renderInventory());

        setupSlotInteractions();
        setupSaveAction();

        // Setup reactive listeners to the ClientModel
        model.getCollection().addListener((javafx.collections.ListChangeListener<CardData>) c -> {
            Platform.runLater(() -> {
                this.inventoryList = new ArrayList<>(model.getCollection());
                this.cardLookup.clear();
                for (CardData cd : this.inventoryList) {
                    this.cardLookup.put(cd.getCardId(), cd);
                }
                renderInventory();
                updateLineupSlots();
                calculateLocalStats();
            });
        });

        model.getLineupSlots().addListener((javafx.collections.ListChangeListener<String>) c -> {
            Platform.runLater(() -> {
                for (int i = 0; i < 4; i++) {
                    selectedSlots[i] = model.getLineupSlots().get(i);
                }
                saveBtn.setDisable(false);
                statusLabel.setText("Đội hình đã được cập nhật từ Server.");
                highlightActiveSlot();
                renderLineupSlots();
                renderInventory();
                calculateLocalStats();
            });
        });

        model.lineupPowerProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> updateEvaluationUI(newVal.intValue(), model.lineupTierProperty().get(), model.lineupSynergyMessageProperty().get()));
        });
        model.lineupTierProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> updateEvaluationUI(model.lineupPowerProperty().get(), newVal, model.lineupSynergyMessageProperty().get()));
        });
        model.lineupSynergyMessageProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> updateEvaluationUI(model.lineupPowerProperty().get(), model.lineupTierProperty().get(), newVal));
        });

        model.getActiveResonances().addListener((javafx.collections.ListChangeListener<Map<String, Object>>) c -> {
            Platform.runLater(() -> renderActiveResonances(model.getActiveResonances()));
        });

        model.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                if (!newVal) {
                    statusLabel.setText("Mất kết nối.");
                    saveBtn.setDisable(true);
                } else {
                    saveBtn.setDisable(false);
                    statusLabel.setText("Đã kết nối.");
                }
            });
        });

        model.errorMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty() && newVal.startsWith("Error")) {
                Platform.runLater(() -> {
                    saveBtn.setDisable(false);
                    statusLabel.setText(newVal);
                });
            }
        });

        // Initialize state variables from model immediately
        this.inventoryList = new ArrayList<>(model.getCollection());
        for (CardData cd : this.inventoryList) {
            this.cardLookup.put(cd.getCardId(), cd);
        }
        for (int i = 0; i < 4; i++) {
            selectedSlots[i] = model.getLineupSlots().get(i);
        }

        saveBtn.setDisable(!model.connectedProperty().get());
        statusLabel.setText(model.connectedProperty().get() ? "Đã sẵn sàng." : "Chưa kết nối.");
        
        highlightActiveSlot();
        renderLineupSlots();
        renderInventory();
        calculateLocalStats();
        updateEvaluationUI(model.lineupPowerProperty().get(), model.lineupTierProperty().get(), model.lineupSynergyMessageProperty().get());
        renderActiveResonances(model.getActiveResonances());
    }

    private void setupSlotInteractions() {
        for (int i = 0; i < 4; i++) {
            final int index = i;
            slotPanes[index].setCursor(javafx.scene.Cursor.HAND);
            slotPanes[index].setOnMouseClicked(event -> handleSlotClick(index));
        }
    }

    private void handleSlotClick(int index) {
        if (selectedSlots[index] != null) {
            // Remove card from slot
            selectedSlots[index] = null;
            activeSlotIndex = -1;
            statusLabel.setText("Đã gỡ thẻ khỏi Slot " + (index + 1));
            updateUI();
        } else {
            // Highlight empty slot to wait for card selection
            activeSlotIndex = index;
            statusLabel.setText("Chọn một thẻ từ kho đồ để đưa vào Slot " + (index + 1));
            highlightActiveSlot();
        }
    }

    private void highlightActiveSlot() {
        for (int i = 0; i < 4; i++) {
            slotPanes[i].getStyleClass().remove("active-slot-border");
        }
        if (activeSlotIndex != -1) {
            slotPanes[activeSlotIndex].getStyleClass().add("active-slot-border");
        }
    }

    private void handleCardSelection(CardData card) {
        String cardId = card.getCardId();

        // Check for duplicates in lineup
        for (String id : selectedSlots) {
            if (cardId.equals(id)) {
                statusLabel.setText("Thẻ '" + card.getName() + "' đã có trong đội hình!");
                return;
            }
        }

        int targetIndex = activeSlotIndex;
        if (targetIndex == -1) {
            // Find first empty slot automatically
            for (int i = 0; i < 4; i++) {
                if (selectedSlots[i] == null) {
                    targetIndex = i;
                    break;
                }
            }
        }

        if (targetIndex != -1) {
            selectedSlots[targetIndex] = cardId;
            activeSlotIndex = -1;
            statusLabel.setText("Đã gán '" + card.getName() + "' vào Slot " + (targetIndex + 1));
            updateUI();
        } else {
            statusLabel.setText("Đội hình đã đầy! Hãy click vào một slot để gỡ bớt thẻ.");
        }
    }

    private void setupSaveAction() {
        saveBtn.setOnAction(event -> {
            statusLabel.setText("Đang đồng bộ với Server...");
            saveBtn.setDisable(true);

            List<String> slotsList = new ArrayList<>();
            for (String id : selectedSlots) {
                slotsList.add(id);
            }

            model.saveLineup(slotsList);
        });
    }

    private void updateUI() {
        highlightActiveSlot();
        renderLineupSlots();
        renderInventory(); // Refresh available inventory list
        calculateLocalStats();

        // Trigger real-time evaluation with current local lineup modifications
        List<String> slotsList = new ArrayList<>();
        for (String id : selectedSlots) {
            slotsList.add(id);
        }
        model.evaluateLineup(slotsList);
    }

    private void updateLineupSlots() {
        renderLineupSlots();
    }

    private void renderLineupSlots() {
        for (int i = 0; i < 4; i++) {
            slotPanes[i].getChildren().clear();
            String cardId = selectedSlots[i];

            if (cardId == null) {
                // Show empty placeholder
                VBox placeholder = new VBox();
                placeholder.setAlignment(Pos.CENTER);
                placeholder.setStyle("-fx-background-color: rgba(255, 255, 255, 0.5); -fx-background-radius: 12px; " +
                         "-fx-border-color: #FFC425; -fx-border-width: 2px; -fx-border-radius: 12px; -fx-border-style: dashed;");
                
                Label plusLabel = new Label("+");
                plusLabel.setStyle("-fx-font-size: 32px; -fx-text-fill: #FFC425; -fx-font-weight: bold;");
                
                Label label = new Label("Trống");
                label.setStyle("-fx-font-size: 11px; -fx-text-fill: #8e8e93;");
                
                placeholder.getChildren().addAll(plusLabel, label);
                slotPanes[i].getChildren().add(placeholder);
            } else {
                CardData card = cardLookup.get(cardId);
                if (card != null) {
                    CardView cardView = new CardView(120, 180);
                    cardView.setCardData(card);
                    slotPanes[i].getChildren().add(cardView);
                }
            }
        }
    }

    private void renderInventory() {
        inventoryFlowPane.getChildren().clear();

        String selRarity = rarityFilter.getValue();
        String selPath = pathFilter.getValue();

        // Sort available inventory (highest rarity first, then alphabetically by name)
        List<CardData> sortedInventory = new ArrayList<>(inventoryList);
        sortedInventory.sort((c1, c2) -> {
            int w1 = getRarityWeight(c1.getRarity());
            int w2 = getRarityWeight(c2.getRarity());
            if (w2 != w1) {
                return Integer.compare(w2, w1);
            }
            return c1.getName().compareTo(c2.getName());
        });

        for (CardData card : sortedInventory) {
            if (isCardInLineup(card.getCardId())) {
                continue; // Hide card if it's already in the lineup
            }

            // Check filters
            boolean rarityMatch = (selRarity == null || "ALL".equalsIgnoreCase(selRarity) || selRarity.equalsIgnoreCase(card.getRarity()));
            boolean pathMatch = (selPath == null || "ALL".equalsIgnoreCase(selPath) || selPath.equalsIgnoreCase(card.getPath().name()));

            if (!rarityMatch || !pathMatch) {
                continue; // Skip card if it doesn't match filter
            }

            CardView item = new CardView(120, 180);
            item.setCardData(card);
            item.setCursor(javafx.scene.Cursor.HAND);
            item.setOnMouseClicked(event -> handleCardSelection(card));

            inventoryFlowPane.getChildren().add(item);
        }
    }

    private int getRarityWeight(String rarity) {
        if (rarity == null) return 1;
        switch (rarity.toUpperCase()) {
            case "LEGENDARY": return 4;
            case "EPIC": return 3;
            case "RARE": return 2;
            default: return 1;
        }
    }

    private boolean isCardInLineup(String cardId) {
        if (cardId == null) return false;
        for (String slotCardId : selectedSlots) {
            if (cardId.equals(slotCardId)) {
                return true;
            }
        }
        return false;
    }

    private void calculateLocalStats() {
        int totalAtk = 0;
        int totalDef = 0;
        int totalHp = 0;

        for (String id : selectedSlots) {
            if (id != null) {
                CardData card = cardLookup.get(id);
                if (card != null) {
                    totalAtk += card.getAtk();
                    totalDef += card.getDef();
                    totalHp += card.getHp();
                }
            }
        }

        totalStatsLabel.setText(String.format("T.ATK: %d  |  T.DEF: %d  |  T.HP: %d", totalAtk, totalDef, totalHp));
    }

    private void updateEvaluationUI(int finalPower, String tier, String message) {
        if (powerLabel != null) powerLabel.setText(String.valueOf(finalPower));
        if (tierLabel != null) tierLabel.setText(tier);
        if (synergyMessageLabel != null) synergyMessageLabel.setText(message);

        if (tierContainer != null) {
            String baseStyle = "-fx-background-radius: 50%; -fx-border-width: 3px; -fx-border-radius: 50%; -fx-alignment: center; " +
                    "-fx-min-width: 50px; -fx-min-height: 50px; -fx-max-width: 50px; -fx-max-height: 50px; ";
            if ("S".equalsIgnoreCase(tier) || "A".equalsIgnoreCase(tier)) {
                tierContainer.setStyle(baseStyle + "-fx-background-color: #D61119; -fx-border-color: #1E1E1E;");
                tierLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
            } else {
                tierContainer.setStyle(baseStyle + "-fx-background-color: #FFFFFF; -fx-border-color: #1E1E1E;");
                tierLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1E1E1E;");
            }
        }
    }

    private void renderActiveResonances(List<?> activeResonances) {
        if (resonanceFlowPane == null) return;
        resonanceFlowPane.getChildren().clear();

        if (activeResonances == null || activeResonances.isEmpty()) {
            Label noResLabel = new Label("Chưa kích hoạt hiệu ứng Vận Mệnh");
            noResLabel.setStyle("-fx-text-fill: rgba(30, 30, 30, 0.4); -fx-font-size: 11px; -fx-font-style: italic;");
            resonanceFlowPane.getChildren().add(noResLabel);
            return;
        }

        for (Object obj : activeResonances) {
            if (obj instanceof Map) {
                Map<?, ?> map = (Map<?, ?>) obj;
                String code = (String) map.get("code");
                String name = (String) map.get("name");
                String description = (String) map.get("description");

                Label badge = new Label(name);
                badge.setStyle(
                    "-fx-background-color: #D61119; " +
                    "-fx-text-fill: #FFFFFF; " +
                    "-fx-font-size: 11px; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 4px 8px; " +
                    "-fx-background-radius: 3px; " +
                    "-fx-border-color: #FFC425; " +
                    "-fx-border-width: 1px; " +
                    "-fx-border-radius: 3px; " +
                    "-fx-cursor: hand;"
                );

                DropShadow glow = new DropShadow();
                glow.setColor(Color.web("#FFC425"));
                glow.setRadius(5);
                badge.setEffect(glow);

                // Pulse animation
                FadeTransition flash = new FadeTransition(Duration.millis(1000), badge);
                flash.setFromValue(1.0);
                flash.setToValue(0.65);
                flash.setAutoReverse(true);
                flash.setCycleCount(Animation.INDEFINITE);
                flash.play();

                // Frosted tooltips
                Popup popup = new Popup();
                Label tooltipLabel = new Label(description);
                tooltipLabel.setStyle(
                    "-fx-background-color: rgba(15, 17, 30, 0.95); " +
                    "-fx-text-fill: #FFC425; " +
                    "-fx-border-color: rgba(255, 196, 37, 0.5); " +
                    "-fx-border-width: 1.5px; " +
                    "-fx-border-radius: 4px; " +
                    "-fx-background-radius: 4px; " +
                    "-fx-padding: 6px 12px; " +
                    "-fx-font-size: 12px; " +
                    "-fx-font-weight: bold;"
                );

                DropShadow shadow = new DropShadow();
                shadow.setColor(Color.BLACK);
                shadow.setRadius(5);
                tooltipLabel.setEffect(shadow);

                popup.getContent().add(tooltipLabel);

                badge.setOnMouseEntered(event -> {
                    tooltipLabel.setOpacity(0.0);
                    popup.show(badge, event.getScreenX() + 10, event.getScreenY() + 10);
                    FadeTransition fadeIn = new FadeTransition(Duration.millis(250), tooltipLabel);
                    fadeIn.setFromValue(0.0);
                    fadeIn.setToValue(1.0);
                    fadeIn.play();
                });

                badge.setOnMouseExited(event -> {
                    FadeTransition fadeOut = new FadeTransition(Duration.millis(200), tooltipLabel);
                    fadeOut.setFromValue(tooltipLabel.getOpacity());
                    fadeOut.setToValue(0.0);
                    fadeOut.setOnFinished(e -> popup.hide());
                    fadeOut.play();
                });

                resonanceFlowPane.getChildren().add(badge);
            }
        }
    }
}
