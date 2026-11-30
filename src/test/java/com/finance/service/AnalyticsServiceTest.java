package com.finance.service;

import com.finance.dao.AnalyticsDao;
import com.finance.dto.CategoryTotal;
import com.finance.dto.MonthTotal;
import com.finance.dto.PeriodSummary;
import com.finance.dto.UserSession;
import com.finance.exception.ValidationException;
import com.finance.model.Role;
import com.finance.model.TransactionType;
import com.finance.security.AccessPolicy;
import com.finance.service.impl.AnalyticsServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsServiceTest {

    private final UserSession alice = new UserSession(1, "alice", Role.USER);

    /** База вернула данные только за март: сервис должен дополнить год до 12 месяцев. */
    private final AnalyticsDao onlyMarch = new AnalyticsDao() {
        @Override
        public PeriodSummary summary(long userId, LocalDate from, LocalDate to) {
            return new PeriodSummary(BigDecimal.ZERO, BigDecimal.ZERO);
        }

        @Override
        public List<CategoryTotal> totalsByCategory(long userId, LocalDate from, LocalDate to,
                                                    TransactionType type) {
            return List.of();
        }

        @Override
        public List<MonthTotal> totalsByMonth(long userId, LocalDate from, LocalDate to) {
            return List.of(new MonthTotal(3, new BigDecimal("100.00"), new BigDecimal("40.00")));
        }
    };

    private final AnalyticsService service = new AnalyticsServiceImpl(onlyMarch, new AccessPolicy());

    @Test
    void yearDynamicsAlwaysHasTwelveMonthsWithZerosForEmptyOnes() {
        List<MonthTotal> year = service.yearDynamics(alice, 1, 2026);

        assertEquals(12, year.size());
        assertEquals(new BigDecimal("100.00"), year.get(2).income());
        assertEquals(new BigDecimal("0.00"), year.get(0).income());
    }

    @Test
    void yearOutOfRangeIsRejected() {
        assertThrows(ValidationException.class, () -> service.yearDynamics(alice, 1, 1999));
    }
}