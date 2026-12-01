package sk.upjs.dbs.kju.tickets;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record Ticket(
        Long id,
        Long branchId,
        Integer serviceId,
        Long deskId,
        Integer deskNumber,
        LocalDate queueDate,
        SessionPeriod sessionPeriod,
        Integer ticketNumber,
        boolean done,
        LocalDateTime createdAt
) {
    public enum SessionPeriod {
        AM,
        PM
    }

    public static Ticket fromResultSet(ResultSet rs) throws SQLException {
        long deskId = rs.getLong("desk_id");
        Long nullableDeskId = rs.wasNull() ? null : deskId;
        int deskNumber = rs.getInt("desk_number");
        Integer nullableDeskNumber = rs.wasNull() ? null : deskNumber;
        return new Ticket(
                rs.getLong("id"),
                rs.getLong("branch_id"),
                rs.getInt("service_id"),
                nullableDeskId,
                nullableDeskNumber,
                rs.getDate("queue_date").toLocalDate(),
                SessionPeriod.valueOf(rs.getString("session_period")),
                rs.getInt("ticket_number"),
                rs.getBoolean("done"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}