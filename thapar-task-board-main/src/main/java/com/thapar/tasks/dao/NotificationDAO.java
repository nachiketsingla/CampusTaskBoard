package com.thapar.tasks.dao;

import com.thapar.tasks.exception.DataAccessException;
import com.thapar.tasks.util.DBUtil;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {
    public void create(int userId, String body) {
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "INSERT INTO notifications(user_id, body, created_at) VALUES (?, ?, ?)") ) {
            statement.setInt(1, userId);
            statement.setString(2, body);
            statement.setString(3, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not create notification", e);
        }
    }

    public List<String> unread(int userId) {
        List<String> notifications = new ArrayList<>();
        String sql = "SELECT body, created_at FROM notifications " +
                     "WHERE user_id = ? AND read_at IS NULL ORDER BY id DESC";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            ResultSet result = statement.executeQuery();
            while (result.next()) {
                notifications.add("●  " + result.getString("body") +
                                  "\n   " + result.getString("created_at"));
            }
            return notifications;
        } catch (SQLException e) {
            throw new DataAccessException("Could not load notifications", e);
        }
    }

    public void markRead(int userId) {
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                 "UPDATE notifications SET read_at = ? WHERE user_id = ? AND read_at IS NULL")) {
            statement.setString(1, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
            statement.setInt(2, userId);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not mark notifications read", e);
        }
    }
}
