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

public class EmployeeComplaintsController {
    @FXML private TableView<Complaint> complaintsTable;
    @FXML private TableColumn<Complaint, Integer> complaintIdColumn;
    @FXML private TableColumn<Complaint, Integer> orderIdColumn;
    @FXML private TableColumn<Complaint, String> customerNameColumn;
    @FXML private TableColumn<Complaint, String> messageColumn;
    @FXML private TableColumn<Complaint, String> statusColumn;
    @FXML private TableColumn<Complaint, Button> actionColumn;

    @FXML private TextArea responseArea;
    @FXML private Button submitResponseButton;

    private int employeeId;
    private ObservableList<Complaint> complaints = FXCollections.observableArrayList();

    public void initialize(int employeeId) {
        this.employeeId = employeeId;
        setupTableColumns();
        loadComplaints();
    }

    private void setupTableColumns() {
        complaintIdColumn.setCellValueFactory(new PropertyValueFactory<>("complaintId"));
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("orderId"));
        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        messageColumn.setCellValueFactory(new PropertyValueFactory<>("message"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("actionButton"));
    }

    private void loadComplaints() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT c.complaintID, c.orderID, c.message, c.status, " +
                          "u.first_name, u.last_name, " +
                          "cr.response, cr.responseTime " +
                          "FROM Complaint c " +
                          "JOIN Odr o ON c.orderID = o.orderID " +
                          "JOIN User u ON o.userID = u.userID " +
                          "LEFT JOIN ComplaintResponse cr ON c.complaintID = cr.complaintID " +
                          "WHERE o.restaurantID = (SELECT restaurantID FROM Employee WHERE employeeID = ?) " +
                          "ORDER BY c.complaintID DESC";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                ResultSet rs = pstmt.executeQuery();

                complaints.clear();
                while (rs.next()) {
                    Complaint complaint = new Complaint(
                        rs.getInt("complaintID"),
                        rs.getInt("orderID"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getString("message"),
                        rs.getString("status"),
                        rs.getString("response"),
                        rs.getTimestamp("responseTime") != null ? 
                            rs.getTimestamp("responseTime").toLocalDateTime() : null
                    );
                    complaints.add(complaint);
                }
                complaintsTable.setItems(complaints);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load complaints", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleViewComplaint() {
        Complaint selectedComplaint = complaintsTable.getSelectionModel().getSelectedItem();
        if (selectedComplaint == null) {
            showAlert("Error", "Please select a complaint to view", Alert.AlertType.ERROR);
            return;
        }

        responseArea.setVisible(true);
        submitResponseButton.setVisible(true);
        
        if (selectedComplaint.getResponse() != null) {
            responseArea.setText(selectedComplaint.getResponse());
            responseArea.setEditable(false);
            submitResponseButton.setDisable(true);
        } else {
            responseArea.clear();
            responseArea.setEditable(true);
            submitResponseButton.setDisable(false);
        }
    }

    @FXML
    private void handleSubmitResponse() {
        Complaint selectedComplaint = complaintsTable.getSelectionModel().getSelectedItem();
        if (selectedComplaint == null) {
            showAlert("Error", "Please select a complaint to respond to", Alert.AlertType.ERROR);
            return;
        }

        String response = responseArea.getText().trim();
        if (response.isEmpty()) {
            showAlert("Error", "Please enter a response", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Insert response
                String responseQuery = "INSERT INTO ComplaintResponse (complaintID, responderID, response) VALUES (?, ?, ?)";
                try (PreparedStatement pstmt = conn.prepareStatement(responseQuery)) {
                    pstmt.setInt(1, selectedComplaint.getComplaintId());
                    pstmt.setInt(2, employeeId);
                    pstmt.setString(3, response);
                    pstmt.executeUpdate();
                }

                // Update complaint status
                String statusQuery = "UPDATE Complaint SET status = 'responded' WHERE complaintID = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(statusQuery)) {
                    pstmt.setInt(1, selectedComplaint.getComplaintId());
                    pstmt.executeUpdate();
                }

                conn.commit();
                showAlert("Success", "Response submitted successfully", Alert.AlertType.INFORMATION);
                loadComplaints();
                responseArea.setVisible(false);
                submitResponseButton.setVisible(false);
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not submit response", Alert.AlertType.ERROR);
        }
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
        private int complaintId;
        private int orderId;
        private String customerName;
        private String message;
        private String status;
        private String response;
        private LocalDateTime responseTime;
        private Button actionButton;

        public Complaint(int complaintId, int orderId, String customerName, String message,
                        String status, String response, LocalDateTime responseTime) {
            this.complaintId = complaintId;
            this.orderId = orderId;
            this.customerName = customerName;
            this.message = message;
            this.status = status;
            this.response = response;
            this.responseTime = responseTime;
            this.actionButton = new Button();
            updateActionButton();
        }

        private void updateActionButton() {
            if ("pending".equals(status)) {
                actionButton.setText("Respond");
            } else {
                actionButton.setText("View Response");
            }
        }

        // Getters
        public int getComplaintId() { return complaintId; }
        public int getOrderId() { return orderId; }
        public String getCustomerName() { return customerName; }
        public String getMessage() { return message; }
        public String getStatus() { return status; }
        public String getResponse() { return response; }
        public Button getActionButton() { return actionButton; }
    }
} 