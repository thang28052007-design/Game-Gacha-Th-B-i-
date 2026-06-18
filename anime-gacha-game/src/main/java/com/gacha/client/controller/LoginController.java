package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.network.NetworkListener;
import com.gacha.client.network.NetworkManager;
import com.gacha.common.protocol.Message;
import com.gacha.common.protocol.MessageAction;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * LoginController handles the login/register screen.
 * Validates input, connects to server, and transitions to MainView on success.
 */
public class LoginController implements NetworkListener {

    @FXML private TextField hostInput;
    @FXML private TextField portInput;
    @FXML private TextField usernameInput;
    @FXML private PasswordField passwordInput;
    @FXML private TextField emailInput;
    @FXML private TextField phoneInput;
    @FXML private VBox emailBox;
    @FXML private VBox phoneBox;
    @FXML private Label statusLabel;
    @FXML private Button loginBtn;
    @FXML private Button registerBtn;
    @FXML private Button toggleRegisterBtn;

    private boolean isRegisterMode = false;
    private ClientModel model;
    private boolean ignoreNextDisconnect = false;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();
        registerBtn.setVisible(false);
        registerBtn.setManaged(false);

        NetworkManager.getInstance().addListener(this);
    }

    @FXML
    private void handleLogin() {
        String host = hostInput.getText().trim();
        String portStr = portInput.getText().trim();
        String username = usernameInput.getText().trim();
        String password = passwordInput.getText();

        if (host.isEmpty() || portStr.isEmpty()) {
            showStatus("Vui lòng nhập Server Host và Port.", true);
            return;
        }
        if (username.isEmpty()) {
            showStatus("Vui lòng nhập tên đăng nhập.", true);
            return;
        }
        if (password.isEmpty()) {
            showStatus("Vui lòng nhập mật khẩu.", true);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
        } catch (NumberFormatException e) {
            showStatus("Port phải là số nguyên.", true);
            return;
        }

        loginBtn.setDisable(true);
        showStatus("Đang kết nối đến " + host + ":" + port + "...", false);

        // Connect and login in background thread
        new Thread(() -> {
            try {
                model.connect(host, port);
                // Send login request with password
                Message loginMsg = new Message(MessageAction.LOGIN)
                        .setSender(username);
                loginMsg.addDataField("password", password);
                NetworkManager.getInstance().sendMessage(loginMsg);
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showStatus("Kết nối thất bại: " + e.getMessage(), true);
                    loginBtn.setDisable(false);
                });
            }
        }).start();
    }

    @FXML
    private void handleRegister() {
        String host = hostInput.getText().trim();
        String portStr = portInput.getText().trim();
        String username = usernameInput.getText().trim();
        String password = passwordInput.getText();
        String email = emailInput.getText().trim();
        String phone = phoneInput.getText().trim();

        if (host.isEmpty() || portStr.isEmpty()) {
            showStatus("Vui lòng nhập Server Host và Port.", true);
            return;
        }
        if (username.isEmpty()) {
            showStatus("Vui lòng nhập tên đăng nhập.", true);
            return;
        }
        if (password.length() < 4) {
            showStatus("Mật khẩu phải có ít nhất 4 ký tự.", true);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
        } catch (NumberFormatException e) {
            showStatus("Port phải là số nguyên.", true);
            return;
        }

        registerBtn.setDisable(true);
        showStatus("Đang đăng ký...", false);

        new Thread(() -> {
            try {
                if (!NetworkManager.getInstance().isConnected()) {
                    model.connect(host, port);
                }
                Message regMsg = new Message(MessageAction.REGISTER);
                regMsg.addDataField("username", username);
                regMsg.addDataField("password", password);
                regMsg.addDataField("email", email);
                regMsg.addDataField("phone", phone);
                NetworkManager.getInstance().sendMessage(regMsg);
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showStatus("Kết nối thất bại: " + e.getMessage(), true);
                    registerBtn.setDisable(false);
                });
            }
        }).start();
    }

    @FXML
    private void toggleRegisterMode() {
        isRegisterMode = !isRegisterMode;
        emailBox.setVisible(isRegisterMode);
        emailBox.setManaged(isRegisterMode);
        phoneBox.setVisible(isRegisterMode);
        phoneBox.setManaged(isRegisterMode);
        registerBtn.setVisible(isRegisterMode);
        registerBtn.setManaged(isRegisterMode);
        loginBtn.setVisible(!isRegisterMode);
        loginBtn.setManaged(!isRegisterMode);
        toggleRegisterBtn.setText(isRegisterMode ?
                "Đã có tài khoản? Đăng nhập" :
                "Chưa có tài khoản? Đăng ký ngay");
        statusLabel.setText("");
    }

    private void showStatus(String message, boolean isError) {
        statusLabel.setText(message);
        statusLabel.setStyle(isError ?
                "-fx-text-fill: #ff4444; -fx-font-weight: bold;" :
                "-fx-text-fill: #aaffaa; -fx-font-weight: bold;");
    }

    /**
     * Transition to the main game view after successful login.
     */
    private void transitionToMainView() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/gacha/client/main_view.fxml"));
            Parent root = loader.load();
            MainController controller = loader.getController();

            Scene scene = new Scene(root);
            String cssPath = getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm();
            scene.getStylesheets().add(cssPath);

            Stage stage = (Stage) loginBtn.getScene().getWindow();
            stage.setTitle("Anime Gacha Realm — " + model.usernameProperty().get() +
                    " (" + model.roleProperty().get() + ")");
            stage.setScene(scene);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.setMaximized(true);

            // Remove login listener
            NetworkManager.getInstance().removeListener(this);
        } catch (Exception e) {
            System.err.println("[LoginController] Error transitioning to main view: " + e.getMessage());
            e.printStackTrace();
            showStatus("Lỗi tải giao diện chính: " + e.getMessage(), true);
        }
    }

    // --- NetworkListener Implementation ---

    @Override
    public void onConnected() {
        // Connection established, waiting for login response
    }

    @Override
    public void onDisconnected(String reason) {
        Platform.runLater(() -> {
            if (ignoreNextDisconnect) {
                ignoreNextDisconnect = false;
                loginBtn.setDisable(false);
                registerBtn.setDisable(false);
                return;
            }
            showStatus("Mất kết nối: " + reason, true);
            loginBtn.setDisable(false);
            registerBtn.setDisable(false);
        });
    }

    @Override
    public void onMessageReceived(Message message) {
        String action = message.getAction();

        if (MessageAction.LOGIN_RESULT.equals(action)) {
            Platform.runLater(() -> {
                if ("success".equals(message.getStatus())) {
                    // Store role and username in model
                    String role = (String) message.getDataField("role");
                    String username = (String) message.getDataField("username");
                    model.usernameProperty().set(username != null ? username : usernameInput.getText().trim());
                    model.roleProperty().set(role != null ? role : "USER");
                    model.connectedProperty().set(true);

                    // Parse gems and pity
                    Object gemsObj = message.getDataField("gems");
                    if (gemsObj instanceof Number) model.gemsProperty().set(((Number) gemsObj).intValue());
                    Object pityObj = message.getDataField("currentPity");
                    if (pityObj instanceof Number) model.pityProperty().set(((Number) pityObj).intValue());

                    showStatus("Đăng nhập thành công! Đang tải...", false);
                    transitionToMainView();
                } else {
                    ignoreNextDisconnect = true;
                    showStatus(message.getMessage(), true);
                    loginBtn.setDisable(false);
                    // Disconnect on login failure so user can retry
                    NetworkManager.getInstance().disconnect();
                    model.connectedProperty().set(false);
                }
            });
        } else if (MessageAction.REGISTER_RESULT.equals(action)) {
            Platform.runLater(() -> {
                if ("success".equals(message.getStatus())) {
                    ignoreNextDisconnect = true;
                    showStatus("Đăng ký thành công! Hãy đăng nhập.", false);
                    registerBtn.setDisable(false);
                    // Switch back to login mode
                    if (isRegisterMode) toggleRegisterMode();
                    // Disconnect after register
                    NetworkManager.getInstance().disconnect();
                } else {
                    ignoreNextDisconnect = true;
                    showStatus(message.getMessage(), true);
                    registerBtn.setDisable(false);
                    NetworkManager.getInstance().disconnect();
                }
            });
        } else if ("error".equals(action)) {
            Platform.runLater(() -> {
                showStatus(message.getMessage(), true);
                loginBtn.setDisable(false);
                registerBtn.setDisable(false);
            });
        }
    }
}
