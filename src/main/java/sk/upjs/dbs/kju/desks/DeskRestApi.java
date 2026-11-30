package sk.upjs.dbs.kju.desks;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.exceptions.BadRequestException;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

@RestController
public class DeskRestApi {

    private final DeskDao deskDao = Factory.INSTANCE.getDeskDao();

    @GetMapping("/desks/{id}")
    public Desk getDeskById(@PathVariable long id) throws NotFoundException {
        return deskDao.findById(id);
    }

    @GetMapping("/branches/{branchId}/desks")
    public List<Desk> getDesksByBranchId(@PathVariable long branchId) {
        return deskDao.findByBranchId(branchId);
    }

    @GetMapping("/branches/{branchId}/desks/{deskNumber}")
    public Desk getDeskByBranchIdAndDeskNumber(@PathVariable long branchId,
                                               @PathVariable int deskNumber) throws NotFoundException {
        return deskDao.findByBranchIdAndDeskNumber(branchId, deskNumber);
    }

    @PostMapping("/desks")
    public Desk createDesk(@RequestBody CreateDeskRequest request) throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.branchId() <= 0 || request.deskNumber() <= 0 || request.deskNumber() > 65535) {
            throw new BadRequestException("branchId and deskNumber must be positive valid identifiers");
        }
        long id = deskDao.create(request.branchId(), request.deskNumber());
        return deskDao.findById(id);
    }

    @PatchMapping("/desks/{id}/status")
    public Desk updateDeskStatus(@PathVariable long id,
                                 @RequestBody UpdateDeskStatusRequest request) throws BadRequestException, NotFoundException {
        if (request == null || request.status() == null) {
            throw new BadRequestException("status is required");
        }
        deskDao.updateStatus(id, request.status());
        return deskDao.findById(id);
    }

    @DeleteMapping("/desks/{id}")
    public ResponseEntity<Void> deleteDesk(@PathVariable long id) throws NotFoundException {
        deskDao.delete(id);
        return ResponseEntity.noContent().build();
    }

    public record CreateDeskRequest(long branchId, int deskNumber) {
    }

    public record UpdateDeskStatusRequest(Desk.Status status) {
    }
}