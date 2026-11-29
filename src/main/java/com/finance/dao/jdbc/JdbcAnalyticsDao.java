package com.finance.dao.jdbc;

import com.finance.dao.AnalyticsDao;
import com.finance.db.ConnectionFactory;
import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.exception.DataAccessException;
import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;

import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class JdbcAnalyticsDao implements AnalyticsDao {

    private static final String SUMMARY =
            "SELECT COALESCE(SUM(CASE WHEN c.type = 'INCOME' THEN t.amount END), 0) AS income, "
                    + "COALESCE(SUM(CASE WHEN c.type = 'EXPENSE' THEN t.amount END), 0) AS expense "
                    + "FROM transactions t JOIN categories c ON c.id = t.category_id "
                    + "WHERE t.user_id = ? AND t.status = ? AND t.tx_date >= ? AND t.tx_date <= ?";

    private static final String BY_CATEGORY =
            "SELECT c.id AS category_id, c.name AS category_name, SUM(t.amount) AS total, "
                    + "COUNT(*) AS cnt, AVG(t.amount) AS avg_amount "
                    + "FROM transactions t JOIN categories c ON c.id = t.category_id "
                    + "WHERE t.user_id = ? AND t.status = ? AND t.tx_date >= ? AND t.tx_date <= ? "
                    + "AND c.type = ? "
                    + "GROUP BY c.id, c.name "
                    + "ORDER BY total DESC, c.name";

    private static final String BY_MONTH =
            "SELECT EXTRACT(MONTH FROM t.tx_date) AS m, "
                    + "COALESCE(SUM(CASE WHEN c.type = 'INCOME' THEN t.amount END), 0) AS income, "
                    + "COALESCE(SUM(CASE WHEN c.type = 'EXPENSE' THEN t.amount END), 0) AS expense "
                    + "FROM transactions t JOIN categories c ON c.id = t.category_id "
                    + "WHERE t.user_id = ? AND t.status = ? AND t.tx_date >= ? AND t.tx_date <= ? "
                    + "GROUP BY EXTRACT(MONTH FROM t.tx_date) "
                    + "ORDER BY m";

    private final ConnectionFactory connectionFactory;

    public JdbcAnalyticsDao(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public PeriodSummary summary(long userId, LocalDate from, LocalDate to) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(SUMMARY)) {
            ps.setLong(1, userId);
            ps.setString(2, TransactionStatus.COMPLETED.name());
            ps.setObject(3, from);
            ps.setObject(4, to);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next(); // агрегат без GROUP BY всегда возвращает ровно одну строку
                return new PeriodSummary(
                        rs.getBigDecimal("income").setScale(2, RoundingMode.HALF_UP),
                        rs.getBigDecimal("expense").setScale(2, RoundingMode.HALF_UP));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot calculate period summary", e);
        }
    }

    @Override
    public List<CategoryTotal> totalsByCategory(long userId, LocalDate from, LocalDate to,
                                                TransactionType type) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(BY_CATEGORY)) {
            ps.setLong(1, userId);
            ps.setString(2, TransactionStatus.COMPLETED.name());
            ps.setObject(3, from);
            ps.setObject(4, to);
            ps.setString(5, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<CategoryTotal> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new CategoryTotal(
                            rs.getLong("category_id"),
                            rs.getString("category_name"),
                            rs.getBigDecimal("total").setScale(2, RoundingMode.HALF_UP),
                            rs.getLong("cnt"),
                            rs.getBigDecimal("avg_amount").setScale(2, RoundingMode.HALF_UP)));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot calculate totals by category", e);
        }
    }

    @Override
    public List<MonthTotal> totalsByMonth(long userId, LocalDate from, LocalDate to) {
        try (Connection connection = connectionFactory.getConnection();
             PreparedStatement ps = connection.prepareStatement(BY_MONTH)) {
            ps.setLong(1, userId);
            ps.setString(2, TransactionStatus.COMPLETED.name());
            ps.setObject(3, from);
            ps.setObject(4, to);
            try (ResultSet rs = ps.executeQuery()) {
                List<MonthTotal> result = new ArrayList<>();
                while (rs.next()) {
                    result.add(new MonthTotal(
                            rs.getInt("m"),
                            rs.getBigDecimal("income").setScale(2, RoundingMode.HALF_UP),
                            rs.getBigDecimal("expense").setScale(2, RoundingMode.HALF_UP)));
                }
                return result;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Cannot calculate totals by month", e);
        }
    }
}