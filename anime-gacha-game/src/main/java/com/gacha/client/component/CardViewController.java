package com.gacha.client.component;

import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Controller for CardView component, managing state and applying dynamic styling
 * based on card size and rarity.
 */
public class CardViewController {

    private final StackPane rootPane;
    private final double width;
    private final double height;

    @FXML private ImageView imageView;
    @FXML private VBox statsContainer;
    @FXML private HBox badgesRow;
    @FXML private Label atkLabel;
    @FXML private Label defLabel;
    @FXML private Label hpLabel;
    @FXML private Label abilityLabel;
    @FXML private Label pathLabel;

    public CardViewController(StackPane rootPane, double width, double height) {
        this.rootPane = rootPane;
        this.width = width;
        this.height = height;
    }

    @FXML
    public void initialize() {
        double scaleRatio = width / 256.0;

        // Cấu hình kích thước StackPane gốc
        rootPane.setPrefSize(width, height);
        rootPane.setMaxSize(width, height);
        rootPane.setMinSize(width, height);

        // Thiết lập viền dày phong cách Anime cho thẻ bài
        rootPane.setStyle(String.format("-fx-border-width: %.1fpx; -fx-background-radius: %dpx; -fx-border-radius: %dpx;",
                Math.max(1.5, 3.0 * scaleRatio), (int)(12 * scaleRatio), (int)(12 * scaleRatio)));

        // Cấu hình ImageView hiển thị ảnh thẻ bài
        imageView.setFitWidth(width);
        imageView.setFitHeight(height);
        imageView.setPreserveRatio(false);

        // Bo góc cho ImageView bằng cách áp dụng clip Rectangle
        Rectangle clip = new Rectangle(width, height);
        clip.setArcWidth(24 * scaleRatio);
        clip.setArcHeight(24 * scaleRatio);
        imageView.setClip(clip);

        // Gán CSS class cho các nhãn chỉ số
        atkLabel.getStyleClass().addAll("stats-badge", "atk-badge");
        defLabel.getStyleClass().addAll("stats-badge", "def-badge");
        hpLabel.getStyleClass().addAll("stats-badge", "hp-badge");

        // Scale font size và padding động
        String badgeStyle = String.format("-fx-padding: %dpx %dpx; -fx-font-size: %dpx; -fx-background-radius: %dpx; -fx-border-radius: %dpx; -fx-border-width: %.1fpx;",
                Math.max(1, (int)(4 * scaleRatio)), Math.max(2, (int)(8 * scaleRatio)), Math.max(7, (int)(11 * scaleRatio)), 
                Math.max(2, (int)(5 * scaleRatio)), Math.max(2, (int)(5 * scaleRatio)), Math.max(1.0, 1.5 * scaleRatio));
        atkLabel.setStyle(badgeStyle);
        defLabel.setStyle(badgeStyle);
        hpLabel.setStyle(badgeStyle);

        // Đặt khoảng cách giữa các badge
        badgesRow.setSpacing(Math.max(2, 8 * scaleRatio));

        // Override background padding và border radius cho statsContainer
        String statsContainerStyle = String.format("-fx-padding: %dpx %dpx %dpx %dpx; -fx-background-radius: 0 0 %dpx %dpx;",
                (int)(12 * scaleRatio), (int)(6 * scaleRatio), (int)(12 * scaleRatio), (int)(6 * scaleRatio),
                (int)(12 * scaleRatio), (int)(12 * scaleRatio));
        statsContainer.setStyle(statsContainerStyle);

        // Style phụ trợ cho ability và path
        String badgeExtraStyle = String.format("-fx-padding: %dpx %dpx; -fx-font-size: %dpx; -fx-background-radius: %dpx; -fx-border-radius: %dpx; -fx-border-width: %.1fpx;",
                Math.max(1, (int)(3 * scaleRatio)), Math.max(2, (int)(6 * scaleRatio)), Math.max(7, (int)(9 * scaleRatio)),
                Math.max(2, (int)(6 * scaleRatio)), Math.max(2, (int)(6 * scaleRatio)), Math.max(1.0, 1.5 * scaleRatio));
        abilityLabel.setStyle(badgeExtraStyle);
        pathLabel.setStyle(badgeExtraStyle);

        // Thiết lập margin cho abilityLabel và pathLabel trong StackPane
        StackPane.setMargin(abilityLabel, new Insets(10 * scaleRatio, 0, 0, 10 * scaleRatio));
        StackPane.setMargin(pathLabel, new Insets(10 * scaleRatio, 10 * scaleRatio, 0, 0));
    }

    /**
     * Phương thức đổ dữ liệu động từ đối tượng CardData vào UI.
     * @param card Đối tượng CardData chứa thông tin thẻ bài
     */
    public void setCardData(CardData card) {
        if (card == null) return;

        // Cập nhật chỉ số văn bản
        atkLabel.setText(String.valueOf(card.getAtk()));
        defLabel.setText(String.valueOf(card.getDef()));
        hpLabel.setText(String.valueOf(card.getHp()));

        // Hiển thị khả năng đặc biệt (Buff / Heal) nếu có
        if (card.getSpecialAbility() == SpecialAbility.HEAL) {
            abilityLabel.setText("HEAL");
            abilityLabel.getStyleClass().removeAll("ability-buff", "ability-heal");
            abilityLabel.getStyleClass().addAll("ability-badge", "ability-heal");
            abilityLabel.setVisible(true);
        } else if (card.getSpecialAbility() == SpecialAbility.BUFF) {
            abilityLabel.setText("BUFF");
            abilityLabel.getStyleClass().removeAll("ability-buff", "ability-heal");
            abilityLabel.getStyleClass().addAll("ability-badge", "ability-buff");
            abilityLabel.setVisible(true);
        } else {
            abilityLabel.setVisible(false);
        }

        // Hiển thị vai trò (Path) ở góc trên bên phải nếu có
        if (card.getPath() != null) {
            pathLabel.getStyleClass().removeAll("path-baoho", "path-truphu", "path-huydiet", "path-hoahop");
            pathLabel.getStyleClass().add("path-badge");
            
            switch (card.getPath()) {
                case BAO_HO:
                    pathLabel.setText("BẢO HỘ");
                    pathLabel.getStyleClass().add("path-baoho");
                    break;
                case TRU_PHU:
                    pathLabel.setText("TRÙ PHÚ");
                    pathLabel.getStyleClass().add("path-truphu");
                    break;
                case HUY_DIET:
                    pathLabel.setText("HỦY DIỆT");
                    pathLabel.getStyleClass().add("path-huydiet");
                    break;
                case HOA_HOP:
                    pathLabel.setText("HÒA HỢP");
                    pathLabel.getStyleClass().add("path-hoahop");
                    break;
            }
            pathLabel.setVisible(true);
        } else {
            pathLabel.setVisible(false);
        }

        // Cập nhật ảnh thẻ bài
        String imagePath = card.getImagePath();
        if (imagePath != null && !imagePath.isEmpty()) {
            try {
                java.net.URL imgUrl = getClass().getResource(imagePath);
                if (imgUrl == null && imagePath.startsWith("/")) {
                    imgUrl = Thread.currentThread().getContextClassLoader().getResource(imagePath.substring(1));
                }
                if (imgUrl != null) {
                    imageView.setImage(new Image(imgUrl.toExternalForm()));
                } else {
                    java.net.URL defaultUrl = getClass().getResource("/com/gacha/client/images/card_back.png");
                    if (defaultUrl == null) {
                        defaultUrl = Thread.currentThread().getContextClassLoader().getResource("com/gacha/client/images/card_back.png");
                    }
                    if (defaultUrl != null) {
                        imageView.setImage(new Image(defaultUrl.toExternalForm()));
                    }
                }
            } catch (Exception e) {
                System.err.println("[CardViewController] Lỗi load ảnh thẻ bài: " + e.getMessage());
            }
        }
        
        // Thêm các style class tương ứng với độ hiếm của thẻ bài
        rootPane.getStyleClass().removeAll("card-legendary", "card-epic", "card-rare", "card-common");
        if (card.getRarity() != null) {
            switch (card.getRarity().toUpperCase()) {
                case "LEGENDARY":
                    rootPane.getStyleClass().add("card-legendary");
                    break;
                case "EPIC":
                    rootPane.getStyleClass().add("card-epic");
                    break;
                case "RARE":
                    rootPane.getStyleClass().add("card-rare");
                    break;
                default:
                    rootPane.getStyleClass().add("card-common");
                    break;
            }
        }
    }

    /**
     * Hiển thị mặt sau của thẻ bài (ẩn hết chỉ số và kỹ năng).
     */
    public void showCardBack() {
        try {
            java.net.URL backUrl = getClass().getResource("/com/gacha/client/images/card_back.png");
            if (backUrl != null) {
                imageView.setImage(new Image(backUrl.toExternalForm()));
            }
        } catch (Exception ignored) {}
        statsContainer.setVisible(false);
        abilityLabel.setVisible(false);
        pathLabel.setVisible(false);
    }

    /**
     * Hiển thị mặt trước của thẻ bài (khôi phục chỉ số và kỹ năng).
     */
    public void showCardFront(CardData card) {
        setCardData(card);
        statsContainer.setVisible(true);
    }
}
