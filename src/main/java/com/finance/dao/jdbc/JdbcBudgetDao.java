package com.finance.dao.jdbc;

import com.finance.dao.BudgetDao;
import com.finance.db.ConnectionFactory;
import com.finance.exception.DataAccessException;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Budget;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcBudgetDao implements BudgetDao {

    private static final String COLUMNS = "id, user_id, category_id, month_start, limit_amount";
    private static final String INSERT =
            "INSERT INTO budgets (user_id, category_id, month_start, limit_amount) VALUES (?, ?, ?, ?)";
    private static final String SELECT_ONE =
            "SELECT " + COLUMNS + " FROM budgets WHERE user_id = ? AND category_id = ? AND month_start = ?";
    private static final String SELECT_BY_MONTH =
            "SELECT " + COLUMNS + " FROM budgets WHERE user_id = ? AND month_start = ? ORDER BY category_id";
    private static final String UPDATE_LIMIT =
            "UPDATE budgets SET limit_amount = ? WHERE id = ?";

    private final ConnectionFactory connectionFactory;

    private static final String SELECT_ONE_FOR_UPDATE = SELECT_ONE + " FOR UPDATE";
    private static final String DELETE_BY_CATEGORY = "DELETE FROM budgets WHERE category_id = ?";
    private static final String DELETE_BY_USER = "DELETE FROM budgets WHERE user_id = ?";

    public JdbcBudgetDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Budget create(Budget b) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, b.userId());
            ps.setLong(2, b.categoryId());
            ps.setObject(3, b.monthStart());
            ps.setBigDecimal(4, b.limitAmount());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Budget(keys.getLong(1), b.userId(), b.categoryId(),
                            b.monthStart(), b.limitAmount());
                }
                throw new DataAccessException("Budget was inserted but no id was returned", null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot create budget", e);
        }
    }

    @Override
    public Optional<Budget> find(long userId, long categoryId, LocalDate monthStart) {
        return findOne(SELECT_ONE, userId, categoryId, monthStart);
    }

    @Override
    public Optional<Budget> findForUpdate(long userId, long categoryId, LocalDate monthStart) {
        return findOne(SELECT_ONE_FOR_UPDATE, userId, categoryId, monthStart);
    }

    private Optional<Budget> findOne(String sql, long userId, long categoryId, LocalDate monthStart) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, categoryId);
            ps.setObject(3, monthStart);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot find budget", e);
        }
    }

    @Override
    public void deleteByCategory(long categoryId) {
        executeDelete(DELETE_BY_CATEGORY, categoryId);
    }

    @Override
    public void deleteByUser(long userId) {
        executeDelete(DELETE_BY_USER, userId);
    }

    private void executeDelete(String sql, long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete budgets", e);
        }
    }

    @Override
    public List<Budget> findByUserAndMonth(long userId, LocalDate monthStart) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_MONTH)) {
            ps.setLong(1, userId);
            ps.setObject(2, monthStart);
            try (ResultSet rs = ps.executeQuery()) {
                List<Budget> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load budgets", e);
        }
    }

    @Override
    public void updateLimit(long id, BigDecimal limitAmount) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE_LIMIT)) {
            ps.setBigDecimal(1, limitAmount);
            ps.setLong(2, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Budget", id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update budget, id=" + id, e);
        }
    }

    private Budget mapRow(ResultSet rs) throws SQLException {
        return new Budget(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getLong("category_id"),
                rs.getObject("month_start", LocalDate.class),
                rs.getBigDecimal("limit_amount"));
    }
}