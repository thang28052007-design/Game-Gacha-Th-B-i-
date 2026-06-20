package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.UIAnimationUtils;
import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * CollectionController manages the player's card collection view,
 * rendering items, applying dual filters (Rarity + Path), and opening
 * detailed combat statistics pop-ups upon clicking a card.
 * It reactively updates when the ClientModel collection is updated.
 */
public class CollectionController {
    private final FlowPane collectionFlowPane;
    private final ComboBox<String> rarityFilter;
    private final ComboBox<String> pathFilter;
    private List<CardData> fullCollection = new ArrayList<>();
    private final ClientModel model;

    public CollectionController(FlowPane collectionFlowPane, ComboBox<String> rarityFilter, ComboBox<String> pathFilter) {
        this.collectionFlowPane = collectionFlowPane;
        this.rarityFilter = rarityFilter;
        this.pathFilter = pathFilter;

        this.model = ClientModel.getInstance();
        
        // Listen to changes in ClientModel's collection
        this.model.getCollection().addListener((javafx.collections.ListChangeListener<CardData>) c -> {
            updateCollection(this.model.getCollection());
        });

        // Trigger filter recalculations when filters change
        this.rarityFilter.setOnAction(event -> applyFilter());
        this.pathFilter.setOnAction(event -> applyFilter());
    }

    public void updateCollection(List<CardData> collection) {
        this.fullCollection = new ArrayList<>(collection);
        applyFilter();
    }

    private void applyFilter() {
        String selRarity = rarityFilter.getValue();
        String selPath = pathFilter.getValue();

        List<CardData> filtered = new ArrayList<>();
        for (CardData card : fullCollection) {
            boolean rarityMatch = (selRarity == null || "ALL".equalsIgnoreCase(selRarity) || selRarity.equalsIgnoreCase(card.getRarity()));
            boolean pathMatch = (selPath == null || "ALL".equalsIgnoreCase(selPath) || selPath.equalsIgnoreCase(card.getPath().name()));
            
            if (rarityMatch && pathMatch) {
                filtered.add(card);
            }
        }
        renderCollection(filtered);
    }

    private void renderCollection(List<CardData> collection) {
        collectionFlowPane.getChildren().clear();

        // Sort collection: high rarity weight first, then alphabetical name
        collection.sort((c1, c2) -> {
            int w1 = getRarityWeight(c1.getRarity());
            int w2 = getRarityWeight(c2.getRarity());
            if (w2 != w1) {
                return Integer.compare(w2, w1);
            }
            return c1.getName().compareTo(c2.getName());
        });

        for (CardData card : collection) {
            AnchorPane cardAnchor = new AnchorPane();
            cardAnchor.setPrefSize(130, 190);
            cardAnchor.setCursor(javafx.scene.Cursor.HAND);
            
            // Interactive double click/click details popup
            cardAnchor.setOnMouseClicked(event -> showCardDetailsPopup(card));

            // Card panel frame
            StackPane cardBody = new StackPane();
            cardBody.setPrefSize(130, 190);
            cardBody.getStyleClass().addAll("gacha-card-mock", getRarityStyleClass(card.getRarity()));
            
            VBox box = new VBox();
            box.setAlignment(Pos.CENTER);
            box.setSpacing(8);
            box.setPadding(new Insets(10));

            ImageView cardImage = new ImageView();
            boolean imageLoaded = false;
            try {
                String imgPath = card.getImagePath();
                java.net.URL imgUrl = getClass().getResource(imgPath);
                if (imgUrl == null && imgPath != null && imgPath.startsWith("/")) {
                    imgUrl = Thread.currentThread().getContextClassLoader().getResource(imgPath.substring(1));
                }
                if (imgUrl != null) {
                    Image img = new Image(imgUrl.toExternalForm());
                    cardImage.setImage(img);
                    cardImage.setFitWidth(130);
                    cardImage.setFitHeight(190);
                    cardImage.setPreserveRatio(false);
                    
                    // Set rounded corner clip to match card border radius
                    javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle(130, 190);
                    clip.setArcWidth(24);
                    clip.setArcHeight(24);
                    cardImage.setClip(clip);
                    
                    cardBody.getChildren().add(cardImage);
                    imageLoaded = true;
                }
            } catch (Exception ignored) {}

            if (!imageLoaded) {
                Label rarityLbl = new Label(card.getRarity());
                rarityLbl.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #FFC425;");
                
                Label nameLbl = new Label(card.getName());
                nameLbl.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: rgba(255,255,255,0.9); -fx-alignment: center;");
                nameLbl.setWrapText(true);

                box.getChildren().addAll(rarityLbl, nameLbl);
                cardBody.getChildren().add(box);
            }

            // Eidolon (Tinh Hồn) level representation
            int quantity = card.getQuantity();
            int eidolonLevel = Math.min(6, quantity - 1);
            String badgeText = "E" + eidolonLevel + " (x" + quantity + ")";
            if (eidolonLevel == 6) {
                badgeText = "E6 (MAX)";
            }
            Label badge = new Label(badgeText);
            badge.getStyleClass().add("quantity-badge");
            
            cardAnchor.getChildren().addAll(cardBody, badge);
            
            AnchorPane.setTopAnchor(badge, -5.0);
            AnchorPane.setRightAnchor(badge, -5.0);
            AnchorPane.setTopAnchor(cardBody, 0.0);
            AnchorPane.setLeftAnchor(cardBody, 0.0);

            collectionFlowPane.getChildren().add(cardAnchor);
        }
    }

    private void showCardDetailsPopup(CardData card) {
        // Create custom modal stage
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.APPLICATION_MODAL);
        popupStage.initStyle(StageStyle.UNDECORATED); // clean borderless anime-feel window

        VBox layout = new VBox(15);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(24));
        layout.setStyle("-fx-background-color: rgba(15, 17, 30, 0.96); -fx-border-color: rgba(255, 196, 37, 0.3); -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px; -fx-effect: dropshadow(three-pass-box, rgba(255, 196, 37, 0.15), 20, 0, 0, 0);");
        layout.setPrefWidth(380);

        // Header Title
        Label titleLabel = new Label(card.getName());
        titleLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #FFC425; -fx-effect: dropshadow(three-pass-box, rgba(255, 196, 37, 0.4), 8, 0, 0, 0);");

        HBox badges = new HBox(10);
        badges.setAlignment(Pos.CENTER);

        Label rarityBadge = new Label(card.getRarity());
        rarityBadge.setStyle("-fx-background-color: rgba(214, 17, 25, 0.8); -fx-text-fill: white; -fx-padding: 3px 10px; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 2px; -fx-border-color: rgba(255, 46, 58, 0.4); -fx-border-width: 1px; -fx-border-radius: 2px;");

        Label pathBadge = new Label("SYSTEM: " + card.getPath().name());
        pathBadge.setStyle("-fx-background-color: rgba(255, 196, 37, 0.2); -fx-text-fill: #FFC425; -fx-padding: 3px 10px; -fx-font-size: 11px; -fx-font-weight: bold; -fx-background-radius: 2px; -fx-border-color: rgba(255, 196, 37, 0.4); -fx-border-width: 1px; -fx-border-radius: 2px;");
        badges.getChildren().addAll(rarityBadge, pathBadge);

        // Stats Meters VBox
        VBox statsBox = new VBox(8);
        statsBox.setAlignment(Pos.CENTER_LEFT);
        statsBox.setStyle("-fx-padding: 12px; -fx-background-color: rgba(255, 255, 255, 0.04); -fx-border-color: rgba(255, 255, 255, 0.1); -fx-border-width: 1px; -fx-border-radius: 3px; -fx-background-radius: 3px;");

        // Stat 1: ATK (Red progress bar, capped at 500)
        Label atkLabel = new Label("ATK: " + card.getAtk() + " / 500");
        atkLabel.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.8); -fx-font-weight: bold; -fx-font-size: 12px;");
        ProgressBar atkBar = new ProgressBar((double) card.getAtk() / 500.0);
        atkBar.setMaxWidth(Double.MAX_VALUE);
        atkBar.setStyle("-fx-accent: #D61119;");

        // Stat 2: DEF (Cyan progress bar, capped at 500)
        Label defLabel = new Label("DEF: " + card.getDef() + " / 500");
        defLabel.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.8); -fx-font-weight: bold; -fx-font-size: 12px;");
        ProgressBar defBar = new ProgressBar((double) card.getDef() / 500.0);
        defBar.setMaxWidth(Double.MAX_VALUE);
        defBar.setStyle("-fx-accent: #00d4ff;");

        // Stat 3: HP (Yellow progress bar, capped at 1200)
        Label hpLabel = new Label("HP: " + card.getHp() + " / 1200");
        hpLabel.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.8); -fx-font-weight: bold; -fx-font-size: 12px;");
        ProgressBar hpBar = new ProgressBar((double) card.getHp() / 1200.0);
        hpBar.setMaxWidth(Double.MAX_VALUE);
        hpBar.setStyle("-fx-accent: #FFC425;");

        statsBox.getChildren().addAll(atkLabel, atkBar, defLabel, defBar, hpLabel, hpBar);

        // Special Ability Row
        HBox abilityBox = new HBox(5);
        abilityBox.setAlignment(Pos.CENTER);
        if (card.getSpecialAbility() != SpecialAbility.NONE) {
            Label abilityTag = new Label();
            if (card.getSpecialAbility() == SpecialAbility.HEAL) {
                abilityTag.setText("🌟 HỒI MÁU (HEAL)");
                abilityTag.setStyle("-fx-background-color: rgba(52, 199, 89, 0.75); -fx-text-fill: white; -fx-padding: 4px 12px; -fx-font-weight: bold; -fx-background-radius: 2px; -fx-border-color: rgba(52, 199, 89, 0.4); -fx-border-width: 1px; -fx-border-radius: 2px;");
            } else {
                abilityTag.setText("⚡ TĂNG SỨC MẠNH (BUFF)");
                abilityTag.setStyle("-fx-background-color: rgba(124, 58, 237, 0.75); -fx-text-fill: white; -fx-padding: 4px 12px; -fx-font-weight: bold; -fx-background-radius: 2px; -fx-border-color: rgba(124, 58, 237, 0.4); -fx-border-width: 1px; -fx-border-radius: 2px;");
            }
            abilityBox.getChildren().add(abilityTag);
        } else {
            Label abilityTag = new Label("Kỹ năng: Thường");
            abilityTag.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.4); -fx-font-size: 11px;");
            abilityBox.getChildren().add(abilityTag);
        }

        // Eidolon (Tinh Hồn) Section
        VBox eidolonSection = new VBox(5);
        eidolonSection.setAlignment(Pos.CENTER_LEFT);
        eidolonSection.setPadding(new Insets(10));
        eidolonSection.setStyle("-fx-background-color: rgba(255, 255, 255, 0.03); -fx-border-color: rgba(255, 196, 37, 0.15); -fx-border-width: 1px; -fx-border-radius: 4px; -fx-background-radius: 4px;");

        int currentEidolon = Math.min(6, card.getQuantity() - 1);
        
        Label eidolonTitle = new Label("TINH HỒN (EIDOLONS) - Cấp " + currentEidolon + "/6");
        eidolonTitle.setStyle("-fx-text-fill: #FFC425; -fx-font-weight: bold; -fx-font-size: 13px;");
        eidolonSection.getChildren().add(eidolonTitle);

        GridPane eidolonGrid = new GridPane();
        eidolonGrid.setHgap(15);
        eidolonGrid.setVgap(6);
        
        for (int i = 1; i <= 6; i++) {
            boolean isUnlocked = (i <= currentEidolon);
            Label eLabel = new Label("E" + i);
            eLabel.setStyle(isUnlocked ? 
                "-fx-background-color: rgba(255, 196, 37, 0.25); -fx-text-fill: #FFC425; -fx-padding: 3px 8px; -fx-font-weight: bold; -fx-font-size: 10px; -fx-background-radius: 2px; -fx-border-color: #FFC425; -fx-border-width: 1px; -fx-border-radius: 2px;" :
                "-fx-background-color: rgba(255, 255, 255, 0.05); -fx-text-fill: rgba(255, 255, 255, 0.3); -fx-padding: 3px 8px; -fx-font-weight: normal; -fx-font-size: 10px; -fx-background-radius: 2px; -fx-border-color: rgba(255, 255, 255, 0.1); -fx-border-width: 1px; -fx-border-radius: 2px;"
            );
            
            Label eDesc = new Label();
            if (isUnlocked) {
                eDesc.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.9); -fx-font-size: 11px; -fx-font-weight: bold;");
                switch(i) {
                    case 1: eDesc.setText("E1: Tăng 10% ATK"); break;
                    case 2: eDesc.setText("E2: Tăng 10% HP"); break;
                    case 3: eDesc.setText("E3: Cấp Kỹ Năng +2"); break;
                    case 4: eDesc.setText("E4: Tăng 10% DEF"); break;
                    case 5: eDesc.setText("E5: Cấp Tấn Công +2"); break;
                    case 6: eDesc.setText("E6: Tinh Hồn Hoàn Mỹ (+100 Ngọc trùng)"); break;
                }
            } else {
                eDesc.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.35); -fx-font-size: 11px;");
                switch(i) {
                    case 1: eDesc.setText("E1: Tăng 10% ATK (Khóa)"); break;
                    case 2: eDesc.setText("E2: Tăng 10% HP (Khóa)"); break;
                    case 3: eDesc.setText("E3: Cấp Kỹ Năng +2 (Khóa)"); break;
                    case 4: eDesc.setText("E4: Tăng 10% DEF (Khóa)"); break;
                    case 5: eDesc.setText("E5: Cấp Tấn Công +2 (Khóa)"); break;
                    case 6: eDesc.setText("E6: Tinh Hồn Hoàn Mỹ (Khóa)"); break;
                }
            }

            eidolonGrid.add(eLabel, (i - 1) % 2 * 2, (i - 1) / 2);
            eidolonGrid.add(eDesc, (i - 1) % 2 * 2 + 1, (i - 1) / 2);
        }
        
        eidolonSection.getChildren().add(eidolonGrid);

        // Close Button
        Button closeBtn = new Button("CLOSE DETAILS");
        closeBtn.setOnAction(e -> popupStage.close());
        closeBtn.setMaxWidth(150);

        layout.getChildren().addAll(titleLabel, badges, statsBox, abilityBox, eidolonSection, closeBtn);

        // Scene setup
        Scene scene = new Scene(layout);
        try {
            String cssPath = getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm();
            scene.getStylesheets().add(cssPath);
        } catch (Exception ignored) {}

        popupStage.setScene(scene);
        popupStage.showAndWait();
    }

    private int getRarityWeight(String rarity) {
        switch (rarity.toUpperCase()) {
            case "LEGENDARY": return 4;
            case "EPIC": return 3;
            case "RARE": return 2;
            default: return 1;
        }
    }

    private String getRarityStyleClass(String rarity) {
        switch (rarity.toUpperCase()) {
            case "LEGENDARY": return "card-legendary";
            case "EPIC": return "card-epic";
            case "RARE": return "card-rare";
            default: return "card-common";
        }
    }
}
