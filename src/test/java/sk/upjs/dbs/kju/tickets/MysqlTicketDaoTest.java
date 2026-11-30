package sk.upjs.dbs.kju.tickets;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MysqlTicketDaoTest {

    @Test
    void findsTicketsWithActiveStatuses() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        var expected = List.<Ticket>of();
        when(jdbcOperations.query(anyString(), ArgumentMatchers.<RowMapper<Ticket>>any()))
                .thenReturn(expected);
        var dao = new MysqlTicketDao(jdbcOperations);

        var result = dao.findActive();

        assertEquals(expected, result);
        var query = ArgumentCaptor.forClass(String.class);
        verify(jdbcOperations).query(query.capture(), ArgumentMatchers.<RowMapper<Ticket>>any());
        assertTrue(query.getValue().contains("status IN ('WAITING', 'CALLED', 'SERVING')"));
    }
}