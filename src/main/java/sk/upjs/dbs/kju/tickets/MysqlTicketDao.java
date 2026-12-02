package sk.upjs.dbs.kju.tickets;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;

public class MysqlTicketDao implements TicketDao {

    private static final String COLUMNS = """
            b.code AS branch_code, b.name AS branch_name,
            s.name AS service_name, s.prefix AS service_prefix,
            d.desk_number AS desk_number, t.queue_date, t.session_period,
            t.ticket_number, t.done, t.created_at, t.called_at
            """;

    private static final String FROM = """
            FROM tickets t
            JOIN branches b ON t.branch_id = b.id
            JOIN services s ON t.service_id = s.id
            LEFT JOIN desks d ON t.desk_id = d.id
            """;

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Ticket> rowMapper = (rs, rowNum) -> Ticket.fromResultSet(rs);

    public MysqlTicketDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Ticket findByTicketNumber(String branchCode, long ticketNumber) throws NotFoundException {
        var query = "SELECT " + COLUMNS + " " + FROM
                + " WHERE b.code = ? AND t.ticket_number = ?";
        try {
            return jdbcOperations.queryForObject(query, rowMapper, branchCode, ticketNumber);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Ticket " + ticketNumber + " in branch " + branchCode + " not found");
        }
    }

    @Override
    public List<Ticket> findActive() {
        return findTickets("t.done = FALSE");
    }

    @Override
    public List<Ticket> findActiveByBranch(String branchCode) {
        return findTickets("b.code = ? AND t.done = FALSE", branchCode);
    }

    @Override
    public List<Ticket> findWaitingByBranch(String branchCode) {
        return findTickets("b.code = ? AND t.done = FALSE AND t.called_at IS NULL", branchCode);
    }

    @Override
    public List<Ticket> findByDesk(String branchCode, int deskNumber) {
        return findTickets("b.code = ? AND d.desk_number = ? AND t.done = FALSE", branchCode, deskNumber);
    }

    private List<Ticket> findTickets(String condition, Object... args) {
        var query = "SELECT " + COLUMNS + " " + FROM + " WHERE " + condition
                + " ORDER BY CASE WHEN t.called_at IS NULL THEN 0 ELSE 1 END, "
                + "CASE WHEN t.called_at IS NULL THEN t.created_at END ASC, t.called_at DESC";
        try {
            return jdbcOperations.query(query, rowMapper, args);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find tickets", e);
        }
    }

    @Override
    public Ticket create(String branchCode, char servicePrefix, LocalDate queueDate,
                         Ticket.SessionPeriod sessionPeriod) throws NotFoundException {
        var queueQuery = """
                SELECT b.id AS branch_id, s.id AS service_id
                FROM branches b
                JOIN services s ON s.prefix = ?
                WHERE b.code = ? AND b.is_active = TRUE AND s.is_active = TRUE
                """;
        QueueConfig queueConfig;
        try {
            queueConfig = jdbcOperations.queryForObject(queueQuery,
                    (rs, rowNum) -> new QueueConfig(rs.getLong("branch_id"), rs.getInt("service_id")),
                    Character.toString(servicePrefix), branchCode);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Active branch or service not found");
        }

        long ticketNumber = nextTicketNumber(branchCode);
        var insert = """
                INSERT INTO tickets (branch_id, service_id, queue_date, session_period, ticket_number)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbcOperations.update(insert, queueConfig.branchId(), queueConfig.serviceId(),
                Date.valueOf(queueDate), sessionPeriod.name(), ticketNumber);
        return findByTicketNumber(branchCode, ticketNumber);
    }

    @Override
    public boolean callTicket(String branchCode, long ticketNumber, int deskNumber) {
        var query = """
                UPDATE tickets t
                JOIN branches b ON b.id = t.branch_id
                JOIN desks d ON d.branch_id = b.id AND d.desk_number = ?
                JOIN desk_services ds ON ds.desk_id = d.id AND ds.service_id = t.service_id
                SET t.desk_id = d.id, t.called_at = CURRENT_TIMESTAMP
                WHERE b.code = ? AND t.ticket_number = ? AND t.done = FALSE AND t.called_at IS NULL
                """;
        return jdbcOperations.update(query, deskNumber, branchCode, ticketNumber) > 0;
    }

    @Override
    public boolean setDone(String branchCode, long ticketNumber, boolean done) {
        var query = """
                UPDATE tickets t
                JOIN branches b ON b.id = t.branch_id
                SET t.done = ?
                WHERE b.code = ? AND t.ticket_number = ?
                  AND (? = FALSE OR t.called_at IS NOT NULL)
                """;
        return jdbcOperations.update(query, done, branchCode, ticketNumber, done) > 0;
    }

    private long nextTicketNumber(String branchCode) throws NotFoundException {
        Long ticketNumber = jdbcOperations.execute((ConnectionCallback<Long>) connection -> {
            try (PreparedStatement update = connection.prepareStatement("""
                    UPDATE branches
                    SET last_ticket_number = LAST_INSERT_ID(last_ticket_number + 1)
                    WHERE code = ? AND is_active = TRUE
                    """)) {
                update.setString(1, branchCode);
                if (update.executeUpdate() == 0) {
                    return null;
                }
            }
            try (PreparedStatement select = connection.prepareStatement("SELECT LAST_INSERT_ID()")) {
                try (ResultSet result = select.executeQuery()) {
                    if (!result.next()) {
                        throw new IllegalStateException("Failed to allocate ticket number");
                    }
                    return result.getLong(1);
                }
            }
        });
        if (ticketNumber == null) {
            throw new NotFoundException("Active branch " + branchCode + " not found");
        }
        return ticketNumber;
    }

    private record QueueConfig(long branchId, int serviceId) {
    }
}