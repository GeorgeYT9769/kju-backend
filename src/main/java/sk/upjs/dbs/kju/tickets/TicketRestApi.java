package sk.upjs.dbs.kju.tickets;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.exceptions.BadRequestException;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@RestController
public class TicketRestApi {

    private final TicketDao ticketDao;
    private final Clock clock;

    public TicketRestApi() {
        this(Factory.INSTANCE.getTicketDao(), Clock.system(ZoneId.of("Europe/Bratislava")));
    }

    TicketRestApi(TicketDao ticketDao) {
        this(ticketDao, Clock.system(ZoneId.of("Europe/Bratislava")));
    }

    TicketRestApi(TicketDao ticketDao, Clock clock) {
        this.ticketDao = ticketDao;
        this.clock = clock;
    }

    @GetMapping("/branches/{branchCode}/tickets/{ticketNumber}")
    public Ticket getTicket(@PathVariable String branchCode,
                            @PathVariable long ticketNumber) throws NotFoundException {
        return ticketDao.findByTicketNumber(branchCode, ticketNumber);
    }

    @GetMapping("/tickets/active")
    public List<Ticket> getActiveTickets() {
        return ticketDao.findActive();
    }

    @GetMapping("/branches/{branchCode}/tickets/active")
    public List<Ticket> getActiveTicketsByBranch(@PathVariable String branchCode) {
        return ticketDao.findActiveByBranch(branchCode);
    }

    @GetMapping("/branches/{branchCode}/tickets/waiting")
    public List<Ticket> getWaitingTickets(@PathVariable String branchCode) {
        return ticketDao.findWaitingByBranch(branchCode);
    }

    @GetMapping("/branches/{branchCode}/desks/{deskNumber}/tickets")
    public List<Ticket> getTicketsByDesk(@PathVariable String branchCode, @PathVariable int deskNumber) {
        return ticketDao.findByDesk(branchCode, deskNumber);
    }

    @PostMapping("/tickets")
    public Ticket createTicket(@RequestBody CreateTicketRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.branchCode() == null || request.branchCode().isBlank()) {
            throw new BadRequestException("branchCode is required");
        }
        if (request.servicePrefix() == null || !Character.isLetter(request.servicePrefix())) {
            throw new BadRequestException("servicePrefix must be a letter");
        }
        var now = LocalDateTime.now(clock);
        var sessionPeriod = now.getHour() < 12 ? Ticket.SessionPeriod.AM : Ticket.SessionPeriod.PM;
        return ticketDao.create(request.branchCode().trim(), Character.toUpperCase(request.servicePrefix()),
                now.toLocalDate(), sessionPeriod);
    }

    @PostMapping("/branches/{branchCode}/tickets/{ticketNumber}/call")
    public Ticket callTicket(@PathVariable String branchCode,
                             @PathVariable long ticketNumber,
                             @RequestBody CallTicketRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (ticketNumber <= 0 || request.deskNumber() <= 0) {
            throw new BadRequestException("ticketNumber and deskNumber must be positive");
        }
        if (!ticketDao.callTicket(branchCode, ticketNumber, request.deskNumber())) {
            ticketDao.findByTicketNumber(branchCode, ticketNumber);
            throw new BadRequestException("Ticket is already called or done, or the desk cannot serve this ticket");
        }
        return ticketDao.findByTicketNumber(branchCode, ticketNumber);
    }

    @PatchMapping("/branches/{branchCode}/tickets/{ticketNumber}/done")
    public Ticket updateDone(@PathVariable String branchCode,
                             @PathVariable long ticketNumber,
                             @RequestBody UpdateTicketDoneRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.done() == null) {
            throw new BadRequestException("done is required");
        }
        if (ticketNumber <= 0) {
            throw new BadRequestException("ticketNumber must be positive");
        }
        ticketDao.setDone(branchCode, ticketNumber, request.done());
        var ticket = ticketDao.findByTicketNumber(branchCode, ticketNumber);
        if (request.done() && !ticket.called()) {
            throw new BadRequestException("A ticket must be called before it can be marked done");
        }
        return ticket;
    }

    public record CreateTicketRequest(String branchCode, Character servicePrefix) {
    }

    public record CallTicketRequest(int deskNumber) {
    }

    public record UpdateTicketDoneRequest(Boolean done) {
    }

}
