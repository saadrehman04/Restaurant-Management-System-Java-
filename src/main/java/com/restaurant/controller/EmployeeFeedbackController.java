package com.restaurant.controller;

import com.restaurant.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class EmployeeFeedbackController {
    @FXML private ComboBox<String> ratingFilter;
    @FXML private TableView<Feedback> feedbackTable;
    @FXML private TableColumn<Feedback, String> customerColumn;
    @FXML private TableColumn<Feedback, Integer> ratingColumn;
    @FXML private TableColumn<Feedback, String> commentColumn;
    @FXML private TableColumn<Feedback, String> timeColumn;
    
    @FXML private Label averageRatingLabel;
    @FXML private Label totalFeedbackLabel;
    @FXML private Label fiveStarLabel;
    @FXML private Label oneStarLabel;
    
    private int userId;
    private int restaurantId;
    private ObservableList<Feedback> feedbackList = FXCollections.observableArrayList();

    public void initialize(int userId, int restaurantId) {
        this.userId = userId;
        this.restaurantId = restaurantId;
        
        setupFilters();
        setupTableColumns();
        loadFeedback();
        updateStatistics();
    }

    private void setupFilters() {
        ratingFilter.getItems().addAll("All", "5 Stars", "4 Stars", "3 Stars", "2 Stars", "1 Star");
        ratingFilter.setValue("All");
        
        ratingFilter.setOnAction(e -> filterFeedback());
    }

    private void setupTableColumns() {
        customerColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        ratingColumn.setCellValueFactory(new PropertyValueFactory<>("rating"));
        commentColumn.setCellValueFactory(new PropertyValueFactory<>("comment"));
        timeColumn.setCellValueFactory(new PropertyValueFactory<>("time"));
    }

    private void loadFeedback() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT f.*, c.name as customerName " +
                          "FROM Feedback f " +
                          "JOIN Customer c ON f.UserID = c.UserID " +
                          "WHERE f.restaurantID = ? " +
                          "ORDER BY f.feedbackTime DESC";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, restaurantId);
                ResultSet rs = pstmt.executeQuery();
                
                feedbackList.clear();
                while (rs.next()) {
                    Feedback feedback = new Feedback(
                        rs.getString("customerName"),
                        rs.getInt("rating"),
                        rs.getString("comment"),
                        rs.getTimestamp("feedbackTime").toLocalDateTime()
                    );
                    feedbackList.add(feedback);
                }
                
                feedbackTable.setItems(feedbackList);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load feedback", Alert.AlertType.ERROR);
        }
    }

    private void filterFeedback() {
        String rating = ratingFilter.getValue();
        
        ObservableList<Feedback> filteredFeedback = FXCollections.observableArrayList();
        
        for (Feedback feedback : feedbackList) {
            if (rating.equals("All") || 
                (rating.equals("5 Stars") && feedback.getRating() == 5) ||
                (rating.equals("4 Stars") && feedback.getRating() == 4) ||
                (rating.equals("3 Stars") && feedback.getRating() == 3) ||
                (rating.equals("2 Stars") && feedback.getRating() == 2) ||
                (rating.equals("1 Star") && feedback.getRating() == 1)) {
                filteredFeedback.add(feedback);
            }
        }
        
        feedbackTable.setItems(filteredFeedback);
    }

    private void updateStatistics() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT " +
                          "AVG(rating) as avgRating, " +
                          "COUNT(*) as totalFeedback, " +
                          "SUM(CASE WHEN rating = 5 THEN 1 ELSE 0 END) as fiveStar, " +
                          "SUM(CASE WHEN rating = 1 THEN 1 ELSE 0 END) as oneStar " +
                          "FROM Feedback " +
                          "WHERE restaurantID = ?";
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, restaurantId);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    double avgRating = rs.getDouble("avgRating");
                    int totalFeedback = rs.getInt("totalFeedback");
                    int fiveStar = rs.getInt("fiveStar");
                    int oneStar = rs.getInt("oneStar");
                    
                    averageRatingLabel.setText(String.format("%.1f", avgRating));
                    totalFeedbackLabel.setText(String.valueOf(totalFeedback));
                    fiveStarLabel.setText(String.valueOf(fiveStar));
                    oneStarLabel.setText(String.valueOf(oneStar));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Could not load statistics", Alert.AlertType.ERROR);
        }
    }

    @FXML
    private void handleRefresh() {
        loadFeedback();
        updateStatistics();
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
        private String customerName;
        private int rating;
        private String comment;
        private LocalDateTime feedbackTime;

        public Feedback(String customerName, int rating, String comment, LocalDateTime feedbackTime) {
            this.customerName = customerName;
            this.rating = rating;
            this.comment = comment;
            this.feedbackTime = feedbackTime;
        }

        // Getters
        public String getCustomerName() { return customerName; }
        public int getRating() { return rating; }
        public String getComment() { return comment; }
        public String getTime() { 
            return feedbackTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); 
        }
    }
} 