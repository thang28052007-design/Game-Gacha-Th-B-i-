package com.gacha.client;

import javafx.animation.*;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * UIAnimationUtils — Honkai: Star Rail-inspired UI animation toolkit.
 * <p>
 * Provides static utility methods to easily apply Sci-Fi visual effects
 * to any JavaFX component in the game.
 * </p>
 *
 * <h3>Usage examples:</h3>
 * <pre>
 *     UIAnimationUtils.applyStarRailHoverEffect(myButton);
 *     UIAnimationUtils.playSceneTransition(rootPane);
 *     UIAnimationUtils.animateNumberTicker(gemsLabel, 0, 1500, "Gems: ", " 💎");
 * </pre>
 */
public final class UIAnimationUtils {

    // Jollibee × Sci-Fi color constants
    private static final Color JOLLIBEE_YELLOW = Color.web("#FFC425");
    private static final Color JOLLIBEE_RED = Color.web("#D61119");
    private static final Color NEON_YELLOW_GLOW = Color.web("#FFC425", 0.6);

    private UIAnimationUtils() {
        // Utility class — prevent instantiation
    }

    // ═══════════════════════════════════════════════
    // 1. STAR RAIL HOVER EFFECT — Light Streak + Translate
    // ═══════════════════════════════════════════════

    /**
     * Applies a Star Rail-style hover effect to a button:
     * <ul>
     *   <li>Diagonal light streak sweeps across the button surface on mouse enter</li>
     *   <li>Button translates up by 2px via {@link TranslateTransition}</li>
     *   <li>Subtle 1.03x scale up</li>
     * </ul>
     *
     * @param btn the button to apply the hover effect to
     */
    public static void applyStarRailHoverEffect(Button btn) {
        if (btn == null) return;

        // We use the button's clip approach for the light streak overlay
        btn.setOnMouseEntered(event -> {
            // 1. Light Streak Effect — create a diagonal white streak that sweeps across
            playLightStreakOnNode(btn);

            // 2. Translate up 2px (smooth)
            TranslateTransition translateUp = new TranslateTransition(Duration.millis(200), btn);
            translateUp.setToY(-2);
            translateUp.setInterpolator(Interpolator.EASE_OUT);
            translateUp.play();

            // 3. Subtle scale
            ScaleTransition scaleUp = new ScaleTransition(Duration.millis(200), btn);
            scaleUp.setToX(1.03);
            scaleUp.setToY(1.03);
            scaleUp.setInterpolator(Interpolator.EASE_OUT);
            scaleUp.play();
        });

        btn.setOnMouseExited(event -> {
            // Return to original position
            TranslateTransition translateDown = new TranslateTransition(Duration.millis(250), btn);
            translateDown.setToY(0);
            translateDown.setInterpolator(Interpolator.EASE_OUT);
            translateDown.play();

            ScaleTransition scaleDown = new ScaleTransition(Duration.millis(250), btn);
            scaleDown.setToX(1.0);
            scaleDown.setToY(1.0);
            scaleDown.setInterpolator(Interpolator.EASE_OUT);
            scaleDown.play();
        });
    }

    /**
     * Plays a diagonal light streak sweep effect across the button surface.
     * Uses an unmanaged overlay Pane added to the parent with {@code setManaged(false)}
     * to avoid interfering with layout containers (HBox/VBox).
     *
     * @param node the target node (must be a Button)
     */
    private static void playLightStreakOnNode(Node node) {
        if (!(node instanceof Button)) return;

        Button btn = (Button) node;
        double width = btn.getWidth();
        double height = btn.getHeight();

        if (width <= 0 || height <= 0) return;

        // Create the streak rectangle — tall and narrow, rotated diagonally
        Rectangle streak = new Rectangle(width * 0.35, height * 3);
        streak.setRotate(-25); // Diagonal angle
        streak.setFill(new LinearGradient(
                0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.TRANSPARENT),
                new Stop(0.35, Color.rgb(255, 255, 255, 0.0)),
                new Stop(0.5, Color.rgb(255, 255, 255, 0.25)),
                new Stop(0.65, Color.rgb(255, 255, 255, 0.0)),
                new Stop(1.0, Color.TRANSPARENT)
        ));
        streak.setMouseTransparent(true);
        streak.setManaged(false); // Prevent layout manager from affecting positioning

        // Save original clip to restore after animation completes
        Node originalClip = btn.getClip();

        // Clip the button to its own bounds during the streak animation
        Rectangle clipRect = new Rectangle(width, height);
        btn.setClip(clipRect);

        // Keep reference to original graphic (unused but reserved for future use)
        Node originalGraphic = btn.getGraphic();

        // Create an overlay pane for the streak, positioned on top of the button
        Pane streakOverlay = new Pane(streak);
        streakOverlay.setMouseTransparent(true);
        streakOverlay.setManaged(false);
        streakOverlay.setPrefSize(width, height);

        // Add the streak overlay to the button's parent with setManaged(false)
        // so HBox/VBox layout managers ignore it completely
        Parent parent = btn.getParent();
        if (parent instanceof Pane) {
            Pane parentPane = (Pane) parent;

            // Position streak overlay exactly on top of the button
            streakOverlay.setLayoutX(btn.getLayoutX());
            streakOverlay.setLayoutY(btn.getLayoutY());
            streakOverlay.setClip(new Rectangle(width, height));

            // Critical: setManaged(false) prevents HBox/VBox from laying out this node
            streakOverlay.setManaged(false);

            parentPane.getChildren().add(streakOverlay);

            // Start position: left of button
            streak.setTranslateX(-width * 0.6);
            streak.setTranslateY(-height * 0.5);

            // Animate: sweep from left to right across the button
            TranslateTransition sweepTransition = new TranslateTransition(Duration.millis(350), streak);
            sweepTransition.setToX(width * 1.3);
            sweepTransition.setToY(-height * 0.5);
            sweepTransition.setInterpolator(Interpolator.EASE_BOTH);

            sweepTransition.setOnFinished(e -> {
                parentPane.getChildren().remove(streakOverlay);
                btn.setClip(originalClip); // Restore original clip
            });
            sweepTransition.play();
        } else {
            btn.setClip(originalClip); // Restore if parent isn't a Pane
        }
    }

    // ═══════════════════════════════════════════════
    // 2. SCENE TRANSITION — Fade + Slide-in
    // ═══════════════════════════════════════════════

    /**
     * Plays a Star Rail-style scene entrance transition:
     * <ul>
     *   <li>FadeTransition opacity 0 → 1 on the entire root (200ms)</li>
     *   <li>Each child node slides in from below (TranslateY +30 → 0) with stagger delay</li>
     *   <li>Total duration ~0.4 seconds</li>
     * </ul>
     *
     * @param root the parent node containing UI elements to animate
     */
    public static void playSceneTransition(Parent root) {
        if (root == null) return;

        // Fade in the entire container
        root.setOpacity(0.0);
        FadeTransition rootFade = new FadeTransition(Duration.millis(200), root);
        rootFade.setFromValue(0.0);
        rootFade.setToValue(1.0);
        rootFade.setInterpolator(Interpolator.EASE_OUT);
        rootFade.play();

        // Slide-in each child with staggered delay
        if (root instanceof Pane) {
            Pane pane = (Pane) root;
            int childCount = pane.getChildren().size();

            for (int i = 0; i < childCount; i++) {
                Node child = pane.getChildren().get(i);

                // Initial state: shifted down and transparent
                child.setTranslateY(30);
                child.setOpacity(0.0);

                // Staggered animation
                int delay = i * 50; // 50ms stagger per child

                FadeTransition childFade = new FadeTransition(Duration.millis(300), child);
                childFade.setFromValue(0.0);
                childFade.setToValue(1.0);
                childFade.setDelay(Duration.millis(delay));
                childFade.setInterpolator(Interpolator.EASE_OUT);

                TranslateTransition childSlide = new TranslateTransition(Duration.millis(400), child);
                childSlide.setFromY(30);
                childSlide.setToY(0);
                childSlide.setDelay(Duration.millis(delay));
                childSlide.setInterpolator(Interpolator.SPLINE(0.25, 0.1, 0.25, 1.0));

                childFade.play();
                childSlide.play();
            }
        }
    }

    /**
     * Plays a fade-out transition on the old scene before switching to a new one.
     *
     * @param root       the parent node to fade out
     * @param onFinished callback to execute when the animation completes
     */
    public static void playFadeOutTransition(Parent root, Runnable onFinished) {
        if (root == null) {
            if (onFinished != null) onFinished.run();
            return;
        }

        FadeTransition fadeOut = new FadeTransition(Duration.millis(200), root);
        fadeOut.setFromValue(1.0);
        fadeOut.setToValue(0.0);
        fadeOut.setInterpolator(Interpolator.EASE_IN);
        fadeOut.setOnFinished(e -> {
            if (onFinished != null) onFinished.run();
        });
        fadeOut.play();
    }

    // ═══════════════════════════════════════════════
    // 3. NUMBER TICKER — Animated Counter
    // ═══════════════════════════════════════════════

    /**
     * Animates a number ticker on a Label, smoothly counting from one value to another
     * over ~600ms instead of jumping instantly. Uses cubic ease-out interpolation at 60fps.
     *
     * @param label  the label displaying the number
     * @param from   the starting value
     * @param to     the ending value
     * @param prefix text before the number (e.g. "Gems: ")
     * @param suffix text after the number (e.g. " 💎")
     */
    public static void animateNumberTicker(Label label, int from, int to, String prefix, String suffix) {
        if (label == null) return;

        // If same value, just set directly
        if (from == to) {
            label.setText(prefix + to + suffix);
            return;
        }

        final int durationMs = 600;
        final int frameIntervalMs = 16; // ~60fps
        final int totalFrames = durationMs / frameIntervalMs;

        Timeline ticker = new Timeline();

        for (int i = 0; i <= totalFrames; i++) {
            final int frame = i;
            KeyFrame keyFrame = new KeyFrame(
                    Duration.millis(frame * frameIntervalMs),
                    event -> {
                        // Ease-out interpolation: fast start, slow finish
                        double progress = (double) frame / totalFrames;
                        double eased = 1.0 - Math.pow(1.0 - progress, 3); // Cubic ease-out

                        int currentValue = (int) (from + (to - from) * eased);
                        label.setText(prefix + currentValue + suffix);
                    }
            );
            ticker.getKeyFrames().add(keyFrame);
        }

        // Ensure final value is exact
        ticker.setOnFinished(e -> label.setText(prefix + to + suffix));
        ticker.play();
    }

    /**
     * Overload that automatically parses the old value from the current Label text.
     * Use when only the new target value is known.
     *
     * @param label    the label displaying the number
     * @param newValue the new target value to animate towards
     * @param prefix   text before the number
     * @param suffix   text after the number
     */
    public static void animateNumberTicker(Label label, int newValue, String prefix, String suffix) {
        if (label == null) return;

        // Try to parse current value from existing text
        int oldValue = 0;
        try {
            String text = label.getText();
            // Remove prefix and suffix to extract the numeric portion
            if (prefix != null && text.startsWith(prefix)) {
                text = text.substring(prefix.length());
            }
            if (suffix != null && text.endsWith(suffix)) {
                text = text.substring(0, text.length() - suffix.length());
            }
            oldValue = Integer.parseInt(text.trim());
        } catch (NumberFormatException ignored) {
            // Default to 0 if parse fails
        }

        animateNumberTicker(label, oldValue, newValue, prefix, suffix);
    }

    // ═══════════════════════════════════════════════
    // 4. GLOW PULSE — Pulsating Border Glow
    // ═══════════════════════════════════════════════

    /**
     * Adds a pulsating glow effect to a node's border.
     * The glow rhythmically brightens and dims, creating a living energy feel.
     *
     * @param node  the node to apply the glow effect to
     * @param color the glow color
     */
    public static void addGlowPulse(Node node, Color color) {
        if (node == null) return;

        javafx.scene.effect.DropShadow glow = new javafx.scene.effect.DropShadow();
        glow.setColor(color);
        glow.setRadius(10);
        glow.setSpread(0.2);
        node.setEffect(glow);

        Timeline pulse = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(glow.radiusProperty(), 10),
                        new KeyValue(glow.spreadProperty(), 0.2)
                ),
                new KeyFrame(Duration.millis(1200),
                        new KeyValue(glow.radiusProperty(), 22),
                        new KeyValue(glow.spreadProperty(), 0.4)
                )
        );
        pulse.setCycleCount(Timeline.INDEFINITE);
        pulse.setAutoReverse(true);
        pulse.play();
    }

    // ═══════════════════════════════════════════════
    // 5. DECORATIVE ELEMENTS — Dividers & Accents
    // ═══════════════════════════════════════════════

    /**
     * Creates a Sci-Fi gradient divider line (1px height) with a fade-out gradient
     * at both ends, suitable for separating UI sections.
     *
     * @param width the divider width in pixels
     * @return a styled Region acting as a gradient divider
     */
    public static Region createSciFiDivider(double width) {
        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setMaxHeight(1);
        divider.setMinHeight(1);
        divider.setPrefWidth(width);
        divider.getStyleClass().add("sci-fi-divider");
        return divider;
    }

    /**
     * Creates decorative geometric accents for screen corners:
     * <ul>
     *   <li>Small neon-yellow corner triangles</li>
     *   <li>Scattered small neon dots</li>
     *   <li>Nebula crosshair marks</li>
     * </ul>
     * Place inside a StackPane to overlay on top of content.
     *
     * @return a Pane containing decorative geometric elements
     */
    public static Pane createCornerAccents() {
        Pane accentsPane = new Pane();
        accentsPane.setMouseTransparent(true);
        accentsPane.setPickOnBounds(false);

        // Top-left corner triangle
        Polygon topLeft = createCornerTriangle();
        topLeft.setLayoutX(0);
        topLeft.setLayoutY(0);

        // Top-right corner triangle (mirrored)
        Polygon topRight = createCornerTriangle();
        topRight.setScaleX(-1);
        topRight.setLayoutX(0);
        topRight.setLayoutY(0);
        // Will be repositioned when added to a sized parent

        // Small neon dots scattered
        Circle dot1 = createNeonDot(3);
        dot1.setLayoutX(25);
        dot1.setLayoutY(35);

        Circle dot2 = createNeonDot(2);
        dot2.setLayoutX(40);
        dot2.setLayoutY(20);

        Circle dot3 = createNeonDot(2.5);
        dot3.setLayoutX(15);
        dot3.setLayoutY(50);

        // Crosshair mark (small cross)
        Group crosshair = createCrosshairMark(45, 45);

        accentsPane.getChildren().addAll(topLeft, dot1, dot2, dot3, crosshair);

        return accentsPane;
    }

    /**
     * Creates a small neon-yellow corner triangle.
     */
    private static Polygon createCornerTriangle() {
        Polygon triangle = new Polygon();
        triangle.getPoints().addAll(
                0.0, 0.0,
                18.0, 0.0,
                0.0, 18.0
        );
        triangle.setFill(Color.web("#FFC425", 0.2));
        triangle.setStroke(Color.web("#FFC425", 0.4));
        triangle.setStrokeWidth(0.5);
        triangle.getStyleClass().add("corner-accent");
        return triangle;
    }

    /**
     * Creates a small neon dot circle.
     */
    private static Circle createNeonDot(double radius) {
        Circle dot = new Circle(radius);
        dot.setFill(Color.web("#FFC425", 0.35));
        dot.getStyleClass().add("neon-dot");
        return dot;
    }

    /**
     * Creates a nebula crosshair mark (small cross shape).
     */
    private static Group createCrosshairMark(double x, double y) {
        Line horizontal = new Line(x - 5, y, x + 5, y);
        horizontal.setStroke(Color.web("#FFC425", 0.2));
        horizontal.setStrokeWidth(1);

        Line vertical = new Line(x, y - 5, x, y + 5);
        vertical.setStroke(Color.web("#FFC425", 0.2));
        vertical.setStrokeWidth(1);

        Group group = new Group(horizontal, vertical);
        group.getStyleClass().add("crosshair-mark");
        return group;
    }

    // ═══════════════════════════════════════════════
    // 6. TAB CHANGE TRANSITION — Smooth Tab Switching
    // ═══════════════════════════════════════════════

    /**
     * Applies a smooth transition effect when switching tabs in a TabPane.
     * New tab content fades in + slides up instead of switching abruptly.
     *
     * @param tabPane the TabPane to apply the transition effect to
     */
    public static void applyTabTransitionEffect(javafx.scene.control.TabPane tabPane) {
        if (tabPane == null) return;

        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab != null && newTab.getContent() != null) {
                Node content = newTab.getContent();

                // Fade in
                content.setOpacity(0.0);
                FadeTransition fade = new FadeTransition(Duration.millis(250), content);
                fade.setFromValue(0.0);
                fade.setToValue(1.0);
                fade.setInterpolator(Interpolator.EASE_OUT);

                // Slide up from below
                content.setTranslateY(15);
                TranslateTransition slide = new TranslateTransition(Duration.millis(350), content);
                slide.setFromY(15);
                slide.setToY(0);
                slide.setInterpolator(Interpolator.SPLINE(0.25, 0.1, 0.25, 1.0));

                fade.play();
                slide.play();
            }
        });
    }

    // ═══════════════════════════════════════════════
    // 7. UTILITY — Apply hover effects to all buttons in a container
    // ═══════════════════════════════════════════════

    /**
     * Recursively finds and applies the Star Rail hover effect to all buttons
     * within a parent container.
     *
     * @param parent the container holding the buttons
     */
    public static void applyHoverEffectsRecursive(Parent parent) {
        if (parent == null) return;

        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child instanceof Button) {
                applyStarRailHoverEffect((Button) child);
            }
            if (child instanceof Parent) {
                applyHoverEffectsRecursive((Parent) child);
            }
        }
    }
}
