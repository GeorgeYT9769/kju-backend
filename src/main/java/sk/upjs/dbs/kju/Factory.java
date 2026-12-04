package sk.upjs.dbs.kju;

import com.mysql.cj.jdbc.MysqlDataSource;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import sk.upjs.dbs.kju.branches.BranchDao;
import sk.upjs.dbs.kju.branches.MysqlBranchDao;
import sk.upjs.dbs.kju.desks.DeskDao;
import sk.upjs.dbs.kju.desks.MysqlDeskDao;
import sk.upjs.dbs.kju.deskservices.DeskServiceDao;
import sk.upjs.dbs.kju.deskservices.MysqlDeskServiceDao;
import sk.upjs.dbs.kju.services.MysqlServiceDao;
import sk.upjs.dbs.kju.services.ServiceDao;
import sk.upjs.dbs.kju.tickets.MysqlTicketDao;
import sk.upjs.dbs.kju.tickets.TicketDao;
import io.github.cdimascio.dotenv.Dotenv;

public enum Factory { //updated factory
    INSTANCE;

    private BranchDao branchDao;
    private TicketDao ticketDao;
    private DeskDao deskDao;
    private DeskServiceDao deskServiceDao;
    private ServiceDao serviceDao;
    private JdbcOperations jdbcOperations;

    public JdbcOperations getJdbcOperations() {
        if (this.jdbcOperations != null) {
            return this.jdbcOperations;
        }

        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        String dbUrl = getEnv(dotenv, "DB_URL");
        if (dbUrl == null) {
            String host = getEnv(dotenv, "MYSQLHOST");
            String port = getEnv(dotenv, "MYSQLPORT");
            String db   = getEnv(dotenv, "MYSQLDATABASE");
            if (host != null && db != null) {
                dbUrl = "jdbc:mysql://" + host + ":" + (port != null ? port : "3306") + "/" + db;
            }
        }

        String dbUser = getEnv(dotenv, "DB_USER");
        if (dbUser == null) dbUser = getEnv(dotenv, "MYSQLUSER");

        String dbPassword = getEnv(dotenv, "DB_PASSWORD");
        if (dbPassword == null) dbPassword = getEnv(dotenv, "MYSQLPASSWORD");

        System.out.println("Connecting to DB URL: " + dbUrl + " as user: " + dbUser);

        if (dbUrl == null || dbUrl.isBlank()) {
            throw new IllegalStateException("DB_URL and MYSQLHOST are both null! Variables are not reaching the Java container.");
        }

        var dataSource = new MysqlDataSource();
        dataSource.setUrl(dbUrl);
        dataSource.setUser(dbUser);
        dataSource.setPassword(dbPassword);

        this.jdbcOperations = new JdbcTemplate(dataSource);
        return this.jdbcOperations;
    }

    private String getEnv(Dotenv dotenv, String key) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val : dotenv.get(key);
    }

    public BranchDao getBranchDao() {
        return new MysqlBranchDao(getJdbcOperations());
    }

    public TicketDao getTicketDao() {
        return new MysqlTicketDao(getJdbcOperations());
    }

    public DeskDao getDeskDao() {
        return new MysqlDeskDao(getJdbcOperations());
    }

    public DeskServiceDao getDeskServiceDao() {
        return new MysqlDeskServiceDao(getJdbcOperations());
    }

    public ServiceDao getServiceDao() {
        return new MysqlServiceDao(getJdbcOperations());
    }
}
