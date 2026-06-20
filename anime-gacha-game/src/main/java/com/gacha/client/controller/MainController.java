package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.UIAnimationUtils;
import com.gacha.common.protocol.CardData;
import com.gacha.client.GachaAnimationEngine;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Interpolator;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Controller handles user actions from main_view.fxml and binds views to ClientModel.
 */
public class MainController {

    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Button disconnectBtn;
    @FXML private Label statusLabel;

    @FXML private TextArea chatArea;
    @FXML private TextField receiverInput;
    @FXML private TextField messageInput;
    @FXML private Button sendBtn;

    // Gems Profile & Debug Cheats
    @FXML private Label gemsLabel;
    @FXML private Button cheatBtn;
    @FXML private Button cheatAllCardsBtn;
    @FXML private Separator debugSeparator;
    @FXML private Label debugTitleLabel;

    // Pity Meter
    @FXML private Label pityLabel;
    @FXML private ProgressBar pityProgressBar;

    // Summon Gates Tab
    @FXML private FlowPane cardsFlowPane;
    @FXML private Button summonX1Btn;
    @FXML private Button summonX10Btn;
    @FXML private TabPane mainTabPane;
    @FXML private Tab collectionTab;
    @FXML private StackPane summonTabContainer;
    @FXML private VBox summonMainVBox;

    // Collection Tab
    @FXML private FlowPane collectionFlowPane;
    @FXML private ComboBox<String> rarityFilter;
    @FXML private ComboBox<String> pathFilter;
    @FXML private Button refreshCollectionBtn;

    // New Tabs
    @FXML private Tab dashboardTab;
    @FXML private Tab cardManagementTab;
    @FXML private Tab userManagementTab;
    @FXML private Tab importExportTab;

    // Nested Controller Injections
    @FXML private LeaderboardController leaderboardController;
    @FXML private LineupManagementController lineupController;
    @FXML private BattleController battleController;
    @FXML private DashboardController dashboardController;
    @FXML private CardManagementController cardManagementController;
    @FXML private UserManagementController userManagementController;
    @FXML private ImportExportController importExportController;

    private ClientModel model;
    private CollectionController collectionController;

    // Toggle this boolean to hide or show Cheat HUD components in the production build
    private static final boolean DEV_MODE = true;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();
        
        // Setup sub-controller for Collections tab delegation
        collectionController = new CollectionController(collectionFlowPane, rarityFilter, pathFilter);

        // Populate Rarity Filters
        rarityFilter.setItems(FXCollections.observableArrayList("ALL", "COMMON", "RARE", "EPIC", "LEGENDARY"));
        rarityFilter.setValue("ALL");

        // Populate Path Filters
        pathFilter.setItems(FXCollections.observableArrayList("ALL", "BAO_HO", "TRU_PHU", "HUY_DIET", "HOA_HOP"));
        pathFilter.setValue("ALL");

        // Toggle Debug Mode Panel visibility
        cheatBtn.setVisible(DEV_MODE);
        cheatAllCardsBtn.setVisible(DEV_MODE);
        debugSeparator.setVisible(DEV_MODE);
        debugTitleLabel.setVisible(DEV_MODE);

        // ═══ Sci-Fi Star Rail UI Effects ═══
        UIAnimationUtils.applyStarRailHoverEffect(disconnectBtn);
        UIAnimationUtils.applyStarRailHoverEffect(sendBtn);
        UIAnimationUtils.applyStarRailHoverEffect(summonX1Btn);
        UIAnimationUtils.applyStarRailHoverEffect(summonX10Btn);
        UIAnimationUtils.applyStarRailHoverEffect(refreshCollectionBtn);
        UIAnimationUtils.applyStarRailHoverEffect(cheatBtn);
        UIAnimationUtils.applyStarRailHoverEffect(cheatAllCardsBtn);

        UIAnimationUtils.applyTabTransitionEffect(mainTabPane);

        // Double click gemsLabel to view own profile showcase
        gemsLabel.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2 && model.connectedProperty().get()) {
                String self = model.usernameProperty().get();
                if (self != null && !self.trim().isEmpty()) {
                    model.requestProfile(self);
                }
            }
        });

        // Setup Bindings & Listeners with ClientModel
        statusLabel.textProperty().bind(model.statusProperty());
        statusLabel.styleProperty().bind(model.statusStyleProperty());
        usernameLabel.textProperty().bind(model.usernameProperty());
        roleLabel.textProperty().bind(model.roleProperty());

        model.gemsProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> updateGemsUI(newVal.intValue()));
        });

        model.pityProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> updatePityUI(newVal.intValue()));
        });

        model.connectedProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                disconnectBtn.setDisable(!newVal);
                sendBtn.setDisable(!newVal);
                summonX1Btn.setDisable(!newVal);
                summonX10Btn.setDisable(!newVal);
                refreshCollectionBtn.setDisable(!newVal);
                cheatBtn.setDisable(!newVal);
                cheatAllCardsBtn.setDisable(!newVal);
                if (!newVal) {
                    cheatAllCardsBtn.setText("🎴 DEBUG: Sở hữu tất cả nhân vật");
                    updatePityUI(0);
                    gemsLabel.setText("Gems: -- 💎");
                    cardsFlowPane.getChildren().clear();
                }
            });
        });

        // Hide admin tabs if role is not ADMIN
        Platform.runLater(() -> {
            if (!"ADMIN".equals(model.roleProperty().get())) {
                mainTabPane.getTabs().remove(cardManagementTab);
                mainTabPane.getTabs().remove(userManagementTab);
                mainTabPane.getTabs().remove(importExportTab);
            }
        });

        model.getChatLogs().addListener((javafx.collections.ListChangeListener<String>) c -> {
            Platform.runLater(() -> {
                while (c.next()) {
                    if (c.wasAdded()) {
                        for (String line : c.getAddedSubList()) {
                            chatArea.appendText(line);
                            
                            // Check if all cards cheat has completed to reset button state
                            if (line.contains("CHEAT: Đã nhận")) {
                                cheatAllCardsBtn.setDisable(false);
                                cheatAllCardsBtn.setText("🎴 DEBUG: Sở hữu tất cả nhân vật");
                                if (mainTabPane != null && collectionTab != null) {
                                    mainTabPane.getSelectionModel().select(collectionTab);
                                }
                            }
                        }
                    }
                }
            });
        });

        model.summonResultProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    playSummonAnimation(newVal.cards, newVal.cardMetas, newVal.remainingGems, newVal.totalRefunded, newVal.newPity);
                    model.summonResultProperty().set(null); // Reset trigger
                });
            }
        });

        model.profileDataProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    showProfilePopup(newVal);
                    model.profileDataProperty().set(null); // Reset trigger
                });
            }
        });

        model.errorMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty() && newVal.contains("Summon")) {
                Platform.runLater(() -> {
                    logSystem(newVal);
                    summonX1Btn.setDisable(false);
                    summonX10Btn.setDisable(false);
                    resetSummonGatePlaceholder();
                    model.errorMessageProperty().set(""); // Reset trigger
                });
            }
        });

        // Initialize state fields
        if (model.connectedProperty().get()) {
            disconnectBtn.setDisable(false);
            sendBtn.setDisable(false);
            summonX1Btn.setDisable(false);
            summonX10Btn.setDisable(false);
            refreshCollectionBtn.setDisable(false);
            cheatBtn.setDisable(false);
            cheatAllCardsBtn.setDisable(false);
            updateGemsUI(model.gemsProperty().get());
            updatePityUI(model.pityProperty().get());
        }

        logSystem("Welcome to Gacha Client. Authenticated successfully!");
    }

    @FXML
    private void handleDisconnect() {
        model.disconnect();
        Platform.runLater(() -> {
            try {
                javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/com/gacha/client/login_view.fxml"));
                javafx.scene.Parent root = loader.load();
                javafx.scene.Scene scene = new javafx.scene.Scene(root);
                scene.getStylesheets().add(getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm());

                Stage stage = (Stage) mainTabPane.getScene().getWindow();
                stage.setTitle("Anime Gacha Realm — Đăng nhập");
                stage.setScene(scene);
                stage.setMaximized(false);
                stage.setWidth(500);
                stage.setHeight(650);
            } catch (Exception e) {
                System.err.println("Lỗi chuyển về giao diện đăng nhập: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    @FXML
    private void handleSendMessage() {
        String content = messageInput.getText();
        if (content == null || content.trim().isEmpty()) {
            return;
        }

        if (content.trim().startsWith("/profile ")) {
            String target = content.trim().substring(9).trim();
            if (!target.isEmpty()) {
                model.requestProfile(target);
            }
            messageInput.clear();
            return;
        }

        String receiver = receiverInput.getText().trim();
        model.sendMessage(content, receiver);
        messageInput.clear();
    }

    @FXML
    private void handleSummonX1() {
        triggerSummon(1);
    }

    @FXML
    private void handleSummonX10() {
        triggerSummon(10);
    }

    private void triggerSummon(int count) {
        summonX1Btn.setDisable(true);
        summonX10Btn.setDisable(true);
        cardsFlowPane.getChildren().clear();
        model.summon(count);
    }

    @FXML
    private void handleRefreshCollection() {
        model.refreshInventory();
    }

    @FXML
    private void handleRefreshLeaderboard() {
        model.refreshLeaderboard();
    }

    @FXML
    private void handleCheatAddGems() {
        model.addGemsCheat();
    }

    @FXML
    private void handleCheatAllCards() {
        cheatAllCardsBtn.setDisable(true);
        cheatAllCardsBtn.setText("⏳ Đang tải...");
        model.addAllCardsCheat();
    }

    private void playSummonAnimation(List<CardData> cards, List<Map<String, Object>> cardMetas, final int finalGems, final int totalRefunded, final int newPity) {
        summonX1Btn.setDisable(false);
        summonX10Btn.setDisable(false);

        int initialGemsBeforeRefund = finalGems - totalRefunded;
        final int[] currentHudGems = { initialGemsBeforeRefund };
        updateGemsUI(initialGemsBeforeRefund);

        if (summonMainVBox != null) {
            summonMainVBox.setVisible(false);
        }

        StackPane animationOverlay = new StackPane();
        animationOverlay.setStyle("-fx-background-color: rgba(5, 6, 12, 0.96);");
        if (summonTabContainer != null) {
            summonTabContainer.getChildren().add(animationOverlay);
        }

        StackPane animationStage = new StackPane();
        animationOverlay.getChildren().add(animationStage);

        Button skipBtn = new Button("BỎ QUA");
        skipBtn.getStyleClass().add("btn-secondary");
        skipBtn.setStyle("-fx-background-color: rgba(255, 255, 255, 0.06); -fx-text-fill: rgba(255,255,255,0.7); -fx-border-color: rgba(255, 196, 37, 0.3); -fx-border-width: 1px; -fx-background-radius: 3px; -fx-border-radius: 3px; -fx-font-weight: bold; -fx-padding: 6 18; -fx-font-size: 13px;");
        StackPane.setAlignment(skipBtn, Pos.TOP_RIGHT);
        StackPane.setMargin(skipBtn, new javafx.geometry.Insets(20, 20, 0, 0));

        final int[] currentIndex = {0};
        final boolean[] isSkipped = {false};

        skipBtn.setOnAction(e -> {
            isSkipped[0] = true;
            if (summonTabContainer != null) {
                summonTabContainer.getChildren().remove(animationOverlay);
            }
            if (summonMainVBox != null) {
                summonMainVBox.setVisible(true);
            }
            
            Platform.runLater(() -> updateGemsUI(finalGems));
            renderSummonedCards(cards);
            
            if (mainTabPane != null && collectionTab != null) {
                mainTabPane.getSelectionModel().select(collectionTab);
            }
        });
        animationOverlay.getChildren().add(skipBtn);

        Runnable playNextCard = new Runnable() {
            @Override
            public void run() {
                if (isSkipped[0]) return;
                if (currentIndex[0] < cards.size()) {
                    CardData currentCard = cards.get(currentIndex[0]);
                    boolean skipTicket = (currentIndex[0] > 0);

                    boolean isRefund = false;
                    if (currentIndex[0] < cardMetas.size()) {
                        Map<String, Object> meta = cardMetas.get(currentIndex[0]);
                        if (meta != null && Boolean.TRUE.equals(meta.get("isMaxEidolonRefund"))) {
                            isRefund = true;
                        }
                    }
                    final boolean finalIsRefund = isRefund;

                    GachaAnimationEngine.play(animationStage, currentCard, skipTicket, () -> {
                        if (isSkipped[0]) return;
                        
                        if (finalIsRefund) {
                            showRefundTextAnimation(animationStage);
                            currentHudGems[0] += 100;
                            Platform.runLater(() -> updateGemsUI(currentHudGems[0]));
                        }

                        if (currentIndex[0] + 1 < cards.size()) {
                            Button nextBtn = new Button("TIẾP THEO");
                            nextBtn.getStyleClass().add("btn-primary");
                            nextBtn.setStyle("-fx-background-color: linear-gradient(to bottom, rgba(255,196,37,0.9), rgba(228,170,20,0.95)); -fx-text-fill: #0a0b14; -fx-border-color: rgba(255,255,255,0.3); -fx-border-width: 1px; -fx-background-radius: 3px; -fx-border-radius: 3px; -fx-font-weight: bold; -fx-padding: 8 20; -fx-font-size: 14px;");
                            StackPane.setAlignment(nextBtn, Pos.BOTTOM_CENTER);
                            StackPane.setMargin(nextBtn, new javafx.geometry.Insets(0, 0, 45, 0));
                            
                            nextBtn.setOnAction(evt -> {
                                animationStage.getChildren().clear();
                                currentIndex[0]++;
                                run();
                            });
                            animationStage.getChildren().add(nextBtn);
                        } else {
                            Button confirmBtn = new Button("XÁC NHẬN");
                            confirmBtn.getStyleClass().add("btn-primary");
                            confirmBtn.setStyle("-fx-background-color: linear-gradient(to bottom, rgba(255,196,37,0.9), rgba(228,170,20,0.95)); -fx-text-fill: #0a0b14; -fx-border-color: rgba(255,255,255,0.3); -fx-border-width: 1.5px; -fx-background-radius: 3px; -fx-border-radius: 3px; -fx-font-weight: bold; -fx-font-size: 16px; -fx-padding: 10 30;");
                            StackPane.setAlignment(confirmBtn, Pos.BOTTOM_CENTER);
                            StackPane.setMargin(confirmBtn, new javafx.geometry.Insets(0, 0, 45, 0));
                            
                            confirmBtn.setOnAction(evt -> {
                                if (summonTabContainer != null) {
                                    summonTabContainer.getChildren().remove(animationOverlay);
                                }
                                if (summonMainVBox != null) {
                                    summonMainVBox.setVisible(true);
                                }
                                
                                Platform.runLater(() -> updateGemsUI(finalGems));
                                renderSummonedCards(cards);
                                
                                if (mainTabPane != null && collectionTab != null) {
                                    mainTabPane.getSelectionModel().select(collectionTab);
                                }
                            });
                            animationStage.getChildren().add(confirmBtn);
                        }
                    });
                }
            }
        };

        playNextCard.run();
    }

    private void renderSummonedCards(List<CardData> cards) {
        cardsFlowPane.getChildren().clear();

        for (int i = 0; i < cards.size(); i++) {
            CardData card = cards.get(i);
            
            StackPane cardNode = new StackPane();
            cardNode.setPrefSize(180, 260);
            cardNode.getStyleClass().add("gacha-card-mock");
            
            VBox contentBox = new VBox();
            contentBox.setAlignment(Pos.CENTER);
            contentBox.setSpacing(10);
            
            ImageView cardBackImage = new ImageView();
            boolean backLoaded = false;
            try {
                String backPath = "/com/gacha/client/images/card_back.png";
                java.net.URL backUrl = getClass().getResource(backPath);
                if (backUrl != null) {
                    Image img = new Image(backUrl.toExternalForm());
                    cardBackImage.setImage(img);
                    cardBackImage.setFitWidth(170);
                    cardBackImage.setFitHeight(250);
                    cardBackImage.setPreserveRatio(true);
                    contentBox.getChildren().add(cardBackImage);
                    backLoaded = true;
                }
            } catch (Exception ignored) {}

            if (!backLoaded) {
                Label backLabel = new Label("REVEALING...");
                backLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: rgba(255,255,255,0.6);");
                contentBox.getChildren().add(backLabel);
            }
            cardNode.getChildren().add(contentBox);

            cardsFlowPane.getChildren().add(cardNode);

            final int index = i;
            PauseTransition staggerDelay = new PauseTransition(Duration.millis(index * 200));
            staggerDelay.setOnFinished(e -> animateSingleCard(cardNode, card.getCardId(), card.getName(), card.getRarity()));
            staggerDelay.play();
        }
    }

    private void animateSingleCard(StackPane cardNode, String cardId, String cardName, String rarity) {
        ScaleTransition scale = new ScaleTransition(Duration.millis(400), cardNode);
        scale.setFromX(1.0); scale.setFromY(1.0);
        scale.setToX(1.06); scale.setToY(1.06);
        scale.setAutoReverse(true);
        scale.setCycleCount(2);

        RotateTransition rot1 = new RotateTransition(Duration.millis(200), cardNode);
        rot1.setAxis(Rotate.Y_AXIS);
        rot1.setFromAngle(0);
        rot1.setToAngle(90);

        RotateTransition rot2 = new RotateTransition(Duration.millis(200), cardNode);
        rot2.setAxis(Rotate.Y_AXIS);
        rot2.setFromAngle(270);
        rot2.setToAngle(360);
        
        rot1.setOnFinished(event -> {
            ImageView frontImage = new ImageView();
            boolean frontLoaded = false;
            try {
                String imgPath = CardData.getImagePath(cardId);
                java.net.URL imgUrl = getClass().getResource(imgPath);
                if (imgUrl == null && imgPath != null && imgPath.startsWith("/")) {
                    imgUrl = Thread.currentThread().getContextClassLoader().getResource(imgPath.substring(1));
                }
                if (imgUrl != null) {
                    Image img = new Image(imgUrl.toExternalForm());
                    frontImage.setImage(img);
                    frontImage.setFitWidth(180);
                    frontImage.setFitHeight(260);
                    frontImage.setPreserveRatio(false);
                    
                    javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(180, 260);
                    clip.setArcWidth(24);
                    clip.setArcHeight(24);
                    frontImage.setClip(clip);
                    
                    cardNode.getChildren().clear();
                    cardNode.getChildren().add(frontImage);
                    frontLoaded = true;
                }
            } catch (Exception ignored) {}

            if (!frontLoaded) {
                VBox content = new VBox();
                content.setAlignment(Pos.CENTER);
                content.setSpacing(10);
                
                Label rarityLabel = new Label(rarity);
                rarityLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #FFC425;");

                Label nameLabel = new Label(cardName);
                nameLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: rgba(255,255,255,0.9); -fx-alignment: center;");
                nameLabel.setWrapText(true);

                content.getChildren().addAll(rarityLabel, nameLabel);
                cardNode.getChildren().clear();
                cardNode.getChildren().add(content);
            }
            
            cardNode.getStyleClass().removeAll("card-legendary", "card-epic", "card-rare", "card-common");
            switch (rarity) {
                case "LEGENDARY":
                    cardNode.getStyleClass().add("card-legendary");
                    break;
                case "EPIC":
                    cardNode.getStyleClass().add("card-epic");
                    break;
                case "RARE":
                    cardNode.getStyleClass().add("card-rare");
                    break;
                default:
                    cardNode.getStyleClass().add("card-common");
                    break;
            }

            rot2.play();
        });

        scale.play();
        rot1.play();
    }

    private int lastPityValue = 0;
    private int lastGemsValue = 0;

    private void updatePityUI(int count) {
        UIAnimationUtils.animateNumberTicker(pityLabel, lastPityValue, count, "Pity Progress: ", "/80");
        lastPityValue = count;
        pityProgressBar.setProgress((double) count / 80.0);
    }

    private void updateGemsUI(int gems) {
        UIAnimationUtils.animateNumberTicker(gemsLabel, lastGemsValue, gems, "Gems: ", " 💎");
        lastGemsValue = gems;
    }

    private void showRefundTextAnimation(StackPane parent) {
        Label refundLabel = new Label("TINH HỒN ĐÃ ĐẦY! Hoàn lại +100 Ngọc");
        refundLabel.setStyle(
            "-fx-font-family: 'Outfit', 'Inter', 'Arial Black', sans-serif; " +
            "-fx-font-size: 20px; " +
            "-fx-font-weight: 900; " +
            "-fx-text-fill: #FFC425; " +
            "-fx-alignment: center;"
        );
        
        DropShadow shadow = new DropShadow();
        shadow.setColor(Color.BLACK);
        shadow.setRadius(6);
        shadow.setOffsetX(3);
        shadow.setOffsetY(3);
        refundLabel.setEffect(shadow);
        
        parent.getChildren().add(refundLabel);
        
        refundLabel.setTranslateY(85);
        refundLabel.setOpacity(0.0);
        
        TranslateTransition translate = new TranslateTransition(Duration.millis(1600), refundLabel);
        translate.setFromY(85);
        translate.setToY(-45);
        translate.setInterpolator(Interpolator.EASE_OUT);
        
        FadeTransition fadeIn = new FadeTransition(Duration.millis(200), refundLabel);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        
        FadeTransition fadeOut = new FadeTransition(Duration.millis(800), refundLabel);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setDelay(Duration.millis(800));
        
        ParallelTransition anim = new ParallelTransition(translate, new SequentialTransition(fadeIn, fadeOut));
        anim.setOnFinished(e -> parent.getChildren().remove(refundLabel));
        anim.play();
    }

    private void resetSummonGatePlaceholder() {
        cardsFlowPane.getChildren().clear();
        StackPane placeholder = new StackPane();
        placeholder.setPrefSize(200, 280);
        placeholder.getStyleClass().add("gacha-card-mock");
        
        VBox box = new VBox();
        box.setAlignment(Pos.CENTER);
        box.setSpacing(10);
        
        Label title = new Label("GATE READY");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #FFC425;");
        
        Label sub = new Label("Roll x1 or x10 below");
        sub.setStyle("-fx-text-fill: rgba(255,255,255,0.4); -fx-font-size: 11px;");
        
        box.getChildren().addAll(title, sub);
        placeholder.getChildren().add(box);
        
        cardsFlowPane.getChildren().add(placeholder);
    }

    private void logSystem(String message) {
        chatArea.appendText("[SYSTEM]: " + message + "\n");
    }

    public void cleanup() {
        if (battleController != null) {
            battleController.cleanup();
        }
    }

    private void showProfilePopup(Map<String, Object> data) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/com/gacha/client/profile_view.fxml"));
            javafx.scene.Parent root = loader.load();
            
            ProfileController controller = loader.getController();
            controller.setProfileData(data);
            
            Stage stage = new Stage();
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.initStyle(javafx.stage.StageStyle.UNDECORATED);
            
            javafx.scene.Scene scene = new javafx.scene.Scene(root);
            scene.setFill(Color.TRANSPARENT);
            stage.setScene(scene);
            stage.show();
        } catch (Exception e) {
            System.err.println("[MainController] Error displaying profile popup: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
