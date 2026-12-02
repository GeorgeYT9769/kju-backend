package sk.upjs.dbs.kju.tickets;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MysqlTicketDaoTest {

    @Test
    void findsUndoneTicketsWithPublicLabelsAndDeskNumber() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        var expected = List.<Ticket>of();
        when(jdbcOperations.query(anyString(), ArgumentMatchers.<RowMapper<Ticket>>any(), any(Object[].class)))
                .thenReturn(expected);
        var dao = new MysqlTicketDao(jdbcOperations);

        var result = dao.findActive();

        assertEquals(expected, result);
        var query = ArgumentCaptor.forClass(String.class);
        verify(jdbcOperations).query(query.capture(), ArgumentMatchers.<RowMapper<Ticket>>any(), any(Object[].class));
        assertTrue(query.getValue().contains("t.done = FALSE"));
        assertTrue(query.getValue().contains("b.code AS branch_code"));
        assertTrue(query.getValue().contains("s.name AS service_name"));
        assertTrue(query.getValue().contains("d.desk_number AS desk_number"));
        assertTrue(query.getValue().contains("LEFT JOIN desks d ON t.desk_id = d.id"));
        assertFalse(query.getValue().contains("t.id"));
    }

    @Test
    void waitingListExcludesCalledTickets() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        when(jdbcOperations.query(anyString(), ArgumentMatchers.<RowMapper<Ticket>>any(), any(Object[].class)))
                .thenReturn(List.of());
        var dao = new MysqlTicketDao(jdbcOperations);

        dao.findWaitingByBranch("CTR");

        var query = ArgumentCaptor.forClass(String.class);
        verify(jdbcOperations).query(query.capture(), ArgumentMatchers.<RowMapper<Ticket>>any(), any(Object[].class));
        assertTrue(query.getValue().contains("b.code = ?"));
        assertTrue(query.getValue().contains("t.called_at IS NULL"));
        assertTrue(query.getValue().contains("t.done = FALSE"));
    }

    @Test
    void callingRequiresSameBranchAndCompatibleDeskService() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        when(jdbcOperations.update(anyString(), any(Object[].class))).thenReturn(1);
        var dao = new MysqlTicketDao(jdbcOperations);

        assertTrue(dao.callTicket("CTR", 7, 4));

        var query = ArgumentCaptor.forClass(String.class);
        verify(jdbcOperations).update(query.capture(), any(Object[].class));
        assertTrue(query.getValue().contains("d.branch_id = b.id"));
        assertTrue(query.getValue().contains("ds.service_id = t.service_id"));
        assertTrue(query.getValue().contains("t.called_at IS NULL"));
    }

    @Test
    void completionRequiresTicketToHaveBeenCalled() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        when(jdbcOperations.update(anyString(), any(Object[].class))).thenReturn(1);
        var dao = new MysqlTicketDao(jdbcOperations);

        assertTrue(dao.setDone("CTR", 7, true));

        var query = ArgumentCaptor.forClass(String.class);
        verify(jdbcOperations).update(query.capture(), any(Object[].class));
        assertTrue(query.getValue().contains("t.called_at IS NOT NULL"));
    }

    @Test
    void createsTicketUsingAtomicBranchCounter() throws Exception {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        Connection connection = mock(Connection.class);
        PreparedStatement counterUpdate = mock(PreparedStatement.class);
        PreparedStatement readCounter = mock(PreparedStatement.class);
        ResultSet counterResult = mock(ResultSet.class);
        when(connection.prepareStatement(anyString())).thenReturn(counterUpdate, readCounter);
        when(counterUpdate.executeUpdate()).thenReturn(1);
        when(readCounter.executeQuery()).thenReturn(counterResult);
        when(counterResult.next()).thenReturn(true);
        when(counterResult.getLong(1)).thenReturn(12L);
        when(jdbcOperations.execute(ArgumentMatchers.<ConnectionCallback<Long>>any())).thenAnswer(invocation -> {
            ConnectionCallback<Long> callback = invocation.getArgument(0);
            return callback.doInConnection(connection);
        });

        var queueDate = LocalDate.of(2026, 11, 30);
        var createdAt = LocalDateTime.of(2026, 11, 30, 9, 15);
        var calledAt = (java.sql.Timestamp) null;
        var expected = new Ticket("CTR", "Central", "Packages", 'P', 12L, "P012",
                null, queueDate, Ticket.SessionPeriod.AM, false, false, createdAt, null);
        when(jdbcOperations.queryForObject(anyString(), ArgumentMatchers.<RowMapper<Object>>any(), any(Object[].class)))
                .thenAnswer(invocation -> {
                    String sql = invocation.getArgument(0);
                    RowMapper<Object> mapper = invocation.getArgument(1);
                    ResultSet resultSet = mock(ResultSet.class);
                    if (sql.contains("s.prefix = ?")) {
                        when(resultSet.getLong("branch_id")).thenReturn(3L);
                        when(resultSet.getInt("service_id")).thenReturn(5);
                    } else {
                        when(resultSet.getInt("desk_number")).thenReturn(0);
                        when(resultSet.wasNull()).thenReturn(true);
                        when(resultSet.getString("branch_code")).thenReturn("CTR");
                        when(resultSet.getString("branch_name")).thenReturn("Central");
                        when(resultSet.getString("service_name")).thenReturn("Packages");
                        when(resultSet.getString("service_prefix")).thenReturn("P");
                        when(resultSet.getLong("ticket_number")).thenReturn(12L);
                        when(resultSet.getDate("queue_date")).thenReturn(Date.valueOf(queueDate));
                        when(resultSet.getString("session_period")).thenReturn("AM");
                        when(resultSet.getBoolean("done")).thenReturn(false);
                        when(resultSet.getTimestamp("created_at")).thenReturn(java.sql.Timestamp.valueOf(createdAt));
                        when(resultSet.getTimestamp("called_at")).thenReturn(calledAt);
                    }
                    return mapper.mapRow(resultSet, 0);
                });
        var dao = new MysqlTicketDao(jdbcOperations);

        assertEquals(expected, dao.create("CTR", 'P', queueDate, Ticket.SessionPeriod.AM));

        var queryArguments = ArgumentCaptor.forClass(Object[].class);
        verify(jdbcOperations, times(2)).queryForObject(
                anyString(), ArgumentMatchers.<RowMapper<Object>>any(), queryArguments.capture());
        assertEquals("P", queryArguments.getAllValues().get(0)[0]);
        assertEquals("CTR", queryArguments.getAllValues().get(0)[1]);

        var counterSql = ArgumentCaptor.forClass(String.class);
        verify(connection, times(2)).prepareStatement(counterSql.capture());
        assertTrue(counterSql.getAllValues().get(0).contains("LAST_INSERT_ID(last_ticket_number + 1)"));
        verify(jdbcOperations).update(anyString(), eq(3L), eq(5), eq(Date.valueOf(queueDate)), eq("AM"), eq(12L));
    }
}