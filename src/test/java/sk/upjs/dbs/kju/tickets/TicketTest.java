package sk.upjs.dbs.kju.tickets;

import org.junit.jupiter.api.Test;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TicketTest {

    @Test
    void mapsNullableColumnsAndEnumsFromDatabase() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        var queueDate = LocalDate.of(2026, 11, 30);
        var createdAt = LocalDateTime.of(2026, 11, 30, 9, 15);
        when(resultSet.getLong("desk_id")).thenReturn(0L);
        when(resultSet.wasNull()).thenReturn(true);
        when(resultSet.getInt("desk_number")).thenReturn(0);
        when(resultSet.getBoolean("done")).thenReturn(false);
        when(resultSet.getLong("id")).thenReturn(120L);
        when(resultSet.getLong("branch_id")).thenReturn(4L);
        when(resultSet.getInt("service_id")).thenReturn(2);
        when(resultSet.getDate("queue_date")).thenReturn(Date.valueOf(queueDate));
        when(resultSet.getString("session_period")).thenReturn("AM");
        when(resultSet.getInt("ticket_number")).thenReturn(8);
        when(resultSet.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(createdAt));

        var ticket = Ticket.fromResultSet(resultSet);

        assertEquals(120L, ticket.id());
        assertEquals(4L, ticket.branchId());
        assertEquals(2, ticket.serviceId());
        assertNull(ticket.deskId());
        assertNull(ticket.deskNumber());
        assertEquals(queueDate, ticket.queueDate());
        assertEquals(Ticket.SessionPeriod.AM, ticket.sessionPeriod());
        assertEquals(8, ticket.ticketNumber());
        assertEquals(false, ticket.done());
        assertEquals(createdAt, ticket.createdAt());
    }
}