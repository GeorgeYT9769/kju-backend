package sk.upjs.dbs.kju.deskservices;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.desks.Desk;
import sk.upjs.dbs.kju.exceptions.NotFoundException;
import sk.upjs.dbs.kju.services.Service;

import java.util.List;

@RestController
public class DeskServiceRestApi {

    private final DeskServiceDao deskServiceDao = Factory.INSTANCE.getDeskServiceDao();

    @GetMapping("/desks/{deskId}/services")
    public List<Service> getServicesByDeskId(@PathVariable long deskId) {
        return deskServiceDao.findServicesByDeskId(deskId);
    }

    @GetMapping("/services/{serviceId}/desks")
    public List<Desk> getDesksByServiceId(@PathVariable int serviceId) {
        return deskServiceDao.findDesksByServiceId(serviceId);
    }

    @PutMapping("/desks/{deskId}/services/{serviceId}")
    public ResponseEntity<Void> assignService(@PathVariable long deskId, @PathVariable int serviceId) {
        deskServiceDao.assignService(deskId, serviceId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/desks/{deskId}/services/{serviceId}")
    public ResponseEntity<Void> removeService(@PathVariable long deskId,
                                              @PathVariable int serviceId) throws NotFoundException {
        if (!deskServiceDao.removeService(deskId, serviceId)) {
            throw new NotFoundException("Service " + serviceId + " is not assigned to desk " + deskId);
        }
        return ResponseEntity.noContent().build();
    }
}