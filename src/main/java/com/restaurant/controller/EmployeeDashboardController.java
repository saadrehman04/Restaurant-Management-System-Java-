package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class EmployeeDashboardController {
    @FXML private Label welcomeLabel;
    @FXML private Label roleLabel;
    @FXML private Button manageMenuButton;
    @FXML private Button manageOrdersButton;
    @FXML private Button manageDeliveriesButton;
    @FXML private Button manageReservationsButton;
    @FXML private Button manageComplaintsButton;
    @FXML private Button logoutButton;

    private int userId;
    private int employeeId;
    private String role;

    public void initialize(int userId, int employeeId, String role) {
        this.userId = userId;
        this.employeeId = employeeId;
        this.role = role;
        loadEmployeeInfo();
        setupButtonVisibility();
    }

    private void loadEmployeeInfo() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.first_name, u.last_name " +
                          "FROM User u " +
                          "WHERE u.userID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    String firstName = rs.getString("first_name");
                    String lastName = rs.getString("last_name");
                    
                    welcomeLabel.setText("Welcome, " + firstName + " " + lastName);
                    roleLabel.setText("Role: " + role);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load employee information", Alert.AlertType.ERROR);
        }
    }

    private void setupButtonVisibility() {
        // Show/hide buttons based on role
        manageMenuButton.setVisible(role.equals("manager") || role.equals("chef"));
        manageOrdersButton.setVisible(true); // All employees can see orders
        manageDeliveriesButton.setVisible(role.equals("delivery"));
        manageReservationsButton.setVisible(role.equals("manager") || role.equals("waiter"));
        manageComplaintsButton.setVisible(role.equals("manager"));
    }

    @FXML
    private void handleManageMenu() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-menu.fxml"));
            Parent root = loader.load();
            EmployeeMenuController controller = loader.getController();
            controller.initialize(employeeId);
            
            Stage stage = (Stage) manageMenuButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load menu management page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleManageOrders() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-orders.fxml"));
            Parent root = loader.load();
            EmployeeOrdersController controller = loader.getController();
            controller.initialize(employeeId);
            
            Stage stage = (Stage) manageOrdersButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load orders management page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleManageDeliveries() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-deliveries.fxml"));
            Parent root = loader.load();
            EmployeeDeliveriesController controller = loader.getController();
            controller.initialize(employeeId);
            
            Stage stage = (Stage) manageDeliveriesButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load deliveries management page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleManageReservations() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-reservations.fxml"));
            Parent root = loader.load();
            EmployeeReservationsController controller = loader.getController();
            controller.initialize(employeeId);
            
            Stage stage = (Stage) manageReservationsButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load reservations management page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleManageComplaints() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/employee-complaints.fxml"));
            Parent root = loader.load();
            EmployeeComplaintsController controller = loader.getController();
            controller.initialize(employeeId);
            
            Stage stage = (Stage) manageComplaintsButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load complaints management page", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
            Parent root = loader.load();
            
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (IOException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load login page", Alert.AlertType.ERROR);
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