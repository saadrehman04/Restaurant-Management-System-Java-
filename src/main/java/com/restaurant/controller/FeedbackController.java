package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.ToggleGroup;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class FeedbackController {
    @FXML private ComboBox<String> restaurantComboBox;
    @FXML private RadioButton rating1;
    @FXML private RadioButton rating2;
    @FXML private RadioButton rating3;
    @FXML private RadioButton rating4;
    @FXML private RadioButton rating5;
    @FXML private TextArea commentArea;
    @FXML private TableView<Feedback> previousFeedbackTable;
    @FXML private TableColumn<Feedback, String> restaurantColumn;
    @FXML private TableColumn<Feedback, Integer> ratingColumn;
    @FXML private TableColumn<Feedback, String> commentColumn;
    @FXML private TableColumn<Feedback, String> timeColumn;
    
    private int userId;
    private ObservableList<Feedback> previousFeedback = FXCollections.observableArrayList();
    private final ToggleGroup ratingGroup = new ToggleGroup();

    public void initialize(int userId) {
        this.userId = userId;
        setupRatingGroup();
        setupTableColumns();
        loadRestaurants();
        loadPreviousFeedback();
    }

    private void setupRatingGroup() {
        rating1.setToggleGroup(ratingGroup);
        rating2.setToggleGroup(ratingGroup);
        rating3.setToggleGroup(ratingGroup);
        rating4.setToggleGroup(ratingGroup);
        rating5.setToggleGroup(ratingGroup);
    }

    private void setupTableColumns() {
        restaurantColumn.setCellValueFactory(new PropertyValueFactory<>("restaurantName"));
        ratingColumn.setCellValueFactory(new PropertyValueFactory<>("rating"));
        commentColumn.setCellValueFactory(new PropertyValueFactory<>("comment"));
        timeColumn.setCellValueFactory(new PropertyValueFactory<>("time"));
    }

    private void loadRestaurants() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT RestaurantID, RestaurantName FROM Restaurant";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                ResultSet rs = pstmt.executeQuery();
                while (rs.next()) {
                    restaurantComboBox.getItems().add(rs.getString("RestaurantName"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load restaurants", Alert.AlertType.ERROR);
        }
    }

    private void loadPreviousFeedback() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT f.*, r.RestaurantName " +
                          "FROM Feedback f " +
                          "JOIN Restaurant r ON f.restaurantID = r.RestaurantID " +
                          "WHERE f.customerID = (SELECT CustomerID FROM Customer WHERE UserID = ?) " +
                          "ORDER BY f.time DESC";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                
                previousFeedback.clear();
                while (rs.next()) {
                    Feedback feedback = new Feedback(
                        rs.getString("RestaurantName"),
                        rs.getInt("rating"),
                        rs.getString("comment"),
                        rs.getTimestamp("time").toLocalDateTime()
                    );
                    previousFeedback.add(feedback);
                }
                
                previousFeedbackTable.setItems(previousFeedback);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load previous feedback", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleSubmitFeedback() {
        String restaurantName = restaurantComboBox.getValue();
        RadioButton selectedRating = (RadioButton) ratingGroup.getSelectedToggle();
        String comment = commentArea.getText();

        if (restaurantName == null || selectedRating == null) {
            showAlert("Error", "Please select a restaurant and provide a rating", Alert.AlertType.ERROR);
            return;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Get restaurant ID
            String restaurantQuery = "SELECT RestaurantID FROM Restaurant WHERE RestaurantName = ?";
            int restaurantId;
            try (PreparedStatement pstmt = conn.prepareStatement(restaurantQuery)) {
                pstmt.setString(1, restaurantName);
                ResultSet rs = pstmt.executeQuery();
                if (!rs.next()) {
                    showAlert("Error", "Restaurant not found", Alert.AlertType.ERROR);
                    return;
                }
                restaurantId = rs.getInt("RestaurantID");
            }

            // Get customer ID
            String customerQuery = "SELECT CustomerID FROM Customer WHERE UserID = ?";
            int customerId;
            try (PreparedStatement pstmt = conn.prepareStatement(customerQuery)) {
                pstmt.setInt(1, userId);
                ResultSet rs = pstmt.executeQuery();
                if (!rs.next()) {
                    showAlert("Error", "Customer not found", Alert.AlertType.ERROR);
                    return;
                }
                customerId = rs.getInt("CustomerID");
            }

            // Insert feedback
            String insertQuery = "INSERT INTO Feedback (customerID, restaurantID, rating, comment, time) " +
                               "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertQuery)) {
                pstmt.setInt(1, customerId);
                pstmt.setInt(2, restaurantId);
                pstmt.setInt(3, Integer.parseInt(selectedRating.getText()));
                pstmt.setString(4, comment);
                pstmt.executeUpdate();

                showAlert("Success", "Feedback submitted successfully", Alert.AlertType.INFORMATION);
                clearForm();
                loadPreviousFeedback();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not submit feedback", Alert.AlertType.ERROR);
        }
    }

    private void clearForm() {
        restaurantComboBox.setValue(null);
        ratingGroup.selectToggle(null);
        commentArea.clear();
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    // Inner class for feedback data model
    public static class Feedback {
        private String restaurantName;
        private int rating;
        private String comment;
        private LocalDateTime time;

        public Feedback(String restaurantName, int rating, String comment, LocalDateTime time) {
            this.restaurantName = restaurantName;
            this.rating = rating;
            this.comment = comment;
            this.time = time;
        }

        // Getters
        public String getRestaurantName() { return restaurantName; }
        public int getRating() { return rating; }
        public String getComment() { return comment; }
        public String getTime() { 
            return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); 
        }
    }
} 