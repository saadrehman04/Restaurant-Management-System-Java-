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
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MyOrdersController {
    @FXML private TableView<Order> ordersTable;
    @FXML private TableColumn<Order, Integer> orderIdColumn;
    @FXML private TableColumn<Order, String> restaurantColumn;
    @FXML private TableColumn<Order, String> orderTimeColumn;
    @FXML private TableColumn<Order, String> orderTypeColumn;
    @FXML private TableColumn<Order, Double> totalAmountColumn;
    @FXML private TableColumn<Order, String> statusColumn;
    @FXML private TableColumn<Order, Button> actionColumn;
    
    @FXML private VBox orderDetailsBox;
    @FXML private TableView<OrderItem> orderItemsTable;
    @FXML private TableColumn<OrderItem, String> itemNameColumn;
    @FXML private TableColumn<OrderItem, Integer> quantityColumn;
    @FXML private TableColumn<OrderItem, Double> priceColumn;
    @FXML private Label orderTotalLabel;
    @FXML private Button fileComplaintButton;
    
    private int userId;
    private Order selectedOrder;
    private ObservableList<Order> orders = FXCollections.observableArrayList();
    private ObservableList<OrderItem> orderItems = FXCollections.observableArrayList();

    public void initialize(int userId) {
        this.userId = userId;
        setupTableColumns();
        loadOrders();
    }

    private void setupTableColumns() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        restaurantColumn.setCellValueFactory(new PropertyValueFactory<>("restaurantName"));
        orderTimeColumn.setCellValueFactory(new PropertyValueFactory<>("orderTime"));
        orderTypeColumn.setCellValueFactory(new PropertyValueFactory<>("orderType"));
        totalAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        
        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button viewButton = new Button("View Details");
            
            {
                viewButton.setOnAction(e -> {
                    Order order = getTableView().getItems().get(getIndex());
                    showOrderDetails(order);
                });
            }
            
            @Override
            protected void updateItem(Button item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : viewButton);
            }
        });
        
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
    }

    private void loadOrders() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT o.OrderID, r.RestaurantName, o.OrderTime, o.Type, p.amount, " +
                          "CASE WHEN d.deliveryID IS NOT NULL THEN d.status ELSE 'completed' END as status " +
                          "FROM Odr o " +
                          "JOIN Restaurant r ON o.restaurantID = r.RestaurantID " +
                          "LEFT JOIN payment p ON o.OrderID = p.orderID " +
                          "LEFT JOIN Deliveries d ON o.OrderID = d.orderID " +
                          "WHERE o.UserID = ? " +
                          "ORDER BY o.OrderTime DESC";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                orders.clear();
                while (rs.next()) {
                    Order order = new Order(
                        rs.getInt("OrderID"),
                        rs.getString("RestaurantName"),
                        rs.getTimestamp("OrderTime").toLocalDateTime(),
                        rs.getString("Type"),
                        rs.getDouble("amount"),
                        rs.getString("status")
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

    private void showOrderDetails(Order order) {
        selectedOrder = order;
        loadOrderItems(order.getOrderId());
        orderDetailsBox.setVisible(true);
    }

    private void loadOrderItems(int orderId) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT mi.ItemName, oi.quantity, oi.price " +
                          "FROM OrderItem oi " +
                          "JOIN MenuItem mi ON oi.ItemID = mi.ItemID " +
                          "WHERE oi.OrderID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, orderId);
                ResultSet rs = pstmt.executeQuery();
                
                orderItems.clear();
                double total = 0;
                
                while (rs.next()) {
                    OrderItem item = new OrderItem(
                        rs.getString("ItemName"),
                        rs.getInt("quantity"),
                        rs.getDouble("price")
                    );
                    orderItems.add(item);
                    total += item.getPrice() * item.getQuantity();
                }
                
                orderItemsTable.setItems(orderItems);
                orderTotalLabel.setText(String.format("$%.2f", total));
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load order items", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleFileComplaint() {
        if (selectedOrder == null) return;
        
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/complaints.fxml"));
            Parent complaintsView = loader.load();
            ComplaintsController controller = loader.getController();
            controller.initialize(userId, selectedOrder.getOrderId());
            
            Stage stage = (Stage) ordersTable.getScene().getWindow();
            stage.setScene(new Scene(complaintsView));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not open complaints page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleCloseDetails() {
        orderDetailsBox.setVisible(false);
        selectedOrder = null;
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner classes for data models
    public static class Order {
        private int orderId;
        private String restaurantName;
        private LocalDateTime orderTime;
        private String orderType;
        private double totalAmount;
        private String status;

        public Order(int orderId, String restaurantName, LocalDateTime orderTime, 
                    String orderType, double totalAmount, String status) {
            this.orderId = orderId;
            this.restaurantName = restaurantName;
            this.orderTime = orderTime;
            this.orderType = orderType;
            this.totalAmount = totalAmount;
            this.status = status;
        }

        // Getters
        public int getOrderId() { return orderId; }
        public String getRestaurantName() { return restaurantName; }
        public String getOrderTime() { 
            return orderTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); 
        }
        public String getOrderType() { return orderType; }
        public double getTotalAmount() { return totalAmount; }
        public String getStatus() { return status; }
    }

    public static class OrderItem {
        private String itemName;
        private int quantity;
        private double price;

        public OrderItem(String itemName, int quantity, double price) {
            this.itemName = itemName;
            this.quantity = quantity;
            this.price = price;
        }

        // Getters
        public String getItemName() { return itemName; }
        public int getQuantity() { return quantity; }
        public double getPrice() { return price; }
    }
} 