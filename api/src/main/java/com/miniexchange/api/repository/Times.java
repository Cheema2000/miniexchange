package com.miniexchange.api.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Converts between Java {@link Instant} and the database's TIMESTAMP columns.
 * The columns have no time zone, so the convention is: they always hold UTC.
 * Using LocalDateTime (not java.sql.Timestamp) keeps the value the same whatever time zone
 * the JVM runs in, including around daylight-saving changes.
 */
final class Times {

    private Times() {
    }

    static LocalDateTime toUtc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    static Instant readUtc(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDateTime.class).toInstant(ZoneOffset.UTC);
    }
}
