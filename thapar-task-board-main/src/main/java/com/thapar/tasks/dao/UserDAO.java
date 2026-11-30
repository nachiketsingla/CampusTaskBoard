package com.thapar.tasks.dao;

import com.thapar.tasks.model.User;
import com.thapar.tasks.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class UserDAO extends BaseDAO<User> {

    @Override
    protected User mapRow(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id"), rs.getString("name"),
                        rs.getString("email"), rs.getString("skills"));
    }

    @Override
    public Optional<User> findById(int id) {
        String sql = "SELECT id, name, email, skills FROM users WHERE id = ?";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            List<User> list = mapAll(ps.executeQuery());
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } catch (SQLException e) {
            throw fail("load user", e);
        }
    }

    public boolean emailExists(String email) {
        String sql = "SELECT 1 FROM users WHERE email = ?";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            return ps.executeQuery().next();
        } catch (SQLException e) {
            throw fail("check email", e);
        }
    }

    public int count() {
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM users")) {
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw fail("count users", e);
        }
    }

    /** INSERT a new user; returns the generated id. */
    public int register(String name, String email, String password, String skills) {
        String sql = "INSERT INTO users (name, email, password_hash, skills) VALUES (?, ?, ?, ?)";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hash(password));
            ps.setString(4, skills);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            int id = keys.next() ? keys.getInt(1) : -1;
            LOG.info("Registered user " + email);
            return id;
        } catch (SQLException e) {
            throw fail("register", e);
        }
    }

    /** Returns the user if email + password match. */
    public Optional<User> login(String email, String password) {
        String sql = "SELECT id, name, email, skills FROM users WHERE email = ? AND password_hash = ?";
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, PasswordUtil.hash(password));
            List<User> list = mapAll(ps.executeQuery());
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        } catch (SQLException e) {
            throw fail("log in", e);
        }
    }
}
