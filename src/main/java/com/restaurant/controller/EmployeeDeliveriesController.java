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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class EmployeeDeliveriesController {
    @FXML private TableView<Delivery> deliveriesTable;
    @FXML private TableColumn<Delivery, Integer> orderIdColumn;
    @FXML private TableColumn<Delivery, String> customerNameColumn;
    @FXML private TableColumn<Delivery, String> addressColumn;
    @FXML private TableColumn<Delivery, String> statusColumn;
    @FXML private TableColumn<Delivery, String> orderTimeColumn;
    @FXML private TableColumn<Delivery, Button> actionColumn;

    private int employeeId;
    private ObservableList<Delivery> deliveries = FXCollections.observableArrayList();

    public void initialize(int employeeId) {
        this.employeeId = employeeId;
        setupTableColumns();
        loadDeliveries();
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        addressColumn.setCellValueFactory(new PropertyValueFactory<>("address"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        orderTimeColumn.setCellValueFactory(new PropertyValueFactory<>("orderTime"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("actionButton"));
    }

    private void loadDeliveries() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT d.deliveryID, d.orderID, d.status, d.deliveryTime, " +
                          "o.OrderTime, u.first_name, u.last_name, " +
                          "p.address, p.phone_number " +
                          "FROM Deliveries d " +
                          "JOIN Odr o ON d.orderID = o.orderID " +
                          "JOIN User u ON o.userID = u.userID " +
                          "LEFT JOIN payment p ON o.orderID = p.orderID " +
                          "WHERE d.deliveryPersonID = ? OR d.deliveryPersonID IS NULL " +
                          "ORDER BY o.OrderTime DESC";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                ResultSet rs = pstmt.executeQuery();

                deliveries.clear();
                while (rs.next()) {
                    Delivery delivery = new Delivery(
                        rs.getInt("deliveryID"),
                        rs.getInt("orderID"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getString("address"),
                        rs.getString("status"),
                        rs.getTimestamp("OrderTime").toLocalDateTime(),
                        rs.getTimestamp("deliveryTime") != null ? 
                            rs.getTimestamp("deliveryTime").toLocalDateTime() : null
                    );
                    deliveries.add(delivery);
                }
                deliveriesTable.setItems(deliveries);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load deliveries", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleAcceptDelivery() {
        Delivery selectedDelivery = deliveriesTable.getSelectionModel().getSelectedItem();
        if (selectedDelivery == null) {
            showAlert("Error", "Please select a delivery to accept", Alert.AlertType.ERROR);
            return;
        }

        if (!"pending".equals(selectedDelivery.getStatus())) {
            showAlert("Error", "This delivery is no longer available", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE Deliveries SET deliveryPersonID = ? WHERE deliveryID = ? AND status = 'pending'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                pstmt.setInt(2, selectedDelivery.getDeliveryId());
                int updated = pstmt.executeUpdate();
                
                if (updated > 0) {
                    showAlert("Success", "Delivery accepted successfully", Alert.AlertType.INFORMATION);
                    loadDeliveries();
                } else {
                    showAlert("Error", "Could not accept delivery", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not accept delivery", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleCompleteDelivery() {
        Delivery selectedDelivery = deliveriesTable.getSelectionModel().getSelectedItem();
        if (selectedDelivery == null) {
            showAlert("Error", "Please select a delivery to complete", Alert.AlertType.ERROR);
            return;
        }

        if (!"pending".equals(selectedDelivery.getStatus()) || 
            selectedDelivery.getDeliveryPersonId() != employeeId) {
            showAlert("Error", "This delivery cannot be completed", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE Deliveries SET status = 'delivered', deliveryTime = CURRENT_TIMESTAMP " +
                          "WHERE deliveryID = ? AND deliveryPersonID = ? AND status = 'pending'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedDelivery.getDeliveryId());
                pstmt.setInt(2, employeeId);
                int updated = pstmt.executeUpdate();
                
                if (updated > 0) {
                    showAlert("Success", "Delivery completed successfully", Alert.AlertType.INFORMATION);
                    loadDeliveries();
                } else {
                    showAlert("Error", "Could not complete delivery", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not complete delivery", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for delivery data model
    public static class Delivery {
        private int deliveryId;
        private int orderId;
        private String customerName;
        private String address;
        private String status;
        private LocalDateTime orderTime;
        private LocalDateTime deliveryTime;
        private int deliveryPersonId;
        private Button actionButton;

        public Delivery(int deliveryId, int orderId, String customerName, String address, 
                       String status, LocalDateTime orderTime, LocalDateTime deliveryTime) {
            this.deliveryId = deliveryId;
            this.orderId = orderId;
            this.customerName = customerName;
            this.address = address;
            this.status = status;
            this.orderTime = orderTime;
            this.deliveryTime = deliveryTime;
            this.actionButton = new Button();
            updateActionButton();
        }

        private void updateActionButton() {
            if ("pending".equals(status) && deliveryPersonId == 0) {
                actionButton.setText("Accept");
                actionButton.setOnAction(e -> {
                    // This will be handled by the controller
                });
            } else if ("pending".equals(status) && deliveryPersonId != 0) {
                actionButton.setText("Complete");
                actionButton.setOnAction(e -> {
                    // This will be handled by the controller
                });
            } else {
                actionButton.setText(status);
                actionButton.setDisable(true);
            }
        }

        // Getters
        public int getDeliveryId() { return deliveryId; }
        public int getOrderId() { return orderId; }
        public String getCustomerName() { return customerName; }
        public String getAddress() { return address; }
        public String getStatus() { return status; }
        public String getOrderTime() { 
            return orderTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        public Button getActionButton() { return actionButton; }
        public int getDeliveryPersonId() { return deliveryPersonId; }
    }
} 