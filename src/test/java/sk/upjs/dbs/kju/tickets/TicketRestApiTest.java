package sk.upjs.dbs.kju.tickets;

import org.junit.jupiter.api.Test;
import sk.upjs.dbs.kju.exceptions.BadRequestException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TicketRestApiTest {

    private static final LocalDate QUEUE_DATE = LocalDate.of(2026, 11, 30);
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 30, 9, 15);
    private static final LocalDateTime CALLED_AT = LocalDateTime.of(2026, 11, 30, 9, 20);

    private Ticket ticket(boolean called, boolean done) {
        return new Ticket("CTR", "Central", "Packages", 'P', 7, "P007",
                called ? 4 : null, QUEUE_DATE, Ticket.SessionPeriod.AM,
                called, done, CREATED_AT, called ? CALLED_AT : null);
    }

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
    void returnsWaitingTicketsForBranch() {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var waitingTickets = List.of(ticket(false, false));
        when(ticketDao.findWaitingByBranch("CTR")).thenReturn(waitingTickets);

        assertEquals(waitingTickets, api.getWaitingTickets("CTR"));
        verify(ticketDao).findWaitingByBranch("CTR");
    }

    @Test
    void createsTicketUsingBranchAndServiceCodeAndServerQueueTime() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var fixedClock = Clock.fixed(Instant.parse("2026-11-30T08:15:00Z"), ZoneId.of("Europe/Bratislava"));
        var api = new TicketRestApi(ticketDao, fixedClock);
        var createdTicket = ticket(false, false);
        when(ticketDao.create("CTR", 'P', QUEUE_DATE, Ticket.SessionPeriod.AM)).thenReturn(createdTicket);

        var result = api.createTicket(new TicketRestApi.CreateTicketRequest(" CTR ", 'p'));

        assertEquals(createdTicket, result);
        verify(ticketDao).create("CTR", 'P', QUEUE_DATE, Ticket.SessionPeriod.AM);
    }

    @Test
    void callsTicketAtDeskAndReturnsPublicTicketDetails() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var ticket = ticket(true, false);
        when(ticketDao.callTicket("CTR", 7, 4)).thenReturn(true);
        when(ticketDao.findByTicketNumber("CTR", 7)).thenReturn(ticket);

        var result = api.callTicket("CTR", 7, new TicketRestApi.CallTicketRequest(4));

        assertEquals("P007", result.displayNumber());
        assertEquals(4, result.deskNumber());
        verify(ticketDao).callTicket("CTR", 7, 4);
    }

    @Test
    void updatesDoneFlag() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        var ticket = ticket(true, true);
        when(ticketDao.findByTicketNumber("CTR", 7)).thenReturn(ticket);

        var result = api.updateDone("CTR", 7, new TicketRestApi.UpdateTicketDoneRequest(true));

        assertEquals(true, result.done());
        verify(ticketDao).setDone("CTR", 7, true);
    }

    @Test
    void rejectsCompletingTicketBeforeItHasBeenCalled() throws Exception {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);
        when(ticketDao.findByTicketNumber("CTR", 7)).thenReturn(ticket(false, false));

        assertThrows(BadRequestException.class,
                () -> api.updateDone("CTR", 7, new TicketRestApi.UpdateTicketDoneRequest(true)));
    }

    @Test
    void rejectsMissingTicketRequestBody() {
        TicketDao ticketDao = mock(TicketDao.class);
        var api = new TicketRestApi(ticketDao);

        assertThrows(BadRequestException.class, () -> api.createTicket(null));
        verifyNoInteractions(ticketDao);
    }
}