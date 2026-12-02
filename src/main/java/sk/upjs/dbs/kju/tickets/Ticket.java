package sk.upjs.dbs.kju.tickets;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record Ticket(
        String branchCode,
        String branchName,
        String serviceName,
        Character servicePrefix,
        long ticketNumber,
        String displayNumber,
        Integer deskNumber,
        LocalDate queueDate,
        SessionPeriod sessionPeriod,
        boolean called,
        boolean done,
        LocalDateTime createdAt,
        LocalDateTime calledAt
) {
    public enum SessionPeriod {
        AM,
        PM
    }

    public static Ticket fromResultSet(ResultSet rs) throws SQLException {
        int deskNumber = rs.getInt("desk_number");
        Integer nullableDeskNumber = rs.wasNull() ? null : deskNumber;
        var servicePrefix = rs.getString("service_prefix").charAt(0);
        var ticketNumber = rs.getLong("ticket_number");
        var calledAtTimestamp = rs.getTimestamp("called_at");
        LocalDateTime calledAt = calledAtTimestamp == null ? null : calledAtTimestamp.toLocalDateTime();
        return new Ticket(
                rs.getString("branch_code"),
                rs.getString("branch_name"),
                rs.getString("service_name"),
                servicePrefix,
                ticketNumber,
                "%s%03d".formatted(servicePrefix, ticketNumber),
                nullableDeskNumber,
                rs.getDate("queue_date").toLocalDate(),
                SessionPeriod.valueOf(rs.getString("session_period")),
                calledAt != null,
                rs.getBoolean("done"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                calledAt
        );
    }
}