package sk.upjs.dbs.kju.services;

public record Service(
        Integer id,
        String name,
        Character prefix,
        boolean isActive
) {
    public Service(Integer id, String name, Character prefix, boolean isActive) {
        this.id = id;
        this.name = name;
        this.prefix = prefix;
        this.isActive = isActive;
    }

    public static Service fromResultSet(java.sql.ResultSet rs, String prefix) throws java.sql.SQLException {
        var id = rs.getInt(prefix + "id");
        if (rs.wasNull()) {
            return null;
        }

        return new Service(
                id,
                rs.getString(prefix + "name"),
                rs.getString(prefix + "prefix").charAt(0),
                rs.getBoolean(prefix + "is_active")
        );
    }
}
