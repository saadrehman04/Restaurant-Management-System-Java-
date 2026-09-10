package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class ComplaintsController {
    @FXML private ComboBox<String> orderComboBox;
    @FXML private TextArea complaintArea;
    @FXML private TableView<Complaint> previousComplaintsTable;
    @FXML private TableColumn<Complaint, Integer> orderIdColumn;
    @FXML private TableColumn<Complaint, String> restaurantColumn;
    @FXML private TableColumn<Complaint, String> complaintColumn;
    @FXML private TableColumn<Complaint, String> statusColumn;
    @FXML private TableColumn<Complaint, String> responseColumn;
    @FXML private TableColumn<Complaint, String> timeColumn;
    
    private int userId;
    private int selectedOrderId;
    private ObservableList<Complaint> previousComplaints = FXCollections.observableArrayList();
    private Map<String, Integer> orderMap = new HashMap<>();

    public void initialize(int userId) {
        this.userId = userId;
        setupTableColumns();
        loadOrders();
        loadPreviousComplaints();
    }

    public void initialize(int userId, int orderId) {
        this.userId = userId;
        this.selectedOrderId = orderId;
        setupTableColumns();
        loadOrders();
        loadPreviousComplaints();
        
        // Select the specified order in the combo box
        String orderText = String.format("Order #%d", orderId);
        orderComboBox.setValue(orderText);
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        restaurantColumn.setCellValueFactory(new PropertyValueFactory<>("restaurantName"));
        complaintColumn.setCellValueFactory(new PropertyValueFactory<>("message"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        responseColumn.setCellValueFactory(new PropertyValueFactory<>("response"));
        timeColumn.setCellValueFactory(new PropertyValueFactory<>("time"));
    }

    private void loadOrders() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.OrderID, r.RestaurantName " +
                          "FROM Odr o " +
                          "JOIN Restaurant r ON o.restaurantID = r.RestaurantID " +
                          "WHERE o.UserID = ? " +
                          "ORDER BY o.OrderTime DESC";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                orderComboBox.getItems().clear();
                orderMap.clear();
                
                while (rs.next()) {
                    int orderId = rs.getInt("OrderID");
                    String restaurantName = rs.getString("RestaurantName");
                    String orderText = String.format("Order #%d - %s", orderId, restaurantName);
                    orderComboBox.getItems().add(orderText);
                    orderMap.put(orderText, orderId);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load orders", Alert.AlertType.ERROR);
        }
    }

    private void loadPreviousComplaints() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT c.*, o.OrderID, r.RestaurantName, cr.response, cr.responseTime " +
                          "FROM Complaint c " +
                          "JOIN Odr o ON c.orderID = o.OrderID " +
                          "JOIN Restaurant r ON o.restaurantID = r.RestaurantID " +
                          "LEFT JOIN ComplaintResponse cr ON c.complaintID = cr.complaintID " +
                          "WHERE o.UserID = ? " +
                          "ORDER BY c.complaintID DESC";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                previousComplaints.clear();
                while (rs.next()) {
                    Complaint complaint = new Complaint(
                        rs.getInt("OrderID"),
                        rs.getString("RestaurantName"),
                        rs.getString("message"),
                        rs.getString("status"),
                        rs.getString("response"),
                        rs.getTimestamp("responseTime") != null ? 
                            rs.getTimestamp("responseTime").toLocalDateTime() : null
                    );
                    previousComplaints.add(complaint);
                }
                
                previousComplaintsTable.setItems(previousComplaints);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load previous complaints", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleSubmitComplaint() {
        String selectedOrder = orderComboBox.getValue();
        String complaintMessage = complaintArea.getText();

        if (selectedOrder == null || complaintMessage.trim().isEmpty()) {
            showAlert("Error", "Please select an order and enter your complaint", Alert.AlertType.ERROR);
            return;
        }

        int orderId = orderMap.get(selectedOrder);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "INSERT INTO Complaint (orderID, message, status) VALUES (?, ?, 'pending')";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, orderId);
                pstmt.setString(2, complaintMessage);
                pstmt.executeUpdate();

                showAlert("Success", "Complaint submitted successfully", Alert.AlertType.INFORMATION);
                clearForm();
                loadPreviousComplaints();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not submit complaint", Alert.AlertType.ERROR);
        }
    }

    private void clearForm() {
        orderComboBox.setValue(null);
        complaintArea.clear();
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for complaint data model
    public static class Complaint {
        private int orderId;
        private String restaurantName;
        private String message;
        private String status;
        private String response;
        private LocalDateTime responseTime;

        public Complaint(int orderId, String restaurantName, String message, 
                        String status, String response, LocalDateTime responseTime) {
            this.orderId = orderId;
            this.restaurantName = restaurantName;
            this.message = message;
            this.status = status;
            this.response = response;
            this.responseTime = responseTime;
        }

        // Getters
        public int getOrderId() { return orderId; }
        public String getRestaurantName() { return restaurantName; }
        public String getMessage() { return message; }
        public String getStatus() { return status; }
        public String getResponse() { return response; }
        public String getTime() { 
            return responseTime != null ? 
                responseTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) : 
                "No response yet"; 
        }
    }
} 