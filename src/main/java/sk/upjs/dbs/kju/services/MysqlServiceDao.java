package sk.upjs.dbs.kju.services;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import sk.upjs.dbs.kju.branches.Branch;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

public class MysqlServiceDao implements ServiceDao {

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Service> rowMapper =
            (rs, rowNum) -> Service.fromResultSet(rs, "");

    public MysqlServiceDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Service findById(Integer id) throws NotFoundException {
        var query = """
                SELECT *
                FROM services
                WHERE id = ?
                """;
        try {
            return jdbcOperations.queryForObject(query, rowMapper, id);
        } catch (Exception e) {
            throw new NotFoundException("Service with id " + id + " not found");
        }
    }

    @Override
    public Service findByName(String name) throws NotFoundException {
        var query = """
                SELECT *
                FROM services
                WHERE name = ?
                """;
        try {
            return jdbcOperations.queryForObject(query, rowMapper, name);
        } catch (Exception e) {
            throw new NotFoundException("Service with name " + name + " not found");
        }
    }

    @Override
    public Service findByPrefix(Character prefix) throws NotFoundException {
        var query = """
                SELECT *
                FROM services
                WHERE prefix = ?
                """;
        try {
            return jdbcOperations.queryForObject(query, rowMapper, prefix);
        } catch (Exception e) {
            throw new NotFoundException("Service with prefix " + prefix + " not found");
        }
    }
}
