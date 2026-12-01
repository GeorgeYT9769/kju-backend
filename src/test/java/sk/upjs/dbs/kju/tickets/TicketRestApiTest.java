package sk.upjs.dbs.kju.tickets;

import org.junit.jupiter.api.Test;
import sk.upjs.dbs.kju.exceptions.BadRequestException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TicketRestApiTest {

    @Test
    void returnsAllActiveTickets() {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var activeTickets = List.<Ticket>of();
        when(ticketDao.findActive()).thenReturn(activeTickets);

        var result = api.getActiveTickets();

        assertEquals(activeTickets, result);
        verify(ticketDao).findActive();
    }

    @Test
    void createsTicketWithGeneratedNumber() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var queueDate = LocalDate.of(2026, 11, 30);
        var request = new TicketRestApi.CreateTicketRequest(
                3L, 5, queueDate, Ticket.SessionPeriod.AM
        );
        var createdTicket = new Ticket(
                10L, 3L, 5, null, null, queueDate, Ticket.SessionPeriod.AM, 7,
                false, LocalDateTime.now()
        );
        when(ticketDao.findNextTicketNumber(3L, 5, queueDate, Ticket.SessionPeriod.AM)).thenReturn(7);
        when(ticketDao.create(3L, 5, queueDate, Ticket.SessionPeriod.AM, 7))
                .thenReturn(createdTicket);

        var result = api.createTicket(request);

        assertEquals(createdTicket, result);
        verify(ticketDao).findNextTicketNumber(3L, 5, queueDate, Ticket.SessionPeriod.AM);
        verify(ticketDao).create(3L, 5, queueDate, Ticket.SessionPeriod.AM, 7);
    }

    @Test
    void acceptsAnUnassignedTicketAtADesk() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var ticket = new Ticket(
                10L, 3L, 5, 12L, 4, LocalDate.of(2026, 11, 30), Ticket.SessionPeriod.AM, 7,
                false, LocalDateTime.now()
        );
        when(ticketDao.assignDesk(10L, 12L)).thenReturn(true);
        when(ticketDao.findById(10L)).thenReturn(ticket);

        var result = api.acceptTicket(10L, new TicketRestApi.AcceptTicketRequest(12L));

        assertEquals(4, result.deskNumber());
        verify(ticketDao).assignDesk(10L, 12L);
    }

    @Test
    void updatesDoneFlag() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var ticket = new Ticket(
                10L, 3L, 5, 12L, 4, LocalDate.of(2026, 11, 30), Ticket.SessionPeriod.AM, 7,
                true, LocalDateTime.now()
        );
        when(ticketDao.findById(10L)).thenReturn(ticket);

        var result = api.updateDone(10L, new TicketRestApi.UpdateTicketDoneRequest(true));

        assertEquals(true, result.done());
        verify(ticketDao).setDone(10L, true);
    }

    @Test
    void rejectsMissingTicketRequestBody() {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);

        assertThrows(BadRequestException.class, () -> api.createTicket(null));
        verifyNoInteractions(ticketDao);
    }
}