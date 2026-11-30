package sk.upjs.dbs.kju.deskservices;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import sk.upjs.dbs.kju.desks.Desk;
import sk.upjs.dbs.kju.services.Service;

import java.util.List;

public class MysqlDeskServiceDao implements DeskServiceDao {

    private final JdbcOperations jdbcOperations;

    private final RowMapper<Service> serviceRowMapper = (rs, rowNum) -> Service.fromResultSet(rs, "");
    private final RowMapper<Desk> deskRowMapper = (rs, rowNum) -> Desk.fromResultSet(rs);

    public MysqlDeskServiceDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public List<Service> findServicesByDeskId(long deskId) {
        var query = """
                SELECT s.id, s.name, s.prefix, s.is_active
                FROM desk_services ds
                JOIN services s ON s.id = ds.service_id
                WHERE ds.desk_id = ?
                ORDER BY s.name
                """;
        try {
            return jdbcOperations.query(query, serviceRowMapper, deskId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find services for desk " + deskId, e);
        }
    }

    @Override
    public List<Desk> findDesksByServiceId(int serviceId) {
        var query = """
                SELECT d.id, d.branch_id, d.desk_number, d.status
                FROM desk_services ds
                JOIN desks d ON d.id = ds.desk_id
                WHERE ds.service_id = ?
                ORDER BY d.branch_id, d.desk_number
                """;
        try {
            return jdbcOperations.query(query, deskRowMapper, serviceId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to find desks for service " + serviceId, e);
        }
    }

    @Override
    public void assignService(long deskId, int serviceId) {
        jdbcOperations.update(
                "INSERT INTO desk_services (desk_id, service_id) VALUES (?, ?)",
                deskId,
                serviceId
        );
    }

    @Override
    public boolean removeService(long deskId, int serviceId) {
        try {
            return jdbcOperations.update(
                    "DELETE FROM desk_services WHERE desk_id = ? AND service_id = ?",
                    deskId,
                    serviceId
            ) > 0;
        } catch (DataAccessException e) {
            throw new IllegalStateException("Failed to remove service " + serviceId + " from desk " + deskId, e);
        }
    }
}