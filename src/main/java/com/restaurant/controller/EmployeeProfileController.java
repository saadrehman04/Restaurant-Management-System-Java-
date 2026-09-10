package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class EmployeeProfileController {
    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextArea addressArea;
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    
    private int userId;

    public void initialize(int userId) {
        this.userId = userId;
        loadProfileData();
    }

    private void loadProfileData() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT e.*, u.email FROM Employee e " +
                          "JOIN User u ON e.UserID = u.UserID " +
                          "WHERE e.UserID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    nameField.setText(rs.getString("name"));
                    emailField.setText(rs.getString("email"));
                    phoneField.setText(rs.getString("phone"));
                    addressArea.setText(rs.getString("address"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load profile data", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleUpdateProfile() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String phone = phoneField.getText().trim();
        String address = addressArea.getText().trim();

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            showAlert("Error", "Please fill in all fields", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Update User table
            String userQuery = "UPDATE User SET email = ? WHERE UserID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(userQuery)) {
                pstmt.setString(1, email);
                pstmt.setInt(2, userId);
                pstmt.executeUpdate();
            }

            // Update Employee table
            String employeeQuery = "UPDATE Employee SET name = ?, phone = ?, address = ? WHERE UserID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(employeeQuery)) {
                pstmt.setString(1, name);
                pstmt.setString(2, phone);
                pstmt.setString(3, address);
                pstmt.setInt(4, userId);
                pstmt.executeUpdate();
            }

            showAlert("Success", "Profile updated successfully", Alert.AlertType.INFORMATION);
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update profile", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleChangePassword() {
        String currentPassword = currentPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (currentPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            showAlert("Error", "Please fill in all password fields", Alert.AlertType.ERROR);
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            showAlert("Error", "New passwords do not match", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Verify current password
            String query = "SELECT password FROM User WHERE UserID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next() && BCrypt.checkpw(currentPassword, rs.getString("password"))) {
                    // Update password
                    String updateQuery = "UPDATE User SET password = ? WHERE UserID = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                        updateStmt.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt()));
                        updateStmt.setInt(2, userId);
                        updateStmt.executeUpdate();
                        
                        showAlert("Success", "Password changed successfully", Alert.AlertType.INFORMATION);
                        clearPasswordFields();
                    }
                } else {
                    showAlert("Error", "Current password is incorrect", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not change password", Alert.AlertType.ERROR);
        }
    }

    private void clearPasswordFields() {
        currentPasswordField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
} 