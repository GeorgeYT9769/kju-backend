package sk.upjs.dbs.kju.tickets;

import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.time.LocalDate;
import java.util.List;

public interface TicketDao {
    Ticket findByTicketNumber(String branchCode, long ticketNumber) throws NotFoundException;

    List<Ticket> findActive();

    List<Ticket> findActiveByBranch(String branchCode);

    List<Ticket> findWaitingByBranch(String branchCode);

    List<Ticket> findByDesk(String branchCode, int deskNumber);

    Ticket create(String branchCode, char servicePrefix, LocalDate queueDate,
                  Ticket.SessionPeriod sessionPeriod) throws NotFoundException;

    boolean callTicket(String branchCode, long ticketNumber, int deskNumber);

    boolean setDone(String branchCode, long ticketNumber, boolean done);
}