package sk.upjs.dbs.kju.tickets;

import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.time.LocalDate;
import java.util.List;

public interface TicketDao {
    Ticket findById(long id) throws NotFoundException;

    List<Ticket> findActive();

    List<Ticket> findByQueue(long branchId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod);

    List<Ticket> findByDeskId(long deskId);

    int findNextTicketNumber(long branchId, int serviceId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod);

    Ticket create(long branchId, int serviceId, LocalDate queueDate, Ticket.SessionPeriod sessionPeriod,
                  int ticketNumber) throws NotFoundException;

    boolean assignDesk(long id, long deskId);

    void setDone(long id, boolean done) throws NotFoundException;
}