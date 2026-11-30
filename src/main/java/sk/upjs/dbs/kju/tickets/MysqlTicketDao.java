package sk.upjs.dbs.kju.tickets;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.sql.Date;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

public class MysqlTicketDao implements TicketDao {

    private static final String COLUMNS = """
            id, branch_id, service_id, desk_id, queue_date, session_period, ticket_number,
            status, priority, created_at, called_at, completed_at
            """;

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Ticket> rowMapper = (rs, rowNum) -> Ticket.fromResultSet(rs);

    public MysqlTicketDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Ticket findById(long id) throws NotFoundException {
        var query = "SELECT " + COLUMNS + " FROM tickets WHERE id = ?";
        try {
            return jdbcOperations.queryForObject(query, rowMapper, id);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Ticket with id " + id + " not found");
        }
    }

    @Override
    public List<Ticket> findActive() {
        var query = """
                SELECT %s
                FROM tickets
                WHERE status IN ('WAITING', 'CALLED', 'SERVING')
                ORDER BY priority DESC, created_at
                """.formatted(COLUMNS);
        try {
            return jdbcOperations.query(query, rowMapper);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find active tickets", e);
        }
    }

    @Override
    public List<Ticket> findByQueue(long branchId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod) {
        var query = """
                SELECT id, branch_id, service_id, desk_id, queue_date, session_period, ticket_number,
                       status, priority, created_at, called_at, completed_at
                FROM tickets
                WHERE branch_id = ? AND queue_date = ? AND session_period = ?
                  AND status IN ('WAITING', 'CALLED', 'SERVING')
                ORDER BY priority DESC, created_at
                """;
        try {
            return jdbcOperations.query(query, rowMapper, branchId, Date.valueOf(queueDate), sessionPeriod.name());
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find tickets for branch " + branchId, e);
        }
    }

    @Override
    public List<Ticket> findByDeskId(long deskId) {
        var query = "SELECT " + COLUMNS + " FROM tickets WHERE desk_id = ? ORDER BY created_at DESC";
        try {
            return jdbcOperations.query(query, rowMapper, deskId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find tickets for desk " + deskId, e);
        }
    }

    @Override
    public int findNextTicketNumber(long branchId, int serviceId, LocalDate queueDate,
                                    Ticket.SessionPeriod sessionPeriod) {
        var query = """
                SELECT COALESCE(MAX(ticket_number), 0) + 1
                FROM tickets
                WHERE branch_id = ? AND service_id = ? AND queue_date = ? AND session_period = ?
                """;
        try {
            Integer nextTicketNumber = jdbcOperations.queryForObject(
                    query,
                    Integer.class,
                    branchId,
                    serviceId,
                    Date.valueOf(queueDate),
                    sessionPeriod.name()
            );
            if (nextTicketNumber == null) {
                throw new IllegalStateException("Failed to calculate next ticket number");
            }
            return nextTicketNumber;
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to calculate next ticket number", e);
        }
    }

    @Override
    public Ticket create(long branchId, int serviceId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod,
                         int ticketNumber, Ticket.Priority priority) throws NotFoundException {
        var query = """
                INSERT INTO tickets (branch_id, service_id, queue_date, session_period, ticket_number, priority)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcOperations.update(connection -> {
                var statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
                statement.setLong(1, branchId);
                statement.setInt(2, serviceId);
                statement.setDate(3, Date.valueOf(queueDate));
                statement.setString(4, sessionPeriod.name());
                statement.setInt(5, ticketNumber);
                statement.setString(6, priority.name());
                return statement;
            }, keyHolder);
            if (keyHolder.getKey() == null) {
                throw new IllegalStateException("Creating a ticket did not return a generated id");
            }
            return findById(keyHolder.getKey().longValue());
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to create ticket", e);
        }
    }

    @Override
    public void callTicket(long id, long deskId) throws NotFoundException {
        var query = """
                UPDATE tickets
                SET desk_id = ?, status = 'CALLED', called_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """;
        if (jdbcOperations.update(query, deskId, id) == 0) {
            findById(id);
        }
    }

    @Override
    public void updateStatus(long id, Ticket.Status status) throws NotFoundException {
        var query = """
                UPDATE tickets
                SET status = ?,
                    called_at = CASE WHEN ? = 'CALLED' AND called_at IS NULL
                                     THEN CURRENT_TIMESTAMP ELSE called_at END,
                    completed_at = CASE WHEN ? IN ('COMPLETED', 'NO_SHOW', 'CANCELLED')
                                        AND completed_at IS NULL
                                        THEN CURRENT_TIMESTAMP ELSE completed_at END
                WHERE id = ?
                """;
        var value = status.name();
        if (jdbcOperations.update(query, value, value, value, id) == 0) {
            findById(id);
        }
    }
}