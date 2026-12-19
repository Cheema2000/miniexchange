package com.miniexchange.api.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlOutParameter;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Map;

/** Calls the PL/SQL stored procedure calc_daily_trade_totals (see V2 migration). */
@Repository
public class ReportRepository {

    private final SimpleJdbcCall dailyTotalsCall;

    public ReportRepository(JdbcTemplate jdbcTemplate) {
        // Parameters are declared by hand instead of read from database metadata:
        // faster, and the Java side documents the procedure's signature.
        this.dailyTotalsCall = new SimpleJdbcCall(jdbcTemplate)
                .withProcedureName("CALC_DAILY_TRADE_TOTALS")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(
                        new SqlParameter("P_TRADE_DATE", Types.DATE),
                        new SqlOutParameter("P_TRADE_COUNT", Types.NUMERIC),
                        new SqlOutParameter("P_TOTAL_QUANTITY", Types.NUMERIC),
                        new SqlOutParameter("P_TOTAL_NOTIONAL", Types.NUMERIC),
                        new SqlOutParameter("P_LOW_PRICE", Types.NUMERIC),
                        new SqlOutParameter("P_HIGH_PRICE", Types.NUMERIC));
    }

    public DailyTradeTotals dailyTotals(LocalDate date) {
        Map<String, Object> out = dailyTotalsCall.execute(
                new MapSqlParameterSource("P_TRADE_DATE", Date.valueOf(date)));
        return new DailyTradeTotals(
                date,
                toLong(out.get("P_TRADE_COUNT")),
                toLong(out.get("P_TOTAL_QUANTITY")),
                toLong(out.get("P_TOTAL_NOTIONAL")),
                toNullableLong(out.get("P_LOW_PRICE")),
                toNullableLong(out.get("P_HIGH_PRICE")));
    }

    private static long toLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static Long toNullableLong(Object value) {
        return value == null ? null : ((Number) value).longValue();
    }

    /**
     * Totals for one UTC day. Money fields are in minor units.
     * lowPrice and highPrice are null when there were no trades that day.
     */
    public record DailyTradeTotals(
            LocalDate date,
            long tradeCount,
            long totalQuantity,
            long totalNotional,
            Long lowPrice,
            Long highPrice) {
    }
}
