package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.UIAnimationUtils;
import com.gacha.common.protocol.UserDTO;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller handles Admin User account CRUD management.
 */
public class UserManagementController {

    @FXML private TextField searchKeyword;
    @FXML private Button searchBtn;
    @FXML private Button clearSearchBtn;

    @FXML private TableView<UserDTO> usersTable;
    @FXML private TableColumn<UserDTO, Integer> colId;
    @FXML private TableColumn<UserDTO, String> colUsername;
    @FXML private TableColumn<UserDTO, String> colRole;
    @FXML private TableColumn<UserDTO, String> colEmail;
    @FXML private TableColumn<UserDTO, String> colPhone;
    @FXML private TableColumn<UserDTO, Integer> colGems;
    @FXML private TableColumn<UserDTO, Integer> colLevel;
    @FXML private TableColumn<UserDTO, Integer> colPower;
    @FXML private TableColumn<UserDTO, String> colStatus;

    @FXML private Button prevPageBtn;
    @FXML private Label pageLabel;
    @FXML private Button nextPageBtn;

    // Form inputs
    @FXML private TextField idInput;
    @FXML private TextField usernameInput;
    @FXML private PasswordField passwordInput;
    @FXML private TextField emailInput;
    @FXML private TextField phoneInput;
    @FXML private ComboBox<String> roleInput;
    @FXML private TextField gemsInput;
    @FXML private TextField levelInput;
    @FXML private TextField powerInput;
    @FXML private ComboBox<String> statusInput;

    @FXML private Label crudFeedbackLabel;
    @FXML private Button addBtn;
    @FXML private Button updateBtn;
    @FXML private Button deleteBtn;
    @FXML private Button clearFormBtn;

    private ClientModel model;
    private int currentPage = 1;
    private int totalPages = 1;
    private static final int PAGE_SIZE = 15;

    @FXML
    public void initialize() {
        model = ClientModel.getInstance();

        // Initialize Comboboxes
        roleInput.setItems(FXCollections.observableArrayList("USER", "ADMIN"));
        roleInput.setValue("USER");

        statusInput.setItems(FXCollections.observableArrayList("ACTIVE", "LOCKED"));
        statusInput.setValue("ACTIVE");

        // Map columns
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colGems.setCellValueFactory(new PropertyValueFactory<>("gems"));
        colLevel.setCellValueFactory(new PropertyValueFactory<>("accountLevel"));
        colPower.setCellValueFactory(new PropertyValueFactory<>("powerRating"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Add Listeners
        model.userManagementDataProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    ObservableList<UserDTO> obsList = FXCollections.observableArrayList();
                    for (Object item : newVal) {
                        // We need to parse UserDTO from Map/JSON if server returns serialized Map, or cast if it's already UserDTO
                        if (item instanceof UserDTO) {
                            obsList.add((UserDTO) item);
                        } else if (item instanceof Map) {
                            // gson to deserialize Map to UserDTO
                            String json = model.getCollection().isEmpty() ? "" : "hascollection"; // dummy check
                            UserDTO u = new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(item), UserDTO.class);
                            obsList.add(u);
                        }
                    }
                    usersTable.setItems(obsList);
                });
            }
        });

        model.paginationInfoProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    Object totalVal = newVal.get("total");
                    int total = totalVal instanceof Number ? ((Number) totalVal).intValue() : 0;
                    totalPages = (int) Math.ceil((double) total / PAGE_SIZE);
                    updatePaginationUI();
                });
            }
        });

        model.crudResultMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                Platform.runLater(() -> {
                    crudFeedbackLabel.setText(newVal);
                    if (newVal.startsWith("✅")) {
                        loadCurrentPage();
                        handleClearForm();
                    }
                });
            }
        });

        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> fillFormWithUser(newVal));
            }
        });

        // Hover animations
        UIAnimationUtils.applyStarRailHoverEffect(searchBtn);
        UIAnimationUtils.applyStarRailHoverEffect(clearSearchBtn);
        UIAnimationUtils.applyStarRailHoverEffect(addBtn);
        UIAnimationUtils.applyStarRailHoverEffect(updateBtn);
        UIAnimationUtils.applyStarRailHoverEffect(deleteBtn);
        UIAnimationUtils.applyStarRailHoverEffect(clearFormBtn);
        UIAnimationUtils.applyStarRailHoverEffect(prevPageBtn);
        UIAnimationUtils.applyStarRailHoverEffect(nextPageBtn);

        model.connectedProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal && model.isAdmin()) {
                loadCurrentPage();
            } else {
                usersTable.getItems().clear();
            }
        });

        if (model.connectedProperty().get() && model.isAdmin()) {
            loadCurrentPage();
        }
    }

    private void loadCurrentPage() {
        if (model.connectedProperty().get()) {
            model.requestUserFindAll(currentPage, PAGE_SIZE);
        }
    }

    private void updatePaginationUI() {
        pageLabel.setText("Trang " + currentPage + " / " + Math.max(1, totalPages));
        prevPageBtn.setDisable(currentPage <= 1);
        nextPageBtn.setDisable(currentPage >= totalPages);
    }

    @FXML
    private void handlePrevPage() {
        if (currentPage > 1) {
            currentPage--;
            loadCurrentPage();
        }
    }

    @FXML
    private void handleNextPage() {
        if (currentPage < totalPages) {
            currentPage++;
            loadCurrentPage();
        }
    }

    @FXML
    private void handleSearch() {
        String keyword = searchKeyword.getText().trim();
        if (model.connectedProperty().get()) {
            model.requestUserSearch(keyword);
        }
    }

    @FXML
    private void handleClearSearch() {
        searchKeyword.clear();
        currentPage = 1;
        loadCurrentPage();
    }

    private void fillFormWithUser(UserDTO user) {
        idInput.setText(String.valueOf(user.getId()));
        usernameInput.setText(user.getUsername());
        usernameInput.setEditable(false);
        passwordInput.clear(); // Leave clear to prompt "optional change"
        passwordInput.setPromptText("Bỏ trống để giữ nguyên mật khẩu...");
        emailInput.setText(user.getEmail());
        phoneInput.setText(user.getPhone());
        roleInput.setValue(user.getRole());
        gemsInput.setText(String.valueOf(user.getGems()));
        levelInput.setText(String.valueOf(user.getAccountLevel()));
        powerInput.setText(String.valueOf(user.getPowerRating()));
        statusInput.setValue(user.getStatus() != null ? user.getStatus() : "ACTIVE");

        addBtn.setDisable(true);
        updateBtn.setDisable(false);
        deleteBtn.setDisable(false);
        crudFeedbackLabel.setText("");
    }

    @FXML
    private void handleClearForm() {
        idInput.clear();
        usernameInput.clear();
        usernameInput.setEditable(true);
        passwordInput.clear();
        passwordInput.setPromptText("Nhập mật khẩu...");
        emailInput.clear();
        phoneInput.clear();
        roleInput.setValue("USER");
        gemsInput.setText("0");
        levelInput.setText("1");
        powerInput.setText("0");
        statusInput.setValue("ACTIVE");

        addBtn.setDisable(false);
        updateBtn.setDisable(true);
        deleteBtn.setDisable(true);
        usersTable.getSelectionModel().clearSelection();
        crudFeedbackLabel.setText("");
    }

    @FXML
    private void handleCreateUser() {
        Map<String, Object> map = validateAndCollectInputs(true);
        if (map != null) {
            crudFeedbackLabel.setText("Đang gửi yêu cầu tạo...");
            model.requestUserCreate(map);
        }
    }

    @FXML
    private void handleUpdateUser() {
        Map<String, Object> map = validateAndCollectInputs(false);
        if (map != null) {
            crudFeedbackLabel.setText("Đang gửi yêu cầu cập nhật...");
            model.requestUserUpdate(map);
        }
    }

    @FXML
    private void handleDeleteUser() {
        String idStr = idInput.getText().trim();
        if (idStr.isEmpty()) return;

        try {
            int userId = Integer.parseInt(idStr);
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Xác nhận xoá");
            alert.setHeaderText("Xoá tài khoản: " + usernameInput.getText());
            alert.setContentText("Bạn có chắc chắn muốn xoá tài khoản người chơi này? Tất cả thẻ đã sở hữu và đội hình liên quan cũng sẽ bị xoá.");

            DialogPane dialogPane = alert.getDialogPane();
            dialogPane.getStylesheets().add(getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm());
            dialogPane.getStyleClass().add("glass-panel");

            alert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    crudFeedbackLabel.setText("Đang gửi yêu cầu xoá...");
                    model.requestUserDelete(userId);
                }
            });
        } catch (Exception ignored) {}
    }

    private Map<String, Object> validateAndCollectInputs(boolean isCreate) {
        String username = usernameInput.getText().trim();
        String password = passwordInput.getText();
        String email = emailInput.getText().trim();
        String phone = phoneInput.getText().trim();
        String role = roleInput.getValue();
        String gemsStr = gemsInput.getText().trim();
        String lvlStr = levelInput.getText().trim();
        String pwrStr = powerInput.getText().trim();
        String status = statusInput.getValue();

        if (username.isEmpty() || email.isEmpty() || phone.isEmpty() || role == null || status == null) {
            showError("Vui lòng điền đầy đủ các trường bắt buộc.");
            return null;
        }

        if (isCreate && password.isEmpty()) {
            showError("Tạo tài khoản mới bắt buộc phải điền mật khẩu.");
            return null;
        }

        int gems, level, power;
        try {
            gems = Integer.parseInt(gemsStr);
            level = Integer.parseInt(lvlStr);
            power = Integer.parseInt(pwrStr);
            if (gems < 0 || level <= 0 || power < 0) {
                showError("Gems, cấp độ, sức mạnh không được âm.");
                return null;
            }
        } catch (NumberFormatException e) {
            showError("Gems, cấp độ, sức mạnh phải là số nguyên hợp lệ.");
            return null;
        }

        Map<String, Object> map = new HashMap<>();
        if (!isCreate) {
            map.put("id", Integer.parseInt(idInput.getText().trim()));
        }
        map.put("username", username);
        if (!password.isEmpty()) {
            map.put("password", password);
        }
        map.put("email", email);
        map.put("phone", phone);
        map.put("role", role);
        map.put("gems", gems);
        map.put("accountLevel", level);
        map.put("powerRating", power);
        map.put("status", status);
        return map;
    }

    private void showError(String msg) {
        crudFeedbackLabel.setText("❌ " + msg);
        crudFeedbackLabel.setStyle("-fx-text-fill: #ff4444; -fx-font-weight: bold;");
    }
}
