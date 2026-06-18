package com.gacha.client;

import com.gacha.client.component.CardView;
import com.gacha.common.protocol.CardData;
import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Rotate;
import javafx.util.Duration;
import java.util.Random;

/**
 * GachaAnimationEngine controls the immersive gacha summon sequence:
 * Ticket launch -> Rarity Glow -> Screen Flash & Sparkles -> 3D Card Flip reveal.
 */
public class GachaAnimationEngine {

    public static void play(StackPane parent, CardData card, Runnable onFinished) {
        play(parent, card, false, onFinished);
    }

    public static void play(StackPane parent, CardData card, boolean skipTicketAnimation, Runnable onFinished) {
        if (parent == null || card == null) {
            if (onFinished != null) onFinished.run();
            return;
        }

        parent.getChildren().clear();

        if (skipTicketAnimation) {
            // Chế độ mở thẻ nhanh: Bỏ qua vé, chỉ lật thẻ 3D trực tiếp
            CardView cardView = new CardView();
            cardView.showCardBack();
            cardView.setOpacity(0.0);
            cardView.setScaleX(0.0);
            cardView.setScaleY(0.0);
            parent.getChildren().add(cardView);

            // Hoạt ảnh lật
            RotateTransition rot1 = new RotateTransition(Duration.millis(350), cardView);
            rot1.setAxis(Rotate.Y_AXIS);
            rot1.setFromAngle(0);
            rot1.setToAngle(90);

            RotateTransition rot2 = new RotateTransition(Duration.millis(350), cardView);
            rot2.setAxis(Rotate.Y_AXIS);
            rot2.setFromAngle(270);
            rot2.setToAngle(360);

            ScaleTransition scaleReveal = new ScaleTransition(Duration.millis(350), cardView);
            scaleReveal.setToX(1.0);
            scaleReveal.setToY(1.0);

            FadeTransition cardFadeIn = new FadeTransition(Duration.millis(150), cardView);
            cardFadeIn.setToValue(1.0);

            rot1.setOnFinished(event -> {
                cardView.showCardFront(card);
                rot2.play();
            });

            ParallelTransition cardRevealTransition = new ParallelTransition(rot1, scaleReveal, cardFadeIn);
            cardRevealTransition.setOnFinished(event -> {
                if (onFinished != null) {
                    onFinished.run();
                }
            });

            cardRevealTransition.play();
            return;
        }

        // 1. Tạo Ticket Image
        ImageView ticketView = new ImageView();
        try {
            java.net.URL ticketUrl = GachaAnimationEngine.class.getResource("/com/gacha/client/images/gacha_ticket.png");
            if (ticketUrl != null) {
                ticketView.setImage(new Image(ticketUrl.toExternalForm()));
            }
        } catch (Exception ignored) {}

        ticketView.setFitWidth(120);
        ticketView.setFitHeight(60);
        ticketView.setPreserveRatio(true);
        ticketView.setRotate(-35); // xoay chéo vé khi bay
        ticketView.setOpacity(0.0);
        parent.getChildren().add(ticketView);

        // Vị trí xuất phát ở góc dưới bên phải màn hình
        ticketView.setTranslateX(200);
        ticketView.setTranslateY(300);
        ticketView.setScaleX(0.3);
        ticketView.setScaleY(0.3);

        // --- BƯỚC 1: HIỆU ỨNG VÉ BAY (TICKET LAUNCH) ---
        ParallelTransition launchTransition = new ParallelTransition();

        TranslateTransition translate = new TranslateTransition(Duration.millis(800), ticketView);
        translate.setToX(0);
        translate.setToY(0);
        translate.setInterpolator(Interpolator.EASE_OUT);

        ScaleTransition scaleLaunch = new ScaleTransition(Duration.millis(800), ticketView);
        scaleLaunch.setToX(1.3);
        scaleLaunch.setToY(1.3);
        scaleLaunch.setInterpolator(Interpolator.EASE_OUT);

        RotateTransition rotateLaunch = new RotateTransition(Duration.millis(800), ticketView);
        rotateLaunch.setToAngle(720 - 35); // xoay tròn vé

        FadeTransition fadeIn = new FadeTransition(Duration.millis(200), ticketView);
        fadeIn.setToValue(1.0);

        launchTransition.getChildren().addAll(translate, scaleLaunch, rotateLaunch, fadeIn);

        // --- BƯỚC 2: ĐỔI MÀU TIA SÁNG BÁO HIỆU (GLOW REVEAL) ---
        Color glowColor;
        String rarity = card.getRarity() != null ? card.getRarity().toUpperCase() : "COMMON";
        
        switch (rarity) {
            case "LEGENDARY":
                glowColor = Color.web("#FFC425"); // Vàng Ong Jollibee
                break;
            case "EPIC":
                glowColor = Color.web("#AF52DE"); // Tím Anime
                break;
            case "RARE":
            case "COMMON":
            default:
                glowColor = Color.web("#007AFF"); // Xanh Dương
                break;
        }

        DropShadow glow = new DropShadow();
        glow.setColor(glowColor);
        glow.setRadius(0);
        ticketView.setEffect(glow);

        Timeline glowTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(glow.radiusProperty(), 0)),
                new KeyFrame(Duration.millis(300), new KeyValue(glow.radiusProperty(), 50))
        );
        glowTimeline.setCycleCount(2);
        glowTimeline.setAutoReverse(true);

        // Nếu là LEGENDARY, có thêm xung kích phóng to nhẹ vé để tạo ấn tượng mạnh
        ScaleTransition legendaryPulse = new ScaleTransition(Duration.millis(300), ticketView);
        legendaryPulse.setFromX(1.3); legendaryPulse.setFromY(1.3);
        legendaryPulse.setToX(1.6); legendaryPulse.setToY(1.6);
        legendaryPulse.setAutoReverse(true);
        legendaryPulse.setCycleCount(2);

        ParallelTransition glowTransition = new ParallelTransition(glowTimeline);
        if ("LEGENDARY".equals(rarity)) {
            glowTransition.getChildren().add(legendaryPulse);
        }

        // --- BƯỚC 3: PHÁT NỔ & LẬT THẺ 3D (EXPLOSION & FLIP) ---
        // Tạo màn chớp nháy lóa (Flash)
        Rectangle flashOverlay = new Rectangle();
        flashOverlay.widthProperty().bind(parent.widthProperty());
        flashOverlay.heightProperty().bind(parent.heightProperty());
        flashOverlay.getStyleClass().add("gacha-flash");
        flashOverlay.setOpacity(0.0);
        parent.getChildren().add(flashOverlay);

        FadeTransition flashTransition = new FadeTransition(Duration.millis(100), flashOverlay);
        flashTransition.setFromValue(0.0);
        flashTransition.setToValue(1.0);
        flashTransition.setAutoReverse(true);
        flashTransition.setCycleCount(2);

        // Tạo quân bài CardView ở chế độ úp
        CardView cardView = new CardView();
        cardView.showCardBack();
        cardView.setOpacity(0.0);
        cardView.setScaleX(0.0);
        cardView.setScaleY(0.0);
        parent.getChildren().add(cardView);

        // Hiệu ứng lật 3D
        RotateTransition rot1 = new RotateTransition(Duration.millis(450), cardView);
        rot1.setAxis(Rotate.Y_AXIS);
        rot1.setFromAngle(0);
        rot1.setToAngle(90);

        RotateTransition rot2 = new RotateTransition(Duration.millis(450), cardView);
        rot2.setAxis(Rotate.Y_AXIS);
        rot2.setFromAngle(270);
        rot2.setToAngle(360);

        ScaleTransition scaleReveal = new ScaleTransition(Duration.millis(450), cardView);
        scaleReveal.setToX(1.0);
        scaleReveal.setToY(1.0);

        FadeTransition cardFadeIn = new FadeTransition(Duration.millis(100), cardView);
        cardFadeIn.setToValue(1.0);

        // Trình tự lật thẻ: Xoay 90 độ -> Đổi mặt trước -> Xoay tiếp đến 180 độ
        rot1.setOnFinished(event -> {
            cardView.showCardFront(card);
            rot2.play();
        });

        ParallelTransition cardRevealTransition = new ParallelTransition(rot1, scaleReveal, cardFadeIn);

        // Khi flash chớp nổ đạt đỉnh, biến mất vé và bắt đầu hiện thẻ bài, đồng thời bắn hiệu ứng bụi sao (sparkle particles)
        flashTransition.setOnFinished(event -> {
            parent.getChildren().remove(ticketView);
            parent.getChildren().remove(flashOverlay);
            
            // Bắn hiệu ứng hạt bụi sao lấp lánh (sparkle particles)
            triggerSparkleParticles(parent, glowColor);

            // Chơi hiệu ứng lật thẻ
            cardRevealTransition.play();
        });

        cardRevealTransition.setOnFinished(event -> {
            // Khi xoay lật xong hoàn toàn
            if (onFinished != null) {
                onFinished.run();
            }
        });

        // Ghép nối các chuỗi chuyển động bằng SequentialTransition
        SequentialTransition fullSequence = new SequentialTransition();
        fullSequence.getChildren().addAll(
                launchTransition,
                new PauseTransition(Duration.millis(200)), // dừng ngắn ở tâm
                glowTransition,
                new PauseTransition(Duration.millis(100)),
                flashTransition // kích nổ và bắt đầu lật thẻ
        );

        fullSequence.play();
    }

    private static void triggerSparkleParticles(StackPane parent, Color color) {
        Random rand = new Random();
        int numParticles = 25;

        for (int i = 0; i < numParticles; i++) {
            Circle particle = new Circle(rand.nextInt(4) + 3, color);
            particle.getStyleClass().add("sparkle-particle");
            particle.setOpacity(0.9);
            parent.getChildren().add(particle);

            // Góc bắn và khoảng cách bắn ngẫu nhiên
            double angle = rand.nextDouble() * 2 * Math.PI;
            double distance = rand.nextInt(250) + 100;
            double targetX = Math.cos(angle) * distance;
            double targetY = Math.sin(angle) * distance;

            TranslateTransition fly = new TranslateTransition(Duration.millis(rand.nextInt(500) + 600), particle);
            fly.setFromX(0);
            fly.setFromY(0);
            fly.setToX(targetX);
            fly.setToY(targetY);

            FadeTransition fade = new FadeTransition(Duration.millis(rand.nextInt(300) + 500), particle);
            fade.setToValue(0.0);
            fade.setDelay(Duration.millis(200));

            ParallelTransition particleAnim = new ParallelTransition(fly, fade);
            particleAnim.setOnFinished(e -> parent.getChildren().remove(particle));
            particleAnim.play();
        }
    }
}
