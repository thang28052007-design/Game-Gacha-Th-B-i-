package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.UIAnimationUtils;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.PrintWriter;
import java.nio.file.Files;

/**
 * Controller handles XML Import & Export client interfaces.
 */
public class ImportExportController {

    @FXML private Button exportBtn;
    @FXML private Button saveFileBtn;
    @FXML private TextArea xmlOutputArea;

    @FXML private Button selectFileBtn;
    @FXML private Button importBtn;
    @FXML private TextArea xmlInputArea;

    @FXML private Label statusFeedbackLabel;

    private ClientModel model;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();

        // Bind listeners
        model.exportXmlContentProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                Platform.runLater(() -> {
                    xmlOutputArea.setText(newVal);
                    saveFileBtn.setDisable(false);
                    showSuccess("Export thành công!");
                });
            }
        });

        model.crudResultMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                Platform.runLater(() -> {
                    statusFeedbackLabel.setText(newVal);
                    if (newVal.startsWith("✅")) {
                        statusFeedbackLabel.setStyle("-fx-text-fill: #aaffaa; -fx-font-weight: bold;");
                    } else {
                        statusFeedbackLabel.setStyle("-fx-text-fill: #ff4444; -fx-font-weight: bold;");
                    }
                });
            }
        });

        // Sci-Fi hover style bindings
        UIAnimationUtils.applyStarRailHoverEffect(exportBtn);
        UIAnimationUtils.applyStarRailHoverEffect(saveFileBtn);
        UIAnimationUtils.applyStarRailHoverEffect(selectFileBtn);
        UIAnimationUtils.applyStarRailHoverEffect(importBtn);
    }

    @FXML
    private void handleExportXml() {
        if (model.connectedProperty().get()) {
            statusFeedbackLabel.setText("Đang yêu cầu kết xuất XML từ server...");
            model.requestExportCardsXml();
        }
    }

    @FXML
    private void handleSaveFile() {
        String content = xmlOutputArea.getText();
        if (content.isEmpty()) return;

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Lưu file XML");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML Files (*.xml)", "*.xml"));
        fileChooser.setInitialFileName("cards_export.xml");

        Stage stage = (Stage) saveFileBtn.getScene().getWindow();
        File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            try (PrintWriter out = new PrintWriter(file)) {
                out.println(content);
                showSuccess("Đã lưu file thành công: " + file.getAbsolutePath());
            } catch (Exception e) {
                showError("Không thể lưu file: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleSelectFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Chọn file XML chứa thông tin thẻ");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML Files (*.xml)", "*.xml"));

        Stage stage = (Stage) selectFileBtn.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {
            try {
                String content = new String(Files.readAllBytes(file.toPath()));
                xmlInputArea.setText(content);
                showSuccess("Đã tải nội dung file: " + file.getName());
            } catch (Exception e) {
                showError("Lỗi đọc file: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleImportXml() {
        String xmlContent = xmlInputArea.getText().trim();
        if (xmlContent.isEmpty()) {
            showError("Vui lòng dán XML hoặc chọn file trước khi nhập.");
            return;
        }

        if (model.connectedProperty().get()) {
            statusFeedbackLabel.setText("Đang tải dữ liệu XML lên server...");
            model.requestImportCardsXml(xmlContent);
        }
    }

    private void showSuccess(String msg) {
        statusFeedbackLabel.setText("✅ " + msg);
        statusFeedbackLabel.setStyle("-fx-text-fill: #aaffaa; -fx-font-weight: bold;");
    }

    private void showError(String msg) {
        statusFeedbackLabel.setText("❌ " + msg);
        statusFeedbackLabel.setStyle("-fx-text-fill: #ff4444; -fx-font-weight: bold;");
    }
}
