package com.finance.dao.jdbc;

import com.finance.dao.CategoryDao;
import com.finance.db.ConnectionFactory;
import com.finance.exception.DataAccessException;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Category;
import com.finance.model.TransactionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryDao implements CategoryDao {

    private static final String INSERT =
            "INSERT INTO categories (user_id, name, type) VALUES (?, ?, ?)";
    private static final String SELECT_BY_ID =
            "SELECT id, user_id, name, type FROM categories WHERE id = ?";
    private static final String SELECT_BY_USER =
            "SELECT id, user_id, name, type FROM categories WHERE user_id = ? ORDER BY name";
    private static final String UPDATE =
            "UPDATE categories SET name = ?, type = ? WHERE id = ?";
    private static final String DELETE =
            "DELETE FROM categories WHERE id = ?";

    private final ConnectionFactory connectionFactory;

    public JdbcCategoryDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Category create(Category category) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, category.userId());
            ps.setString(2, category.name());
            ps.setString(3, category.type().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Category(keys.getLong(1), category.userId(), category.name(), category.type());
                }
                throw new DataAccessException("Category was inserted but no id was returned", null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot create category", e);
        }
    }

    @Override
    public Optional<Category> findById(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot find category, id=" + id, e);
        }
    }

    @Override
    public List<Category> findByUserId(long userId) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_USER)) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Category> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load categories of user " + userId, e);
        }
    }

    @Override
    public void update(Category category) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE)) {
            ps.setString(1, category.name());
            ps.setString(2, category.type().name());
            ps.setLong(3, category.id());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Category", category.id());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update category, id=" + category.id(), e);
        }
    }

    @Override
    public void delete(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Category", id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete category, id=" + id, e);
        }
    }

    private static final String DELETE_BY_USER = "DELETE FROM categories WHERE user_id = ?";

    @Override
    public void deleteByUser(long userId) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE_BY_USER)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete categories of user " + userId, e);
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("name"),
                TransactionType.valueOf(rs.getString("type")));
    }
}