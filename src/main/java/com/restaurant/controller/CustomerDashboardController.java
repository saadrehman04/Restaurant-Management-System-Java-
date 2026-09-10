package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CustomerDashboardController {
    @FXML private Text welcomeText;
    @FXML private StackPane contentArea;
    
    private int userId;
    private String username;

    public void initialize(int userId) {
        this.userId = userId;
        loadUserInfo();
        showProfile(); // Show profile by default
    }

    private void loadUserInfo() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT UserName FROM User WHERE UserID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    username = rs.getString("UserName");
                    welcomeText.setText("Welcome, " + username);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load user information", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void showProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/customer-profile.fxml"));
            Parent profileView = loader.load();
            CustomerProfileController controller = loader.getController();
            controller.initialize(userId);
            contentArea.getChildren().setAll(profileView);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load profile", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void showPlaceOrder() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/place-order.fxml"));
            Parent orderView = loader.load();
            PlaceOrderController controller = loader.getController();
            controller.initialize(userId);
            contentArea.getChildren().setAll(orderView);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load order page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void showMyOrders() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/my-orders.fxml"));
            Parent ordersView = loader.load();
            MyOrdersController controller = loader.getController();
            controller.initialize(userId);
            contentArea.getChildren().setAll(ordersView);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load orders", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void showFeedback() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/feedback.fxml"));
            Parent feedbackView = loader.load();
            FeedbackController controller = loader.getController();
            controller.initialize(userId);
            contentArea.getChildren().setAll(feedbackView);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load feedback page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void showComplaints() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/complaints.fxml"));
            Parent complaintsView = loader.load();
            ComplaintsController controller = loader.getController();
            controller.initialize(userId);
            contentArea.getChildren().setAll(complaintsView);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load complaints page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent loginView = loader.load();
            Stage stage = (Stage) welcomeText.getScene().getWindow();
            stage.setScene(new Scene(loginView));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not logout", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
} 