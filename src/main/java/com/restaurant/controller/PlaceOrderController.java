package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PlaceOrderController {
    @FXML private ComboBox<String> restaurantComboBox;
    @FXML private ComboBox<String> sectionComboBox;
    @FXML private ComboBox<String> tagComboBox;
    @FXML private TableView<MenuItem> menuItemsTable;
    @FXML private TableColumn<MenuItem, String> itemNameColumn;
    @FXML private TableColumn<MenuItem, Double> itemPriceColumn;
    @FXML private TableColumn<MenuItem, String> itemSectionColumn;
    @FXML private TableColumn<MenuItem, String> itemTagsColumn;
    @FXML private TableColumn<MenuItem, Integer> itemQuantityColumn;
    @FXML private TableColumn<MenuItem, Button> itemAddColumn;
    
    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> cartItemNameColumn;
    @FXML private TableColumn<CartItem, Integer> cartItemQuantityColumn;
    @FXML private TableColumn<CartItem, Double> cartItemPriceColumn;
    @FXML private TableColumn<CartItem, Button> cartItemRemoveColumn;
    
    @FXML private Label totalLabel;

    private int userId;
    private int selectedRestaurantId;
    private ObservableList<MenuItem> menuItems = FXCollections.observableArrayList();
    private ObservableList<CartItem> cartItems = FXCollections.observableArrayList();
    private Map<Integer, MenuItem> menuItemMap = new HashMap<>();

    public void initialize(int userId) {
        this.userId = userId;
        setupTableColumns();
        loadRestaurants();
        setupEventHandlers();
    }

    private void setupTableColumns() {
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        itemPriceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        itemSectionColumn.setCellValueFactory(new PropertyValueFactory<>("section"));
        itemTagsColumn.setCellValueFactory(new PropertyValueFactory<>("tags"));
        itemQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        
        cartItemNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        cartItemQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        cartItemPriceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
    }

    private void loadRestaurants() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT RestaurantID, RestaurantName FROM Restaurant";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    restaurantComboBox.getItems().add(rs.getString("RestaurantName"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load restaurants", Alert.AlertType.ERROR);
        }
    }

    private void setupEventHandlers() {
        restaurantComboBox.setOnAction(e -> {
            if (restaurantComboBox.getValue() != null) {
                loadRestaurantMenu(restaurantComboBox.getValue());
            }
        });

        sectionComboBox.setOnAction(e -> filterMenuItems());
        tagComboBox.setOnAction(e -> filterMenuItems());
    }

    private void loadRestaurantMenu(String restaurantName) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Get restaurant ID
            String restaurantQuery = "SELECT RestaurantID FROM Restaurant WHERE RestaurantName = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(restaurantQuery)) {
                pstmt.setString(1, restaurantName);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    selectedRestaurantId = rs.getInt("RestaurantID");
                    
                    // Load sections
                    loadSections();
                    
                    // Load tags
                    loadTags();
                    
                    // Load menu items
                    String menuQuery = "SELECT mi.*, s.SectionName, GROUP_CONCAT(t.TagName) as Tags " +
                                     "FROM MenuItem mi " +
                                     "JOIN Menu m ON mi.MenuID = m.MenuID " +
                                     "LEFT JOIN Section s ON mi.SectionID = s.SectionID " +
                                     "LEFT JOIN menuItemTag mit ON mi.ItemID = mit.itemID " +
                                     "LEFT JOIN Tag t ON mit.tagID = t.tagID " +
                                     "WHERE m.RestaurantID = ? " +
                                     "GROUP BY mi.ItemID";
                    
                    try (PreparedStatement menuStmt = conn.prepareStatement(menuQuery)) {
                        menuStmt.setInt(1, selectedRestaurantId);
                        ResultSet menuRs = menuStmt.executeQuery();
                        
                        menuItems.clear();
                        menuItemMap.clear();
                        
                        while (menuRs.next()) {
                            MenuItem item = new MenuItem(
                                menuRs.getInt("ItemID"),
                                menuRs.getString("ItemName"),
                                menuRs.getDouble("ItemPrice"),
                                menuRs.getString("SectionName"),
                                menuRs.getString("Tags")
                            );
                            menuItems.add(item);
                            menuItemMap.put(item.getId(), item);
                        }
                        
                        menuItemsTable.setItems(menuItems);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load menu", Alert.AlertType.ERROR);
        }
    }

    private void loadSections() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT DISTINCT s.SectionName " +
                          "FROM Section s " +
                          "JOIN MenuItem mi ON s.SectionID = mi.SectionID " +
                          "JOIN Menu m ON mi.MenuID = m.MenuID " +
                          "WHERE m.RestaurantID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedRestaurantId);
                ResultSet rs = pstmt.executeQuery();
                
                sectionComboBox.getItems().clear();
                sectionComboBox.getItems().add("All Sections");
                
                while (rs.next()) {
                    sectionComboBox.getItems().add(rs.getString("SectionName"));
                }
                
                sectionComboBox.setValue("All Sections");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load sections", Alert.AlertType.ERROR);
        }
    }

    private void loadTags() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT DISTINCT t.TagName " +
                          "FROM Tag t " +
                          "JOIN menuItemTag mit ON t.TagID = mit.tagID " +
                          "JOIN MenuItem mi ON mit.itemID = mi.ItemID " +
                          "JOIN Menu m ON mi.MenuID = m.MenuID " +
                          "WHERE m.RestaurantID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedRestaurantId);
                ResultSet rs = pstmt.executeQuery();
                
                tagComboBox.getItems().clear();
                tagComboBox.getItems().add("All Tags");
                
                while (rs.next()) {
                    tagComboBox.getItems().add(rs.getString("TagName"));
                }
                
                tagComboBox.setValue("All Tags");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load tags", Alert.AlertType.ERROR);
        }
    }

    private void filterMenuItems() {
        String selectedSection = sectionComboBox.getValue();
        String selectedTag = tagComboBox.getValue();
        
        ObservableList<MenuItem> filteredItems = FXCollections.observableArrayList();
        
        for (MenuItem item : menuItems) {
            boolean sectionMatch = selectedSection.equals("All Sections") || 
                                 item.getSection().equals(selectedSection);
            boolean tagMatch = selectedTag.equals("All Tags") || 
                             (item.getTags() != null && item.getTags().contains(selectedTag));
            
            if (sectionMatch && tagMatch) {
                filteredItems.add(item);
            }
        }
        
        menuItemsTable.setItems(filteredItems);
    }

    @FXML
    private void handleCheckout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/checkout.fxml"));
            Parent root = loader.load();
            CheckoutController controller = loader.getController();
            
            // Convert cart items to the correct type
            List<CheckoutController.CartItem> convertedItems = new ArrayList<>();
            for (CartItem item : cartItems) {
                convertedItems.add(new CheckoutController.CartItem(
                    item.getItemId(),
                    item.getItemName(),
                    item.getQuantity(),
                    item.getPrice()
                ));
            }
            
            controller.initialize(userId, selectedRestaurantId, convertedItems, calculateTotal());
            
            Stage stage = (Stage) restaurantComboBox.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load checkout page", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private double calculateTotal() {
        double total = 0.0;
        for (CartItem item : cartItems) {
            total += item.getPrice() * item.getQuantity();
        }
        return total;
    }

    // Inner classes for data models
    public static class MenuItem {
        private int id;
        private String name;
        private double price;
        private String section;
        private String tags;
        private int quantity;

        public MenuItem(int id, String name, double price, String section, String tags) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.section = section;
            this.tags = tags;
            this.quantity = 1;
        }

        // Getters and setters
        public int getId() { return id; }
        public String getName() { return name; }
        public double getPrice() { return price; }
        public String getSection() { return section; }
        public String getTags() { return tags; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }

    public static class CartItem {
        private int itemId;
        private String itemName;
        private int quantity;
        private double price;

        public CartItem(int itemId, String itemName, int quantity, double price) {
            this.itemId = itemId;
            this.itemName = itemName;
            this.quantity = quantity;
            this.price = price;
        }

        // Getters
        public int getItemId() { return itemId; }
        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public double getPrice() { return price; }
    }
} 