package com.finance.dao.jdbc;

import com.finance.dao.TransactionDao;
import com.finance.db.ConnectionFactory;
import com.finance.dto.TransactionFilter;
import com.finance.exception.DataAccessException;
import com.finance.exception.EntityNotFoundException;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTransactionDao implements TransactionDao {

    private static final String COLUMNS =
            "t.id, t.user_id, t.category_id, t.amount, t.description, t.tx_date, t.status, t.created_at";

    private static final String INSERT =
            "INSERT INTO transactions (user_id, category_id, amount, description, tx_date, status, created_at) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_BY_ID =
            "SELECT " + COLUMNS + " FROM transactions t WHERE t.id = ?";
    private static final String UPDATE =
            "UPDATE transactions SET category_id = ?, amount = ?, description = ?, tx_date = ? WHERE id = ?";
    private static final String UPDATE_STATUS =
            "UPDATE transactions SET status = ? WHERE id = ?";
    private static final String DELETE =
            "DELETE FROM transactions WHERE id = ?";

    private final ConnectionFactory connectionFactory;

    public JdbcTransactionDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Transaction create(Transaction t) {
        LocalDateTime createdAt = t.createdAt() != null ? t.createdAt() : LocalDateTime.now();
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, t.userId());
            ps.setLong(2, t.categoryId());
            ps.setBigDecimal(3, t.amount());
            ps.setString(4, t.description());
            ps.setObject(5, t.date());
            ps.setString(6, t.status().name());
            ps.setObject(7, createdAt);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return new Transaction(keys.getLong(1), t.userId(), t.categoryId(), t.amount(),
                            t.description(), t.date(), t.status(), createdAt);
                }
                throw new DataAccessException("Transaction was inserted but no id was returned", null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot create transaction", e);
        }
    }

    @Override
    public Optional<Transaction> findById(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_BY_ID)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot find transaction, id=" + id, e);
        }
    }

    @Override
    public List<Transaction> search(TransactionFilter filter) {
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNS)
                .append(" FROM transactions t JOIN categories c ON c.id = t.category_id")
                .append(" WHERE t.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(filter.userId());

        if (filter.from() != null) {
            sql.append(" AND t.tx_date >= ?");
            params.add(filter.from());
        }
        if (filter.to() != null) {
            sql.append(" AND t.tx_date <= ?");
            params.add(filter.to());
        }
        if (filter.categoryId() != null) {
            sql.append(" AND t.category_id = ?");
            params.add(filter.categoryId());
        }
        if (filter.type() != null) {
            sql.append(" AND c.type = ?");
            params.add(filter.type().name());
        }
        if (filter.status() != null) {
            sql.append(" AND t.status = ?");
            params.add(filter.status().name());
        }
        if (filter.keyword() != null && !filter.keyword().isBlank()) {
            sql.append(" AND LOWER(t.description) LIKE ?");
            params.add("%" + filter.keyword().trim().toLowerCase() + "%");
        }

        sql.append(" ORDER BY ").append(filter.sort().sql());
        sql.append(" LIMIT ? OFFSET ?");
        params.add(filter.limit());
        params.add(filter.offset());

        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot search transactions", e);
        }
    }

    @Override
    public void update(Transaction t) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE)) {
            ps.setLong(1, t.categoryId());
            ps.setBigDecimal(2, t.amount());
            ps.setString(3, t.description());
            ps.setObject(4, t.date());
            ps.setLong(5, t.id());
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Transaction", t.id());
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update transaction, id=" + t.id(), e);
        }
    }

    @Override
    public void updateStatus(long id, TransactionStatus status) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Transaction", id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot update status, id=" + id, e);
        }
    }

    @Override
    public void delete(long id) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) {
                throw new EntityNotFoundException("Transaction", id);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete transaction, id=" + id, e);
        }
    }

    private static final String DELETE_BY_USER = "DELETE FROM transactions WHERE user_id = ?";

    @Override
    public void deleteByUser(long userId) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(DELETE_BY_USER)) {
            ps.setLong(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot delete transactions of user " + userId, e);
        }
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getLong("category_id"),
                rs.getBigDecimal("amount"),
                rs.getString("description"),
                rs.getObject("tx_date", LocalDate.class),
                TransactionStatus.valueOf(rs.getString("status")),
                rs.getObject("created_at", LocalDateTime.class));
    }

    private static final String SUM_AMOUNT =
            "SELECT COALESCE(SUM(amount), 0) FROM transactions "
                    + "WHERE user_id = ? AND category_id = ? AND status = ? AND tx_date >= ? AND tx_date <= ?";

    @Override
    public BigDecimal sumAmount(long userId, long categoryId, TransactionStatus status,
                                LocalDate from, LocalDate to) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SUM_AMOUNT)) {
            ps.setLong(1, userId);
            ps.setLong(2, categoryId);
            ps.setString(3, status.name());
            ps.setObject(4, from);
            ps.setObject(5, to);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot calculate sum", e);
        }
    }

    private static final String SELECT_DUE_PLANNED =
            "SELECT " + COLUMNS + " FROM transactions t "
                    + "WHERE t.status = 'PLANNED' AND t.tx_date <= ? ORDER BY t.tx_date, t.id";

    @Override
    public List<Transaction> findDuePlanned(LocalDate today) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SELECT_DUE_PLANNED)) {
            ps.setObject(1, today);
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot load due planned transactions", e);
        }
    }
}