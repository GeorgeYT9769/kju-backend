package sk.upjs.dbs.kju.branches;

import java.sql.ResultSet;
import java.time.LocalDate;

public record Branch(
        Long id,
        String name,
        String code,
        Boolean isActive,
        LocalDate createdAt
) {
    public Branch(Long id, String name, String code, Boolean isActive, LocalDate createdAt) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    public static Branch fromResultSet(ResultSet rs, String s) {
        try {
            var id = rs.getLong(s + "branch_id");
            if (rs.wasNull()) {
                return null;
            }

            return new Branch(
                    id,
                    rs.getString(s + "name"),
                    rs.getString(s + "code"),
                    rs.getBoolean(s + "active"),
                    rs.getDate(s + "created_at").toLocalDate()
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
