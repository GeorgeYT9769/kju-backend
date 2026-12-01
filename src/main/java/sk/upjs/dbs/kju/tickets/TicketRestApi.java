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

import java.time.LocalDate;
import java.util.List;

@RestController
public class TicketRestApi {

    private final TicketDao ticketDao;

    public TicketRestApi() {
        this(Factory.INSTANCE.getTicketDao());
    }

    TicketRestApi(TicketDao ticketDao) {
        this.ticketDao = ticketDao;
    }

    @GetMapping("/tickets/{id}")
    public Ticket getTicketById(@PathVariable long id) throws NotFoundException {
        return ticketDao.findById(id);
    }

    @GetMapping("/tickets/active")
    public List<Ticket> getActiveTickets() {
        return ticketDao.findActive();
    }

    @GetMapping("/tickets/branch/{branchId}/date/{queueDate}/session/{sessionPeriod}")
    public List<Ticket> getTicketsByQueue(@PathVariable long branchId,
                                          @PathVariable LocalDate queueDate,
                                          @PathVariable Ticket.SessionPeriod sessionPeriod) {
        return ticketDao.findByQueue(branchId, queueDate, sessionPeriod);
    }

    @GetMapping("/tickets/desk/{deskId}")
    public List<Ticket> getTicketsByDeskId(@PathVariable long deskId) {
        return ticketDao.findByDeskId(deskId);
    }

    @PostMapping("/tickets")
    public Ticket createTicket(@RequestBody CreateTicketRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.branchId() <= 0 || request.serviceId() <= 0) {
            throw new BadRequestException("branchId and serviceId must be positive");
        }
        if (request.queueDate() == null || request.sessionPeriod() == null) {
            throw new BadRequestException("queueDate and sessionPeriod are required");
        }
        int ticketNumber = ticketDao.findNextTicketNumber(
                request.branchId(), request.serviceId(), request.queueDate(), request.sessionPeriod()
        );
        return ticketDao.create(
                request.branchId(), request.serviceId(), request.queueDate(), request.sessionPeriod(),
                ticketNumber
        );
    }

    @PostMapping("/tickets/{id}/accept")
    public Ticket acceptTicket(@PathVariable long id,
                               @RequestBody AcceptTicketRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.deskId() <= 0) {
            throw new BadRequestException("deskId must be positive");
        }
        if (!ticketDao.assignDesk(id, request.deskId())) {
            ticketDao.findById(id);
            throw new BadRequestException("Ticket is already done or assigned to a desk");
        }
        return ticketDao.findById(id);
    }

    @PatchMapping("/tickets/{id}/done")
    public Ticket updateDone(@PathVariable long id,
                             @RequestBody UpdateTicketDoneRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.done() == null) {
            throw new BadRequestException("done is required");
        }
        ticketDao.setDone(id, request.done());
        return ticketDao.findById(id);
    }

    public record CreateTicketRequest(long branchId,
                                      int serviceId,
                                      LocalDate queueDate,
                                      Ticket.SessionPeriod sessionPeriod) {
    }

    public record AcceptTicketRequest(long deskId) {
    }

    public record UpdateTicketDoneRequest(Boolean done) {
    }

}
