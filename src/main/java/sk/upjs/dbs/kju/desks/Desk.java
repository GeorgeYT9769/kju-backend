package sk.upjs.dbs.kju.desks;

import java.sql.ResultSet;
import java.sql.SQLException;

public record Desk(
        Long id,
        Long branchId,
        Integer deskNumber,
        Status status
) {
    public enum Status {
        CLOSED,
        IDLE,
        BUSY,
        PAUSED
    }

    public static Desk fromResultSet(ResultSet rs) throws SQLException {
        return new Desk(
                rs.getLong("id"),
                rs.getLong("branch_id"),
                rs.getInt("desk_number"),
                Status.valueOf(rs.getString("status"))
        );
    }
}