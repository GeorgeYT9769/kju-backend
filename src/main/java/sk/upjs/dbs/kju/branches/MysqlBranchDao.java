package sk.upjs.dbs.kju.branches;

import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

public class MysqlBranchDao implements BranchDao {

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Branch> rowMapper =
            (rs, rowNum) -> Branch.fromResultSet(rs, "");

    public MysqlBranchDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public Branch findByName(String name) throws NotFoundException {
        var query = """
                SELECT id AS branch_id, name, code, is_active AS active, created_at
                 FROM branches\s
                 WHERE name = ?\s
               \s""";
        try {
            return jdbcOperations.queryForObject(query, rowMapper, name);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException(String.format("Branch with name %s was not found", name));
        }
    }

    @Override
    public Branch findByCode(String code) throws NotFoundException {
        var query = """
                SELECT id AS branch_id, name, code, is_active AS active, created_at
                 FROM branches\s
                 WHERE code = ?\s
               \s""";
        try {
            return jdbcOperations.queryForObject(query, rowMapper, code);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException(String.format("Branch with code %s was not found", code));
        }
    }

    @Override
    public List<Branch> findAll() {
        var query = """
                SELECT id AS branch_id, name, code, is_active AS active, created_at
                 FROM branches\s
               \s""";
        return jdbcOperations.query(query, rowMapper);
    }

    @Override
    public Branch createBranch(Branch branch) {
        var insert = """
                INSERT INTO branches (name, code, is_active)
                VALUES (?, ?, ?)
                """;
        jdbcOperations.update(insert, branch.name(), branch.code(),
                branch.isActive() == null || branch.isActive());

        var query = """
                SELECT id AS branch_id, name, code, is_active AS active, created_at
                 FROM branches
                 WHERE code = ?
                """;
        return jdbcOperations.queryForObject(query, rowMapper, branch.code());
    }
}
