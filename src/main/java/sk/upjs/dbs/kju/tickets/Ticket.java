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
        LocalDate queueDate,
        SessionPeriod sessionPeriod,
        Integer ticketNumber,
        Status status,
        Priority priority,
        LocalDateTime createdAt,
        LocalDateTime calledAt,
        LocalDateTime completedAt
) {
    public enum SessionPeriod {
        AM,
        PM
    }

    public enum Status {
        WAITING,
        CALLED,
        SERVING,
        COMPLETED,
        NO_SHOW,
        CANCELLED
    }

    public enum Priority {
        NORMAL,
        PRIORITY
    }

    public static Ticket fromResultSet(ResultSet rs) throws SQLException {
        long deskId = rs.getLong("desk_id");
        Long nullableDeskId = rs.wasNull() ? null : deskId;
        var calledAt = rs.getTimestamp("called_at");
        var completedAt = rs.getTimestamp("completed_at");
        return new Ticket(
                rs.getLong("id"),
                rs.getLong("branch_id"),
                rs.getInt("service_id"),
                nullableDeskId,
                rs.getDate("queue_date").toLocalDate(),
                SessionPeriod.valueOf(rs.getString("session_period")),
                rs.getInt("ticket_number"),
                Status.valueOf(rs.getString("status")),
                Priority.valueOf(rs.getString("priority")),
                rs.getTimestamp("created_at").toLocalDateTime(),
                calledAt == null ? null : calledAt.toLocalDateTime(),
                completedAt == null ? null : completedAt.toLocalDateTime()
        );
    }
}