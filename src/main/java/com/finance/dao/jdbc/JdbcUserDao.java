package com.finance.dao.jdbc;

import com.finance.dao.UserDao;
import com.finance.db.ConnectionFactory;
import com.finance.dto.UserSummary;
import com.finance.exception.DataAccessException;
import com.finance.model.Role;
import com.finance.model.User;
import com.finance.exception.EntityNotFoundException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcUserDao implements UserDao {

    private static final String INSERT =
            "INSERT INTO users (username, password_hash, salt, role) VALUES (?, ?, ?, ?)";
    private static final String SELECT_BY_ID =
            "SELECT id, username, password_hash, salt, role FROM users WHERE id = ?";
    private static final String SELECT_BY_USERNAME =
            "SELECT id, username, password_hash, salt, role FROM users WHERE username = ?";
    private static final String COUNT = "SELECT COUNT(*) FROM users";

    private final ConnectionFactory connectionFactory;

    public JdbcUserDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public User create(User user) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.username());
            ps.setString(2, user.passwordHash());
            ps.setString(3, user.salt());
            ps.setString(4, user.role().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new User(keys.getLong(1), user.username(), user.passwordHash(),
                            user.salt(), user.role());
                }
                throw new DataAccessException("User was inserted but no id was returned", null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot create user", e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot find user, id=" + id, e);
        }
    }

    @Override
    public Optional<User> findByUsername(String username) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_USERNAME)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot find user by username", e);
        }
    }

    @Override
    public long count() {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(COUNT);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot count users", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("salt"),
                Role.valueOf(rs.getString("role")));
    }

    private static final String DELETE = "DELETE FROM users WHERE id = ?";
    private static final String SUMMARIES =
            "SELECT u.id, u.username, u.role, COUNT(t.id) AS tx_count "
                    + "FROM users u LEFT JOIN transactions t ON t.user_id = u.id "
                    + "GROUP BY u.id, u.username, u.role ORDER BY u.id";

    @Override
    public void delete(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("User", id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete user, id=" + id, e);
        }
    }

    @Override
    public List<UserSummary> findAllWithTransactionCount() {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SUMMARIES);
             ResultSet rs = ps.executeQuery()) {
            List<UserSummary> result = new ArrayList<>();
            while (rs.next()) {
                result.add(new UserSummary(
                        rs.getLong("id"),
                        rs.getString("username"),
                        Role.valueOf(rs.getString("role")),
                        rs.getLong("tx_count")));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot list users", e);
        }
    }
}