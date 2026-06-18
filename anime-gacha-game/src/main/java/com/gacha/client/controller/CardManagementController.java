package com.gacha.client.controller;

import com.gacha.client.model.ClientModel;
import com.gacha.client.UIAnimationUtils;
import com.gacha.common.protocol.CardData;
import com.gacha.common.protocol.CardPath;
import com.gacha.common.protocol.SpecialAbility;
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
 * Controller handles Admin Card CRUD management.
 */
public class CardManagementController {

    @FXML private TextField searchKeyword;
    @FXML private ComboBox<String> searchRarity;
    @FXML private ComboBox<String> searchPath;
    @FXML private Button searchBtn;
    @FXML private Button clearSearchBtn;

    @FXML private TableView<CardData> cardsTable;
    @FXML private TableColumn<CardData, String> colId;
    @FXML private TableColumn<CardData, String> colName;
    @FXML private TableColumn<CardData, String> colRarity;
    @FXML private TableColumn<CardData, String> colPath;
    @FXML private TableColumn<CardData, Integer> colAtk;
    @FXML private TableColumn<CardData, Integer> colDef;
    @FXML private TableColumn<CardData, Integer> colHp;
    @FXML private TableColumn<CardData, String> colAbility;

    @FXML private Button prevPageBtn;
    @FXML private Label pageLabel;
    @FXML private Button nextPageBtn;

    // Form inputs
    @FXML private TextField cardIdInput;
    @FXML private TextField nameInput;
    @FXML private ComboBox<String> rarityInput;
    @FXML private ComboBox<String> pathInput;
    @FXML private TextField atkInput;
    @FXML private TextField defInput;
    @FXML private TextField hpInput;
    @FXML private ComboBox<String> abilityInput;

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

        // 1. Initialize dropdown lists
        searchRarity.setItems(FXCollections.observableArrayList("ALL", "COMMON", "RARE", "EPIC", "LEGENDARY"));
        searchRarity.setValue("ALL");

        searchPath.setItems(FXCollections.observableArrayList("ALL", "BAO_HO", "TRU_PHU", "HUY_DIET", "HOA_HOP"));
        searchPath.setValue("ALL");

        rarityInput.setItems(FXCollections.observableArrayList("COMMON", "RARE", "EPIC", "LEGENDARY"));
        rarityInput.setValue("COMMON");

        pathInput.setItems(FXCollections.observableArrayList("BAO_HO", "TRU_PHU", "HUY_DIET", "HOA_HOP"));
        pathInput.setValue("HUY_DIET");

        abilityInput.setItems(FXCollections.observableArrayList("NONE", "BUFF", "HEAL"));
        abilityInput.setValue("NONE");

        // 2. Map TableView Columns to CardData fields
        colId.setCellValueFactory(new PropertyValueFactory<>("cardId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colRarity.setCellValueFactory(new PropertyValueFactory<>("rarity"));
        colPath.setCellValueFactory(new PropertyValueFactory<>("path"));
        colAtk.setCellValueFactory(new PropertyValueFactory<>("atk"));
        colDef.setCellValueFactory(new PropertyValueFactory<>("def"));
        colHp.setCellValueFactory(new PropertyValueFactory<>("hp"));
        colAbility.setCellValueFactory(new PropertyValueFactory<>("specialAbility"));

        // 3. Connect Model listeners
        model.cardManagementDataProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    ObservableList<CardData> obsList = FXCollections.observableArrayList();
                    for (Object item : newVal) {
                        if (item instanceof CardData) {
                            obsList.add((CardData) item);
                        }
                    }
                    cardsTable.setItems(obsList);
                });
            }
        });

        model.paginationInfoProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> {
                    Object pageVal = newVal.get("page");
                    Object totalPagesVal = newVal.get("totalPages");
                    if (pageVal instanceof Number) currentPage = ((Number) pageVal).intValue();
                    if (totalPagesVal instanceof Number) totalPages = ((Number) totalPagesVal).intValue();
                    updatePaginationUI();
                });
            }
        });

        model.crudResultMessageProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.isEmpty()) {
                Platform.runLater(() -> {
                    crudFeedbackLabel.setText(newVal);
                    if (newVal.startsWith("✅")) {
                        // Refresh data
                        loadCurrentPage();
                        handleClearForm();
                    }
                });
            }
        });

        // 4. Setup selection listener
        cardsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                Platform.runLater(() -> fillFormWithCard(newVal));
            }
        });

        // Apply Sci-Fi Hover Effects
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
                cardsTable.getItems().clear();
            }
        });

        if (model.connectedProperty().get() && model.isAdmin()) {
            loadCurrentPage();
        }
    }

    private void loadCurrentPage() {
        if (model.connectedProperty().get()) {
            model.requestCardFindAll(currentPage, PAGE_SIZE);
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
        String rarity = searchRarity.getValue();
        String path = searchPath.getValue();
        
        if (model.connectedProperty().get()) {
            model.requestCardSearch(keyword, rarity, path);
        }
    }

    @FXML
    private void handleClearSearch() {
        searchKeyword.clear();
        searchRarity.setValue("ALL");
        searchPath.setValue("ALL");
        currentPage = 1;
        loadCurrentPage();
    }

    private void fillFormWithCard(CardData card) {
        cardIdInput.setText(card.getCardId());
        cardIdInput.setEditable(false);
        nameInput.setText(card.getName());
        rarityInput.setValue(card.getRarity());
        
        if (card.getPath() != null) {
            pathInput.setValue(card.getPath().name());
        }
        atkInput.setText(String.valueOf(card.getAtk()));
        defInput.setText(String.valueOf(card.getDef()));
        hpInput.setText(String.valueOf(card.getHp()));
        
        if (card.getSpecialAbility() != null) {
            abilityInput.setValue(card.getSpecialAbility().name());
        }

        addBtn.setDisable(true);
        updateBtn.setDisable(false);
        deleteBtn.setDisable(false);
        crudFeedbackLabel.setText("");
    }

    @FXML
    private void handleClearForm() {
        cardIdInput.clear();
        cardIdInput.setEditable(true);
        nameInput.clear();
        rarityInput.setValue("COMMON");
        pathInput.setValue("HUY_DIET");
        atkInput.setText("100");
        defInput.setText("100");
        hpInput.setText("500");
        abilityInput.setValue("NONE");

        addBtn.setDisable(false);
        updateBtn.setDisable(true);
        deleteBtn.setDisable(true);
        cardsTable.getSelectionModel().clearSelection();
        crudFeedbackLabel.setText("");
    }

    @FXML
    private void handleCreateCard() {
        Map<String, Object> map = validateAndCollectInputs();
        if (map != null) {
            crudFeedbackLabel.setText("Đang gửi yêu cầu tạo...");
            model.requestCardCreate(map);
        }
    }

    @FXML
    private void handleUpdateCard() {
        Map<String, Object> map = validateAndCollectInputs();
        if (map != null) {
            crudFeedbackLabel.setText("Đang gửi yêu cầu cập nhật...");
            model.requestCardUpdate(map);
        }
    }

    @FXML
    private void handleDeleteCard() {
        String cardId = cardIdInput.getText().trim();
        if (cardId.isEmpty()) return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Xác nhận xoá");
        alert.setHeaderText("Xoá thẻ: " + nameInput.getText());
        alert.setContentText("Bạn có chắc chắn muốn xoá thẻ này khỏi hệ thống? Thao tác không thể hoàn tác.");

        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.getStylesheets().add(getClass().getResource("/com/gacha/client/css/theme.css").toExternalForm());
        dialogPane.getStyleClass().add("glass-panel");

        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                crudFeedbackLabel.setText("Đang gửi yêu cầu xoá...");
                model.requestCardDelete(cardId);
            }
        });
    }

    private Map<String, Object> validateAndCollectInputs() {
        String cardId = cardIdInput.getText().trim();
        String name = nameInput.getText().trim();
        String rarity = rarityInput.getValue();
        String path = pathInput.getValue();
        String atkStr = atkInput.getText().trim();
        String defStr = defInput.getText().trim();
        String hpStr = hpInput.getText().trim();
        String ability = abilityInput.getValue();

        if (cardId.isEmpty() || name.isEmpty() || rarity == null || path == null || ability == null) {
            showError("Vui lòng điền đầy đủ thông tin.");
            return null;
        }

        int atk, def, hp;
        try {
            atk = Integer.parseInt(atkStr);
            def = Integer.parseInt(defStr);
            hp = Integer.parseInt(hpStr);
            if (atk < 0 || def < 0 || hp <= 0) {
                showError("Chỉ số ATK, DEF phải >= 0 và HP phải > 0.");
                return null;
            }
        } catch (NumberFormatException e) {
            showError("Chỉ số ATK, DEF, HP phải là số nguyên.");
            return null;
        }

        Map<String, Object> map = new HashMap<>();
        map.put("cardId", cardId);
        map.put("name", name);
        map.put("rarity", rarity);
        map.put("path", path);
        map.put("atk", atk);
        map.put("def", def);
        map.put("hp", hp);
        map.put("specialAbility", ability);
        map.put("quantity", 1);
        return map;
    }

    private void showError(String msg) {
        crudFeedbackLabel.setText("❌ " + msg);
        crudFeedbackLabel.setStyle("-fx-text-fill: #ff4444; -fx-font-weight: bold;");
    }
}
