package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.component.CardView;
import com.gacha.common.protocol.CardData;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.*;

/**
 * BattleController manages the dungeon battle screen,
 * rendering current combat team lineup, animating the progress of
 * dungeon runs stage by stage, and updating player currencies from server model.
 */
public class BattleController {

    @FXML private StackPane slot1;
    @FXML private StackPane slot2;
    @FXML private StackPane slot3;
    @FXML private StackPane slot4;

    @FXML private Label lineupPowerLabel;
    @FXML private Label statusLabel;
    @FXML private Label rewardLabel;

    @FXML private Label wave1Status;
    @FXML private Label wave2Status;
    @FXML private Label wave3Status;

    @FXML private TextArea battleLogArea;
    @FXML private ProgressBar battleProgressBar;
    @FXML private Button startBattleBtn;

    private ClientModel model;

    private final String[] selectedSlots = new String[4];
    private final StackPane[] slotPanes = new StackPane[4];
    private final Map<String, CardData> cardLookup = new HashMap<>();

    private List<String> currentBattleLogs = new ArrayList<>();
    private int currentLogIndex = 0;
    private Timeline logTimeline;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();

        slotPanes[0] = slot1;
        slotPanes[1] = slot2;
        slotPanes[2] = slot3;
        slotPanes[3] = slot4;

        setupActions();

        // Setup reactive listeners to ClientModel
        model.getLineupSlots().addListener((javafx.collections.ListChangeListener<String>) c -> {
            Platform.runLater(this::refreshLineupData);
        });
        model.getCollection().addListener((javafx.collections.ListChangeListener<CardData>) c -> {
            Platform.runLater(this::refreshLineupData);
        });

        model.battleResultProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    this.currentBattleLogs = newVal.battleLogs;
                    animateBattleLogs(newVal.gameResult, newVal.reachedWave, newVal.goldReward, newVal.gemsReward);
                    model.battleResultProperty().set(null); // Reset trigger
                });
            }
        });

        model.errorMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty() && newVal.contains("Battle")) {
                Platform.runLater(() -> {
                    startBattleBtn.setDisable(false);
                    battleLogArea.setText("Lỗi từ server: " + newVal);
                    statusLabel.setText("Lỗi!");
                });
            }
        });

        model.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                startBattleBtn.setDisable(!newVal);
                if (!newVal) {
                    statusLabel.setText("Mất kết nối.");
                } else {
                    statusLabel.setText("Đội hình đã sẵn sàng.");
                }
            });
        });

        // Initialize state variables from model immediately
        refreshLineupData();
        startBattleBtn.setDisable(!model.connectedProperty().get());
        statusLabel.setText(model.connectedProperty().get() ? "Đội hình đã sẵn sàng." : "Chưa kết nối.");
    }

    private void setupActions() {
        startBattleBtn.setOnAction(event -> {
            startBattleBtn.setDisable(true);
            battleLogArea.clear();
            battleProgressBar.setProgress(0.0);
            
            wave1Status.setText("Đang chờ... ⚪");
            wave2Status.setText("Đang chờ... ⚪");
            wave3Status.setText("Đang chờ... ⚪");
            
            statusLabel.setText("Đang chuẩn bị vào trận...");

            if (logTimeline != null) {
                logTimeline.stop();
            }

            model.startBattle();
        });
    }

    private void refreshLineupData() {
        this.cardLookup.clear();
        for (CardData cd : model.getCollection()) {
            this.cardLookup.put(cd.getCardId(), cd);
        }
        for (int i = 0; i < 4; i++) {
            selectedSlots[i] = model.getLineupSlots().get(i);
        }
        updateLineupUI();
    }

    private void updateLineupUI() {
        int totalAtk = 0;
        int totalDef = 0;
        int totalHp = 0;

        for (int i = 0; i < 4; i++) {
            slotPanes[i].getChildren().clear();
            String cardId = selectedSlots[i];

            if (cardId == null) {
                VBox placeholder = new VBox();
                placeholder.setAlignment(Pos.CENTER);
                placeholder.setStyle("-fx-background-color: rgba(255, 255, 255, 0.4); -fx-background-radius: 8px; " +
                        "-fx-border-color: #8e8e93; -fx-border-width: 1.5px; -fx-border-radius: 8px; -fx-border-style: dashed;");
                
                Label label = new Label("Trống");
                label.setStyle("-fx-font-size: 10px; -fx-text-fill: #8e8e93;");
                placeholder.getChildren().add(label);
                slotPanes[i].getChildren().add(placeholder);
            } else {
                CardData card = cardLookup.get(cardId);
                if (card != null) {
                    CardView cardView = new CardView(70, 95);
                    cardView.setCardData(card);
                    slotPanes[i].getChildren().add(cardView);
                    
                    totalAtk += card.getAtk();
                    totalDef += card.getDef();
                    totalHp += card.getHp();
                }
            }
        }

        int finalPower = totalAtk * 2 + totalDef * 3 + totalHp;
        lineupPowerLabel.setText("Lực chiến đội hình: " + finalPower);
    }

    private void animateBattleLogs(String result, int reachedWave, int goldReward, int gemsReward) {
        currentLogIndex = 0;
        battleProgressBar.setProgress(0.1);
        
        logTimeline = new Timeline(new KeyFrame(Duration.millis(120), event -> {
            if (currentLogIndex < currentBattleLogs.size()) {
                String line = currentBattleLogs.get(currentLogIndex);
                battleLogArea.appendText(line + "\n");
                
                // Auto scroll to bottom
                battleLogArea.setScrollTop(Double.MAX_VALUE);
                
                // Update wave statuses based on logs content
                if (line.contains("BẮT ĐẦU MỨC 1")) {
                    wave1Status.setText("Đang đánh... ⚔️");
                    wave1Status.setStyle("-fx-text-fill: #ff9500;");
                    battleProgressBar.setProgress(0.2);
                } else if (line.contains("Mức 1 HOÀN THÀNH")) {
                    wave1Status.setText("Hoàn thành! ✅");
                    wave1Status.setStyle("-fx-text-fill: #34c759;");
                    battleProgressBar.setProgress(0.4);
                } else if (line.contains("BẮT ĐẦU MỨC 2")) {
                    wave2Status.setText("Đang đánh... ⚔️");
                    wave2Status.setStyle("-fx-text-fill: #ff9500;");
                } else if (line.contains("Mức 2 HOÀN THÀNH")) {
                    wave2Status.setText("Hoàn thành! ✅");
                    wave2Status.setStyle("-fx-text-fill: #34c759;");
                    battleProgressBar.setProgress(0.7);
                } else if (line.contains("BẮT ĐẦU MỨC 3")) {
                    wave3Status.setText("Đang đánh... ⚔️");
                    wave3Status.setStyle("-fx-text-fill: #ff9500;");
                } else if (line.contains("Mức 3 HOÀN THÀNH")) {
                    wave3Status.setText("Hoàn thành! ✅");
                    wave3Status.setStyle("-fx-text-fill: #34c759;");
                }
                
                // Update fail wave statuses
                if (line.contains("bị tiêu diệt hoàn toàn ở Mức")) {
                    if (line.contains("Mức 1")) {
                        wave1Status.setText("Thất bại! ❌");
                        wave1Status.setStyle("-fx-text-fill: #ff2d55;");
                    } else if (line.contains("Mức 2")) {
                        wave2Status.setText("Thất bại! ❌");
                        wave2Status.setStyle("-fx-text-fill: #ff2d55;");
                    } else if (line.contains("Mức 3")) {
                        wave3Status.setText("Thất bại! ❌");
                        wave3Status.setStyle("-fx-text-fill: #ff2d55;");
                    }
                }

                currentLogIndex++;
            } else {
                // Animation finished!
                logTimeline.stop();
                battleProgressBar.setProgress(1.0);
                startBattleBtn.setDisable(false);

                // Print summary reward log
                battleLogArea.appendText("\n=========================================\n");
                if ("WIN".equals(result)) {
                    battleLogArea.appendText("🎉 CHIẾN THẮNG HOÀN TOÀN DỰ ÁN! 🎉\n");
                    battleLogArea.appendText("🏆 Tiêu diệt thành công Boss tối cao ở Mức 3!\n");
                    battleLogArea.appendText("🎁 Nhận thưởng:\n");
                    battleLogArea.appendText("   + " + goldReward + " Vàng (currency)\n");
                    battleLogArea.appendText("   + " + gemsReward + " Ngọc (gems)\n");
                    statusLabel.setText("CHIẾN THẮNG!");
                    statusLabel.setStyle("-fx-text-fill: #34c759; -fx-font-weight: bold;");
                } else {
                    battleLogArea.appendText("💀 THẤT BẠI! Đội hình đã gục ngã.\n");
                    battleLogArea.appendText("📍 Dừng lại ở Mức " + reachedWave + "\n");
                    if (goldReward > 0) {
                        battleLogArea.appendText("🎁 Nhận thưởng an ủi:\n");
                        battleLogArea.appendText("   + " + goldReward + " Vàng (currency)\n");
                    } else {
                        battleLogArea.appendText("❌ Không nhận được phần thưởng.\n");
                    }
                    statusLabel.setText("THẤT BẠI ở Wave " + reachedWave);
                    statusLabel.setStyle("-fx-text-fill: #ff2d55; -fx-font-weight: bold;");
                }
                battleLogArea.appendText("=========================================\n");
                battleLogArea.setScrollTop(Double.MAX_VALUE);
            }
        }));
        logTimeline.setCycleCount(Timeline.INDEFINITE);
        logTimeline.play();
    }

    public void cleanup() {
        if (logTimeline != null) {
            logTimeline.stop();
        }
    }
}
