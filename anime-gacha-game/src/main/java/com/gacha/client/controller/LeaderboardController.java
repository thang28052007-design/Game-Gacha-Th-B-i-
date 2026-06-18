package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.model.LeaderboardRow;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.paint.Color;
import java.util.List;
import java.util.Map;

/**
 * LeaderboardController handles the Global Leaderboard TableView binding,
 * updates ranks asynchronously, and applies premium styling
 * for Top 3 rankings. Double-clicking a row will view that player's profile.
 */
public class LeaderboardController {

    @FXML private TableView<LeaderboardRow> leaderboardTable;
    @FXML private TableColumn<LeaderboardRow, Integer> rankColumn;
    @FXML private TableColumn<LeaderboardRow, String> usernameColumn;
    @FXML private TableColumn<LeaderboardRow, Integer> levelColumn;
    @FXML private TableColumn<LeaderboardRow, Integer> powerColumn;

    private ClientModel model;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();

        // Bind columns to row model properties
        rankColumn.setCellValueFactory(new PropertyValueFactory<>("rank"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        levelColumn.setCellValueFactory(new PropertyValueFactory<>("level"));
        powerColumn.setCellValueFactory(new PropertyValueFactory<>("totalPower"));

        leaderboardTable.setItems(model.getLeaderboard());

        // Double-click row handler to view profile showcase
        leaderboardTable.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                LeaderboardRow selectedRow = leaderboardTable.getSelectionModel().getSelectedItem();
                if (selectedRow != null) {
                    System.out.println("[Leaderboard] Double clicked user: " + selectedRow.getUsername());
                    model.requestProfile(selectedRow.getUsername());
                }
            }
        });

        // Custom Row Factory to style Top 1, 2, 3 rows with Jollibee color theme
        leaderboardTable.setRowFactory(tv -> new TableRow<LeaderboardRow>() {
            @Override
            protected void updateItem(LeaderboardRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else {
                    int rank = item.getRank();
                    if (rank == 1) {
                        // Top 1: Gold Theme border and highlight
                        setStyle("-fx-background-color: rgba(255, 196, 37, 0.18); -fx-border-color: #FFC425; -fx-border-width: 0 0 1px 0; -fx-font-weight: bold;");
                    } else if (rank == 2) {
                        // Top 2: Silver Theme
                        setStyle("-fx-background-color: rgba(255, 255, 255, 0.08); -fx-border-color: rgba(255, 255, 255, 0.2); -fx-border-width: 0 0 1px 0; -fx-font-weight: bold;");
                    } else if (rank == 3) {
                        // Top 3: Bronze/Light Red Theme
                        setStyle("-fx-background-color: rgba(214, 17, 25, 0.08); -fx-border-color: rgba(214, 17, 25, 0.2); -fx-border-width: 0 0 1px 0; -fx-font-weight: bold;");
                    } else {
                        setStyle("");
                    }
                }
            }
        });

        // Custom Cell Factory for Rank Column to display badges or colored numbers
        rankColumn.setCellFactory(column -> new TableCell<LeaderboardRow, Integer>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("");
                } else {
                    setText(item.toString());
                    if (item == 1) {
                        setText("👑 1"); // Crown for Top 1
                        setTextFill(Color.web("#FFC425")); // Jollibee Yellow
                        setStyle("-fx-font-size: 14px; -fx-font-weight: 900;");
                    } else if (item == 2) {
                        setText("⭐ 2");
                        setTextFill(Color.web("#E5E5E5")); // Silverish
                        setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
                    } else if (item == 3) {
                        setText("⭐ 3");
                        setTextFill(Color.web("#CD7F32")); // Bronze
                        setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");
                    } else {
                        setTextFill(Color.web("rgba(255, 255, 255, 0.7)"));
                        setStyle("-fx-font-weight: normal;");
                    }
                }
            }
        });
    }

    @FXML
    private void handleRefreshLeaderboard() {
        if (model.connectedProperty().get()) {
            System.out.println("[Leaderboard] Requesting rankings refresh...");
            model.refreshLeaderboard();
        }
    }
}
