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

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CheckoutController {
    @FXML private TableView<CartItem> itemsTable;
    @FXML private TableColumn<CartItem, String> itemNameColumn;
    @FXML private TableColumn<CartItem, Integer> quantityColumn;
    @FXML private TableColumn<CartItem, Double> priceColumn;
    @FXML private Label totalLabel;
    
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private TextField cardNumberField;
    @FXML private TextField expiryDateField;
    @FXML private PasswordField cvvField;
    
    @FXML private TextArea addressArea;
    @FXML private TextField phoneField;
    @FXML private TextArea instructionsArea;
    
    private int userId;
    private int restaurantId;
    private List<CartItem> cartItems;
    private double totalAmount;

    public void initialize(int userId, int restaurantId, List<CartItem> cartItems, double totalAmount) {
        this.userId = userId;
        this.restaurantId = restaurantId;
        this.cartItems = cartItems;
        this.totalAmount = totalAmount;
        
        setupTable();
        setupPaymentMethods();
        loadUserDetails();
        displayOrderSummary();
    }

    private void setupTable() {
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        
        itemsTable.setItems(FXCollections.observableArrayList(cartItems));
    }

    private void setupPaymentMethods() {
        paymentMethodCombo.getItems().addAll("Credit Card", "Debit Card");
        paymentMethodCombo.setValue("Credit Card");
    }

    private void loadUserDetails() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.phone, c.address FROM User u " +
                          "LEFT JOIN Customer c ON u.UserID = c.UserID " +
                          "WHERE u.UserID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    phoneField.setText(rs.getString("phone"));
                    addressArea.setText(rs.getString("address"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load user details", Alert.AlertType.ERROR);
        }
    }

    private void displayOrderSummary() {
        totalLabel.setText(String.format("Total: $%.2f", totalAmount));
    }

    @FXML
    private void handlePlaceOrder() {
        if (!validateForm()) {
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Create order
                int orderId = createOrder(conn);
                
                // Create order items
                createOrderItems(conn, orderId);
                
                // Create payment record
                createPayment(conn, orderId);
                
                // Create delivery record if needed
                if (addressArea.getText() != null && !addressArea.getText().trim().isEmpty()) {
                    createDelivery(conn, orderId);
                }
                
                conn.commit();
                showAlert("Success", "Order placed successfully!", Alert.AlertType.INFORMATION);
                returnToDashboard();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not place order", Alert.AlertType.ERROR);
        }
    }

    private boolean validateForm() {
        if (paymentMethodCombo.getValue() == null) {
            showAlert("Error", "Please select a payment method", Alert.AlertType.ERROR);
            return false;
        }

        if (cardNumberField.getText().trim().isEmpty() ||
            expiryDateField.getText().trim().isEmpty() ||
            cvvField.getText().trim().isEmpty()) {
            showAlert("Error", "Please fill in all payment details", Alert.AlertType.ERROR);
            return false;
        }

        if (phoneField.getText().trim().isEmpty()) {
            showAlert("Error", "Please enter your phone number", Alert.AlertType.ERROR);
            return false;
        }

        return true;
    }

    private int createOrder(Connection conn) throws SQLException {
        String query = "INSERT INTO Odr (UserID, restaurantID, OrderTime, Type) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(query, PreparedStatement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, restaurantId);
            pstmt.setTimestamp(3, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            pstmt.setString(4, addressArea.getText().trim().isEmpty() ? "dine in" : "take away");
            pstmt.executeUpdate();
            
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
            throw new SQLException("Could not get generated order ID");
        }
    }

    private void createOrderItems(Connection conn, int orderId) throws SQLException {
        String query = "INSERT INTO OrderItem (OrderID, menuItemID, quantity) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            for (CartItem item : cartItems) {
                pstmt.setInt(1, orderId);
                pstmt.setInt(2, item.getItemId());
                pstmt.setInt(3, item.getQuantity());
                pstmt.executeUpdate();
            }
        }
    }

    private void createPayment(Connection conn, int orderId) throws SQLException {
        String query = "INSERT INTO payment (OrderID, amount, paymentStatus, paymentTime) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, orderId);
            pstmt.setDouble(2, totalAmount);
            pstmt.setString(3, "paid");
            pstmt.setTimestamp(4, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            pstmt.executeUpdate();
        }
    }

    private void createDelivery(Connection conn, int orderId) throws SQLException {
        String query = "INSERT INTO Deliveries (OrderID, status, deliveryAddress, deliveryInstructions) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, orderId);
            pstmt.setString(2, "pending");
            pstmt.setString(3, addressArea.getText().trim());
            pstmt.setString(4, instructionsArea.getText().trim());
            pstmt.executeUpdate();
        }
    }

    @FXML
    private void handleCancel() {
        returnToDashboard();
    }

    private void returnToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/customer-dashboard.fxml"));
            Parent root = loader.load();
            CustomerDashboardController controller = loader.getController();
            controller.initialize(userId);
            
            Stage stage = (Stage) itemsTable.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not return to dashboard", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for cart item data model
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