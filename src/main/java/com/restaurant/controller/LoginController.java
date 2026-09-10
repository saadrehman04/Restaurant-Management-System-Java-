package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Button forgotPasswordButton;

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123"; // In production, use proper password hashing

    @FXML
    private void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            showAlert("Error", "Please enter both username and password", Alert.AlertType.ERROR);
            return;
        }

        // Check for admin login
        if (username.equals(ADMIN_USERNAME) && password.equals(ADMIN_PASSWORD)) {
            loadAdminDashboard();
            return;
        }

        // Check database for user
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.*, " +
                          "CASE WHEN c.UserID IS NOT NULL THEN 'customer' " +
                          "WHEN e.UserID IS NOT NULL THEN 'employee' " +
                          "ELSE NULL END as user_type " +
                          "FROM User u " +
                          "LEFT JOIN Customer c ON u.UserID = c.UserID " +
                          "LEFT JOIN Employee e ON u.UserID = e.UserID " +
                          "WHERE u.UserName = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, username);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    String storedPassword = rs.getString("password");
                    String userType = rs.getString("user_type");

                    if (BCrypt.checkpw(password, storedPassword)) {
                        switch (userType) {
                            case "customer":
                                loadCustomerDashboard(rs.getInt("UserID"));
                                break;
                            case "employee":
                                loadEmployeeDashboard(rs.getInt("UserID"));
                                break;
                            default:
                                showAlert("Error", "Invalid user type", Alert.AlertType.ERROR);
                        }
                    } else {
                        showAlert("Error", "Invalid password", Alert.AlertType.ERROR);
                    }
                } else {
                    showAlert("Error", "User not found", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Database Error", "Could not connect to database", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleForgotPassword() {
        // TODO: Implement forgot password functionality
        showAlert("Coming Soon", "Forgot password functionality will be available soon", Alert.AlertType.INFORMATION);
    }

    private void loadCustomerDashboard(int userId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/customer-dashboard.fxml"));
            Parent root = loader.load();
            CustomerDashboardController controller = loader.getController();
            controller.initialize(userId);
            
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load customer dashboard", Alert.AlertType.ERROR);
        }
    }

    private void loadEmployeeDashboard(int userId) {
        try {
            // First, get the employee's restaurant ID and role
            int restaurantId = -1;
            String userRole = "";
            
            try (Connection conn = DatabaseConnection.getConnection()) {
                String query = "SELECT e.restaurantID, e.role FROM Employee e WHERE e.UserID = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                    pstmt.setInt(1, userId);
                    ResultSet rs = pstmt.executeQuery();
                    
                    if (rs.next()) {
                        restaurantId = rs.getInt("restaurantID");
                        userRole = rs.getString("role");
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
                showAlert("Error", "Could not load employee information", Alert.AlertType.ERROR);
                return;
            }
            
            if (restaurantId == -1) {
                showAlert("Error", "Employee is not assigned to any restaurant", Alert.AlertType.ERROR);
                return;
            }
            
            // Load the dashboard
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-dashboard.fxml"));
            Parent root = loader.load();
            EmployeeDashboardController controller = loader.getController();
            controller.initialize(userId, restaurantId, userRole);
            
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load employee dashboard", Alert.AlertType.ERROR);
        }
    }

    private void loadAdminDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin-dashboard.fxml"));
            Parent root = loader.load();
            
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Error", "Could not load admin dashboard", Alert.AlertType.ERROR);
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