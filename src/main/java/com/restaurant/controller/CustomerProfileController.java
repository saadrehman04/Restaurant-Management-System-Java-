package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class CustomerProfileController {
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private DatePicker dobPicker;
    @FXML private Label loyaltyPointsLabel;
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
            String query = "SELECT u.*, c.loyaltyPoints " +
                          "FROM User u " +
                          "JOIN Customer c ON u.UserID = c.UserID " +
                          "WHERE u.UserID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    usernameField.setText(rs.getString("UserName"));
                    emailField.setText(rs.getString("email"));
                    firstNameField.setText(rs.getString("first_name"));
                    lastNameField.setText(rs.getString("last_name"));
                    
                    if (rs.getDate("dob") != null) {
                        dobPicker.setValue(rs.getDate("dob").toLocalDate());
                    }
                    
                    loyaltyPointsLabel.setText(String.valueOf(rs.getInt("loyaltyPoints")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load profile data", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleSaveChanges() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE User SET UserName = ?, email = ?, first_name = ?, last_name = ?, dob = ? " +
                          "WHERE UserID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, usernameField.getText());
                pstmt.setString(2, emailField.getText());
                pstmt.setString(3, firstNameField.getText());
                pstmt.setString(4, lastNameField.getText());
                pstmt.setDate(5, java.sql.Date.valueOf(dobPicker.getValue()));
                pstmt.setInt(6, userId);

                pstmt.executeUpdate();
                showAlert("Success", "Profile updated successfully", Alert.AlertType.INFORMATION);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update profile", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handlePasswordUpdate() {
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
            // First verify current password
            String verifyQuery = "SELECT password FROM User WHERE UserID = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(verifyQuery)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();

                if (rs.next()) {
                    String storedHash = rs.getString("password");
                    if (!BCrypt.checkpw(currentPassword, storedHash)) {
                        showAlert("Error", "Current password is incorrect", Alert.AlertType.ERROR);
                        return;
                    }

                    // Update password
                    String updateQuery = "UPDATE User SET password = ? WHERE UserID = ?";
                    try (PreparedStatement updateStmt = conn.prepareStatement(updateQuery)) {
                        String hashedPassword = BCrypt.hashpw(newPassword, BCrypt.gensalt());
                        updateStmt.setString(1, hashedPassword);
                        updateStmt.setInt(2, userId);
                        updateStmt.executeUpdate();

                        showAlert("Success", "Password updated successfully", Alert.AlertType.INFORMATION);
                        currentPasswordField.clear();
                        newPasswordField.clear();
                        confirmPasswordField.clear();
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update password", Alert.AlertType.ERROR);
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