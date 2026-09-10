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

public class EmployeeOrdersController {
    @FXML private TableView<Order> ordersTable;
    @FXML private TableColumn<Order, Integer> orderIdColumn;
    @FXML private TableColumn<Order, String> customerNameColumn;
    @FXML private TableColumn<Order, String> orderTypeColumn;
    @FXML private TableColumn<Order, String> orderTimeColumn;
    @FXML private TableColumn<Order, String> statusColumn;
    @FXML private TableColumn<Order, Button> actionColumn;

    private int employeeId;
    private ObservableList<Order> orders = FXCollections.observableArrayList();

    public void initialize(int employeeId) {
        this.employeeId = employeeId;
        setupTableColumns();
        loadOrders();
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        orderTypeColumn.setCellValueFactory(new PropertyValueFactory<>("orderType"));
        orderTimeColumn.setCellValueFactory(new PropertyValueFactory<>("orderTime"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("actionButton"));
    }

    private void loadOrders() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.orderID, o.Type, o.OrderTime, o.status, " +
                          "u.first_name, u.last_name, " +
                          "p.paymentStatus " +
                          "FROM Odr o " +
                          "JOIN User u ON o.userID = u.userID " +
                          "LEFT JOIN payment p ON o.orderID = p.orderID " +
                          "WHERE o.restaurantID = (SELECT restaurantID FROM Employee WHERE employeeID = ?) " +
                          "ORDER BY o.OrderTime DESC";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                ResultSet rs = pstmt.executeQuery();

                orders.clear();
                while (rs.next()) {
                    Order order = new Order(
                        rs.getInt("orderID"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getString("Type"),
                        rs.getTimestamp("OrderTime").toLocalDateTime(),
                        rs.getString("status"),
                        rs.getString("paymentStatus")
                    );
                    orders.add(order);
                }
                ordersTable.setItems(orders);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load orders", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleViewOrderDetails() {
        Order selectedOrder = ordersTable.getSelectionModel().getSelectedItem();
        if (selectedOrder == null) {
            showAlert("Error", "Please select an order to view details", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT mi.ItemName, oi.quantity, mi.ItemPrice " +
                          "FROM OrderItem oi " +
                          "JOIN MenuItem mi ON oi.menuItemID = mi.ItemID " +
                          "WHERE oi.orderID = ?";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedOrder.getOrderId());
                ResultSet rs = pstmt.executeQuery();

                StringBuilder details = new StringBuilder();
                details.append("Order #").append(selectedOrder.getOrderId()).append("\n\n");
                details.append("Items:\n");
                double total = 0;

                while (rs.next()) {
                    String itemName = rs.getString("ItemName");
                    int quantity = rs.getInt("quantity");
                    double price = rs.getDouble("ItemPrice");
                    double itemTotal = quantity * price;
                    total += itemTotal;

                    details.append(String.format("- %s x%d ($%.2f each) = $%.2f\n",
                        itemName, quantity, price, itemTotal));
                }

                details.append("\nTotal: $").append(String.format("%.2f", total));

                showAlert("Order Details", details.toString(), Alert.AlertType.INFORMATION);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load order details", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleUpdateOrderStatus() {
        Order selectedOrder = ordersTable.getSelectionModel().getSelectedItem();
        if (selectedOrder == null) {
            showAlert("Error", "Please select an order to update", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE Odr SET status = ? WHERE orderID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                String newStatus = "preparing".equals(selectedOrder.getStatus()) ? "ready" : "preparing";
                pstmt.setString(1, newStatus);
                pstmt.setInt(2, selectedOrder.getOrderId());
                
                int updated = pstmt.executeUpdate();
                if (updated > 0) {
                    showAlert("Success", "Order status updated successfully", Alert.AlertType.INFORMATION);
                    loadOrders();
                } else {
                    showAlert("Error", "Could not update order status", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update order status", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for order data model
    public static class Order {
        private int orderId;
        private String customerName;
        private String orderType;
        private LocalDateTime orderTime;
        private String status;
        private String paymentStatus;
        private Button actionButton;

        public Order(int orderId, String customerName, String orderType, 
                    LocalDateTime orderTime, String status, String paymentStatus) {
            this.orderId = orderId;
            this.customerName = customerName;
            this.orderType = orderType;
            this.orderTime = orderTime;
            this.status = status;
            this.paymentStatus = paymentStatus;
            this.actionButton = new Button();
            updateActionButton();
        }

        private void updateActionButton() {
            if ("preparing".equals(status)) {
                actionButton.setText("Mark Ready");
            } else if ("ready".equals(status)) {
                actionButton.setText("Mark Preparing");
            } else {
                actionButton.setText(status);
                actionButton.setDisable(true);
            }
        }

        // Getters
        public int getOrderId() { return orderId; }
        public String getCustomerName() { return customerName; }
        public String getOrderType() { return orderType; }
        public String getOrderTime() { 
            return orderTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        public String getStatus() { return status; }
        public Button getActionButton() { return actionButton; }
    }
} 