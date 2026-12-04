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

public enum Factory {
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

        String dbUrl = System.getProperty("DB_URL", dotenv.get("DB_URL"));
        if (dbUrl == null && dotenv.get("MYSQLHOST") != null) {
            dbUrl = String.format(
                    "jdbc:mysql://%s:%s/%s",
                    dotenv.get("MYSQLHOST"),
                    dotenv.get("MYSQLPORT", "3306"),
                    dotenv.get("MYSQLDATABASE")
            );
        }

        String dbUser = System.getProperty("DB_USER", dotenv.get("DB_USER", dotenv.get("MYSQLUSER")));
        String dbPassword = System.getProperty("DB_PASSWORD", dotenv.get("DB_PASSWORD", dotenv.get("MYSQLPASSWORD")));

        var dataSource = new MysqlDataSource();
        dataSource.setUrl(dbUrl);
        dataSource.setUser(dbUser);
        dataSource.setPassword(dbPassword);

        this.jdbcOperations = new JdbcTemplate(dataSource);
        return this.jdbcOperations;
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
