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
    void mapsPublicTicketFieldsAndNullableDeskAndCallTime() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        var queueDate = LocalDate.of(2026, 11, 30);
        var createdAt = LocalDateTime.of(2026, 11, 30, 9, 15);
        var calledAt = LocalDateTime.of(2026, 11, 30, 9, 20);
        when(resultSet.wasNull()).thenReturn(true);
        when(resultSet.getInt("desk_number")).thenReturn(0);
        when(resultSet.getBoolean("done")).thenReturn(false);
        when(resultSet.getString("branch_code")).thenReturn("CTR");
        when(resultSet.getString("branch_name")).thenReturn("Central");
        when(resultSet.getString("service_name")).thenReturn("Packages");
        when(resultSet.getString("service_prefix")).thenReturn("P");
        when(resultSet.getDate("queue_date")).thenReturn(Date.valueOf(queueDate));
        when(resultSet.getString("session_period")).thenReturn("AM");
        when(resultSet.getLong("ticket_number")).thenReturn(8L);
        when(resultSet.getTimestamp("created_at")).thenReturn(Timestamp.valueOf(createdAt));
        when(resultSet.getTimestamp("called_at")).thenReturn(Timestamp.valueOf(calledAt));

        var ticket = Ticket.fromResultSet(resultSet);

        assertEquals("CTR", ticket.branchCode());
        assertEquals("Central", ticket.branchName());
        assertEquals("Packages", ticket.serviceName());
        assertEquals('P', ticket.servicePrefix());
        assertEquals("P008", ticket.displayNumber());
        assertNull(ticket.deskNumber());
        assertEquals(queueDate, ticket.queueDate());
        assertEquals(Ticket.SessionPeriod.AM, ticket.sessionPeriod());
        assertEquals(8L, ticket.ticketNumber());
        assertEquals(true, ticket.called());
        assertEquals(false, ticket.done());
        assertEquals(createdAt, ticket.createdAt());
        assertEquals(calledAt, ticket.calledAt());
    }
}