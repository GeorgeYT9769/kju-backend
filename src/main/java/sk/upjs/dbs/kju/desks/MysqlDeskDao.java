package sk.upjs.dbs.kju.desks;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.sql.Statement;
import java.util.List;

public class MysqlDeskDao implements DeskDao {

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Desk> rowMapper = (rs, rowNum) -> Desk.fromResultSet(rs);

    public MysqlDeskDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Desk findById(long id) throws NotFoundException {
        var query = """
                SELECT id, branch_id, desk_number, status
                FROM desks
                WHERE id = ?
                """;
        try {
            return jdbcOperations.queryForObject(query, rowMapper, id);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Desk with id " + id + " not found");
        }
    }

    @Override
    public Desk findByBranchIdAndDeskNumber(long branchId, int deskNumber) throws NotFoundException {
        var query = """
                SELECT id, branch_id, desk_number, status
                FROM desks
                WHERE branch_id = ? AND desk_number = ?
                """;
        try {
            return jdbcOperations.queryForObject(query, rowMapper, branchId, deskNumber);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Desk " + deskNumber + " in branch " + branchId + " not found");
        }
    }

    @Override
    public List<Desk> findByBranchId(long branchId) {
        var query = """
                SELECT id, branch_id, desk_number, status
                FROM desks
                WHERE branch_id = ?
                ORDER BY desk_number
                """;
        try {
            return jdbcOperations.query(query, rowMapper, branchId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find desks for branch " + branchId, e);
        }
    }

    @Override
    public Long create(long branchId, int deskNumber) {
        var query = "INSERT INTO desks (branch_id, desk_number) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcOperations.update(connection -> {
                var statement = connection.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
                statement.setLong(1, branchId);
                statement.setInt(2, deskNumber);
                return statement;
            }, keyHolder);
            if (keyHolder.getKey() == null) {
                throw new IllegalStateException("Creating a desk did not return a generated id");
            }
            return keyHolder.getKey().longValue();
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to create desk " + deskNumber + " in branch " + branchId, e);
        }
    }

    @Override
    public void updateStatus(long id, Desk.Status status) throws NotFoundException {
        var query = "UPDATE desks SET status = ? WHERE id = ?";
        if (jdbcOperations.update(query, status.name(), id) == 0) {
            findById(id);
        }
    }

    @Override
    public void delete(long id) throws NotFoundException {
        if (jdbcOperations.update("DELETE FROM desks WHERE id = ?", id) == 0) {
            throw new NotFoundException("Desk with id " + id + " not found");
        }
    }
}