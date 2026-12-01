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
            t.id, t.branch_id, t.service_id, t.desk_id, d.desk_number AS desk_number,
            t.queue_date, t.session_period, t.ticket_number, t.done, t.created_at
            """;

    private static final String FROM = "FROM tickets t LEFT JOIN desks d ON t.desk_id = d.id";

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Ticket> rowMapper = (rs, rowNum) -> Ticket.fromResultSet(rs);

    public MysqlTicketDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Ticket findById(long id) throws NotFoundException {
        var query = "SELECT " + COLUMNS + " " + FROM + " WHERE t.id = ?";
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
                %s
                WHERE t.done = FALSE
                ORDER BY t.created_at
                """.formatted(COLUMNS, FROM);
        try {
            return jdbcOperations.query(query, rowMapper);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find active tickets", e);
        }
    }

    @Override
    public List<Ticket> findByQueue(long branchId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod) {
        var query = """
                SELECT %s
                %s
                WHERE t.branch_id = ? AND t.queue_date = ? AND t.session_period = ? AND t.done = FALSE
                ORDER BY t.created_at
                """.formatted(COLUMNS, FROM);
        try {
            return jdbcOperations.query(query, rowMapper, branchId, Date.valueOf(queueDate), sessionPeriod.name());
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find tickets for branch " + branchId, e);
        }
    }

    @Override
    public List<Ticket> findByDeskId(long deskId) {
        var query = "SELECT " + COLUMNS + " " + FROM
                + " WHERE t.desk_id = ? AND t.done = FALSE ORDER BY t.created_at DESC";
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
                         int ticketNumber) throws NotFoundException {
        var query = """
                INSERT INTO tickets (branch_id, service_id, queue_date, session_period, ticket_number)
                VALUES (?, ?, ?, ?, ?)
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
    public boolean assignDesk(long id, long deskId) {
        var query = """
                UPDATE tickets
                SET desk_id = ?
                WHERE id = ? AND done = FALSE AND desk_id IS NULL
                """;
        return jdbcOperations.update(query, deskId, id) > 0;
    }

    @Override
    public void setDone(long id, boolean done) throws NotFoundException {
        if (jdbcOperations.update("UPDATE tickets SET done = ? WHERE id = ?", done, id) == 0) {
            findById(id);
        }
    }
}