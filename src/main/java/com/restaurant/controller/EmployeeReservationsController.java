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

public class EmployeeReservationsController {
    @FXML private TableView<Reservation> reservationsTable;
    @FXML private TableColumn<Reservation, Integer> reservationIdColumn;
    @FXML private TableColumn<Reservation, String> customerNameColumn;
    @FXML private TableColumn<Reservation, Integer> tableNumberColumn;
    @FXML private TableColumn<Reservation, String> reservationTimeColumn;
    @FXML private TableColumn<Reservation, String> statusColumn;
    @FXML private TableColumn<Reservation, Button> actionColumn;

    private int employeeId;
    private ObservableList<Reservation> reservations = FXCollections.observableArrayList();

    public void initialize(int employeeId) {
        this.employeeId = employeeId;
        setupTableColumns();
        loadReservations();
    }

    private void setupTableColumns() {
        reservationIdColumn.setCellValueFactory(new PropertyValueFactory<>("reservationId"));
        customerNameColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        tableNumberColumn.setCellValueFactory(new PropertyValueFactory<>("tableNumber"));
        reservationTimeColumn.setCellValueFactory(new PropertyValueFactory<>("reservationTime"));
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        actionColumn.setCellValueFactory(new PropertyValueFactory<>("actionButton"));
    }

    private void loadReservations() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT r.reservationID, r.reservationTime, r.status, " +
                          "t.tableID, t.Capacity, " +
                          "u.first_name, u.last_name " +
                          "FROM reservation r " +
                          "JOIN tbl t ON r.tableID = t.tableID " +
                          "JOIN Odr o ON r.reservationID = o.reservationID " +
                          "JOIN User u ON o.userID = u.userID " +
                          "WHERE t.restaurantID = (SELECT restaurantID FROM Employee WHERE employeeID = ?) " +
                          "ORDER BY r.reservationTime DESC";

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, employeeId);
                ResultSet rs = pstmt.executeQuery();

                reservations.clear();
                while (rs.next()) {
                    Reservation reservation = new Reservation(
                        rs.getInt("reservationID"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getInt("tableID"),
                        rs.getInt("Capacity"),
                        rs.getTimestamp("reservationTime").toLocalDateTime(),
                        rs.getString("status")
                    );
                    reservations.add(reservation);
                }
                reservationsTable.setItems(reservations);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load reservations", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleUpdateReservationStatus() {
        Reservation selectedReservation = reservationsTable.getSelectionModel().getSelectedItem();
        if (selectedReservation == null) {
            showAlert("Error", "Please select a reservation to update", Alert.AlertType.ERROR);
            return;
        }

        if (!"pending".equals(selectedReservation.getStatus())) {
            showAlert("Error", "This reservation cannot be updated", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE reservation SET status = 'confirmed' WHERE reservationID = ? AND status = 'pending'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedReservation.getReservationId());
                
                int updated = pstmt.executeUpdate();
                if (updated > 0) {
                    showAlert("Success", "Reservation confirmed successfully", Alert.AlertType.INFORMATION);
                    loadReservations();
                } else {
                    showAlert("Error", "Could not confirm reservation", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not update reservation status", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleCancelReservation() {
        Reservation selectedReservation = reservationsTable.getSelectionModel().getSelectedItem();
        if (selectedReservation == null) {
            showAlert("Error", "Please select a reservation to cancel", Alert.AlertType.ERROR);
            return;
        }

        if ("cancelled".equals(selectedReservation.getStatus())) {
            showAlert("Error", "This reservation is already cancelled", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE reservation SET status = 'cancelled' WHERE reservationID = ? AND status != 'cancelled'";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, selectedReservation.getReservationId());
                
                int updated = pstmt.executeUpdate();
                if (updated > 0) {
                    showAlert("Success", "Reservation cancelled successfully", Alert.AlertType.INFORMATION);
                    loadReservations();
                } else {
                    showAlert("Error", "Could not cancel reservation", Alert.AlertType.ERROR);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not cancel reservation", Alert.AlertType.ERROR);
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for reservation data model
    public static class Reservation {
        private int reservationId;
        private String customerName;
        private int tableNumber;
        private int capacity;
        private LocalDateTime reservationTime;
        private String status;
        private Button actionButton;

        public Reservation(int reservationId, String customerName, int tableNumber, 
                         int capacity, LocalDateTime reservationTime, String status) {
            this.reservationId = reservationId;
            this.customerName = customerName;
            this.tableNumber = tableNumber;
            this.capacity = capacity;
            this.reservationTime = reservationTime;
            this.status = status;
            this.actionButton = new Button();
            updateActionButton();
        }

        private void updateActionButton() {
            if ("pending".equals(status)) {
                actionButton.setText("Confirm");
            } else if ("confirmed".equals(status)) {
                actionButton.setText("Cancel");
            } else {
                actionButton.setText(status);
                actionButton.setDisable(true);
            }
        }

        // Getters
        public int getReservationId() { return reservationId; }
        public String getCustomerName() { return customerName; }
        public int getTableNumber() { return tableNumber; }
        public String getReservationTime() { 
            return reservationTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        public String getStatus() { return status; }
        public Button getActionButton() { return actionButton; }
    }
} 