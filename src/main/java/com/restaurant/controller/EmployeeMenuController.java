package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class EmployeeMenuController {
    @FXML private TableView<MenuItem> menuItemsTable;
    @FXML private TableColumn<MenuItem, Integer> itemIdColumn;
    @FXML private TableColumn<MenuItem, String> itemNameColumn;
    @FXML private TableColumn<MenuItem, Double> priceColumn;
    @FXML private TableColumn<MenuItem, String> sectionColumn;
    @FXML private TableColumn<MenuItem, String> tagsColumn;
    @FXML private TableColumn<MenuItem, Button> actionColumn;

    @FXML private ComboBox<String> sectionComboBox;
    @FXML private ComboBox<String> tagComboBox;
    @FXML private TextField itemNameField;
    @FXML private TextField priceField;
    @FXML private Button addItemButton;
    @FXML private Button editItemButton;
    @FXML private Button deleteItemButton;

    private int employeeId;
    private int restaurantId;
    private int menuId;
    private ObservableList<MenuItem> menuItems = FXCollections.observableArrayList();
    private ObservableList<String> sections = FXCollections.observableArrayList();
    private ObservableList<String> tags = FXCollections.observableArrayList();

    public void initialize(int employeeId) {
        this.employeeId = employeeId;
        loadRestaurantInfo();
        setupTableColumns();
        loadSections();
        loadTags();
        loadMenuItems();
    }

    private void loadRestaurantInfo() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT e.restaurantID, m.menuID " +
                          "FROM Employee e " +
                          "JOIN Menu m ON e.restaurantID = m.restaurantID " +
                          "WHERE e.employeeID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    restaurantId = rs.getInt("restaurantID");
                    menuId = rs.getInt("menuID");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load restaurant information", Alert.AlertType.ERROR);
        }
    }

    private void setupTableColumns() {
        itemIdColumn.setCellValueFactory(new PropertyValueFactory<>("itemId"));
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        sectionColumn.setCellValueFactory(new PropertyValueFactory<>("section"));
        tagsColumn.setCellValueFactory(new PropertyValueFactory<>("tags"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("actionButton"));
    }

    private void loadSections() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT SectionName FROM Section ORDER BY SectionName";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                ResultSet rs = pstmt.executeQuery();
                
                sections.clear();
                while (rs.next()) {
                    sections.add(rs.getString("SectionName"));
                }
                sectionComboBox.setItems(sections);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load sections", Alert.AlertType.ERROR);
        }
    }

    private void loadTags() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT TagName FROM Tag ORDER BY TagName";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                ResultSet rs = pstmt.executeQuery();
                
                tags.clear();
                while (rs.next()) {
                    tags.add(rs.getString("TagName"));
                }
                tagComboBox.setItems(tags);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load tags", Alert.AlertType.ERROR);
        }
    }

    private void loadMenuItems() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT mi.ItemID, mi.ItemName, mi.ItemPrice, " +
                          "s.SectionName, GROUP_CONCAT(t.TagName) as tags " +
                          "FROM MenuItem mi " +
                          "LEFT JOIN Section s ON mi.SectionID = s.SectionID " +
                          "LEFT JOIN menuItemTag mit ON mi.ItemID = mit.itemID " +
                          "LEFT JOIN Tag t ON mit.tagID = t.tagID " +
                          "WHERE mi.MenuID = ? " +
                          "GROUP BY mi.ItemID";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, menuId);
                ResultSet rs = pstmt.executeQuery();

                menuItems.clear();
                while (rs.next()) {
                    MenuItem item = new MenuItem(
                        rs.getInt("ItemID"),
                        rs.getString("ItemName"),
                        rs.getDouble("ItemPrice"),
                        rs.getString("SectionName"),
                        rs.getString("tags")
                    );
                    menuItems.add(item);
                }
                menuItemsTable.setItems(menuItems);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load menu items", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleAddItem() {
        String itemName = itemNameField.getText().trim();
        String priceText = priceField.getText().trim();
        String section = sectionComboBox.getValue();
        String tag = tagComboBox.getValue();

        if (itemName.isEmpty() || priceText.isEmpty()) {
            showAlert("Error", "Please fill in all required fields", Alert.AlertType.ERROR);
            return;
        }

        try {
            double price = Double.parseDouble(priceText);
            if (price <= 0) {
                showAlert("Error", "Price must be greater than 0", Alert.AlertType.ERROR);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // Insert menu item
                    String itemQuery = "INSERT INTO MenuItem (MenuID, ItemName, ItemPrice, SectionID) " +
                                     "VALUES (?, ?, ?, (SELECT SectionID FROM Section WHERE SectionName = ?))";
                    int itemId;
                    try (PreparedStatement pstmt = conn.prepareStatement(itemQuery, PreparedStatement.RETURN_GENERATED_KEYS)) {
                        pstmt.setInt(1, menuId);
                        pstmt.setString(2, itemName);
                        pstmt.setDouble(3, price);
                        pstmt.setString(4, section);
                        pstmt.executeUpdate();

                        ResultSet rs = pstmt.getGeneratedKeys();
                        if (rs.next()) {
                            itemId = rs.getInt(1);
                        } else {
                            throw new SQLException("Could not get generated item ID");
                        }
                    }

                    // Add tag if selected
                    if (tag != null && !tag.isEmpty()) {
                        String tagQuery = "INSERT INTO menuItemTag (itemID, tagID) " +
                                        "VALUES (?, (SELECT tagID FROM Tag WHERE TagName = ?))";
                        try (PreparedStatement pstmt = conn.prepareStatement(tagQuery)) {
                            pstmt.setInt(1, itemId);
                            pstmt.setString(2, tag);
                            pstmt.executeUpdate();
                        }
                    }

                    conn.commit();
                    showAlert("Success", "Menu item added successfully", Alert.AlertType.INFORMATION);
                    clearFields();
                    loadMenuItems();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        } catch (NumberFormatException e) {
            showAlert("Error", "Please enter a valid price", Alert.AlertType.ERROR);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not add menu item", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleEditItem() {
        MenuItem selectedItem = menuItemsTable.getSelectionModel().getSelectedItem();
        if (selectedItem == null) {
            showAlert("Error", "Please select an item to edit", Alert.AlertType.ERROR);
            return;
        }

        String itemName = itemNameField.getText().trim();
        String priceText = priceField.getText().trim();
        String section = sectionComboBox.getValue();
        String tag = tagComboBox.getValue();

        if (itemName.isEmpty() || priceText.isEmpty()) {
            showAlert("Error", "Please fill in all required fields", Alert.AlertType.ERROR);
            return;
        }

        try {
            double price = Double.parseDouble(priceText);
            if (price <= 0) {
                showAlert("Error", "Price must be greater than 0", Alert.AlertType.ERROR);
                return;
            }

            try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // Update menu item
                    String itemQuery = "UPDATE MenuItem SET ItemName = ?, ItemPrice = ?, " +
                                     "SectionID = (SELECT SectionID FROM Section WHERE SectionName = ?) " +
                                     "WHERE ItemID = ?";
                    try (PreparedStatement pstmt = conn.prepareStatement(itemQuery)) {
                        pstmt.setString(1, itemName);
                        pstmt.setDouble(2, price);
                        pstmt.setString(3, section);
                        pstmt.setInt(4, selectedItem.getItemId());
                        pstmt.executeUpdate();
                    }

                    // Update tag if changed
                    if (tag != null && !tag.isEmpty()) {
                        // Remove existing tags
                        String deleteTagsQuery = "DELETE FROM menuItemTag WHERE itemID = ?";
                        try (PreparedStatement pstmt = conn.prepareStatement(deleteTagsQuery)) {
                            pstmt.setInt(1, selectedItem.getItemId());
                            pstmt.executeUpdate();
                        }

                        // Add new tag
                        String tagQuery = "INSERT INTO menuItemTag (itemID, tagID) " +
                                        "VALUES (?, (SELECT tagID FROM Tag WHERE TagName = ?))";
                        try (PreparedStatement pstmt = conn.prepareStatement(tagQuery)) {
                            pstmt.setInt(1, selectedItem.getItemId());
                            pstmt.setString(2, tag);
                            pstmt.executeUpdate();
                        }
                    }

                    conn.commit();
                    showAlert("Success", "Menu item updated successfully", Alert.AlertType.INFORMATION);
                    clearFields();
                    loadMenuItems();
                } catch (SQLException e) {
                    conn.rollback();
                    throw e;
                }
            }
        } catch (NumberFormatException e) {
            showAlert("Error", "Please enter a valid price", Alert.AlertType.ERROR);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update menu item", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleDeleteItem() {
        MenuItem selectedItem = menuItemsTable.getSelectionModel().getSelectedItem();
        if (selectedItem == null) {
            showAlert("Error", "Please select an item to delete", Alert.AlertType.ERROR);
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText(null);
        confirmAlert.setContentText("Are you sure you want to delete this menu item?");
        
        if (confirmAlert.showAndWait().get() == ButtonType.OK) {
            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "DELETE FROM MenuItem WHERE ItemID = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                    pstmt.setInt(1, selectedItem.getItemId());
                    
                    int deleted = pstmt.executeUpdate();
                    if (deleted > 0) {
                        showAlert("Success", "Menu item deleted successfully", Alert.AlertType.INFORMATION);
                        loadMenuItems();
                    } else {
                        showAlert("Error", "Could not delete menu item", Alert.AlertType.ERROR);
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
                showAlert("Error", "Could not delete menu item", Alert.AlertType.ERROR);
            }
        }
    }

    private void clearFields() {
        itemNameField.clear();
        priceField.clear();
        sectionComboBox.setValue(null);
        tagComboBox.setValue(null);
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for menu item data model
    public static class MenuItem {
        private int itemId;
        private String itemName;
        private double price;
        private String section;
        private String tags;
        private Button actionButton;

        public MenuItem(int itemId, String itemName, double price, String section, String tags) {
            this.itemId = itemId;
            this.itemName = itemName;
            this.price = price;
            this.section = section;
            this.tags = tags;
            this.actionButton = new Button("Edit");
        }

        // Getters
        public int getItemId() { return itemId; }
        public String getItemName() { return itemName; }
        public double getPrice() { return price; }
        public String getSection() { return section; }
        public String getTags() { return tags; }
        public Button getActionButton() { return actionButton; }
    }
} 