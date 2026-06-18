package com.gacha.client.component;

import com.gacha.common.protocol.CardData;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.StackPane;
import java.io.IOException;

/**
 * Custom Component đại diện cho thẻ bài Gacha hiển thị trên client.
 * Hỗ trợ hiển thị ảnh nền thẻ bài bo góc và đè chỉ số ATK, DEF, HP dưới đáy thẻ.
 */
public class CardView extends StackPane {

    private CardViewController controller;

    public CardView() {
        this(256, 384);
    }

    public CardView(double width, double height) {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/gacha/client/component/card_view.fxml"));
        loader.setRoot(this);
        
        this.controller = new CardViewController(this, width, height);
        loader.setController(this.controller);

        try {
            loader.load();
        } catch (IOException e) {
            System.err.println("[CardView] Lỗi load FXML: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Phương thức đổ dữ liệu động từ đối tượng CardData vào UI.
     * @param card Đối tượng CardData chứa thông tin thẻ bài
     */
    public void setCardData(CardData card) {
        if (controller != null) {
            controller.setCardData(card);
        }
    }

    /**
     * Hiển thị mặt sau của thẻ bài (ẩn hết chỉ số và kỹ năng).
     */
    public void showCardBack() {
        if (controller != null) {
            controller.showCardBack();
        }
    }

    /**
     * Hiển thị mặt trước của thẻ bài (khôi phục chỉ số và kỹ năng).
     */
    public void showCardFront(CardData card) {
        if (controller != null) {
            controller.showCardFront(card);
        }
    }

    public CardViewController getController() {
        return controller;
    }
}
