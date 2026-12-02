package sk.upjs.dbs.kju.services;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.exceptions.BadRequestException;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

@RestController
public class ServiceRestApi {

    private final ServiceDao serviceDao;

    public ServiceRestApi() {
        this(Factory.INSTANCE.getServiceDao());
    }

    ServiceRestApi(ServiceDao serviceDao) {
        this.serviceDao = serviceDao;
    }

    @GetMapping("/services")
    public List<Service> getActiveServices() {
        return serviceDao.findAllActive();
    }

    @GetMapping("/services/{id}")
    public Service getServiceById(@PathVariable Integer id) throws NotFoundException {
        return serviceDao.findById(id);
    }

    @GetMapping("/services/name/{name}")
    public Service getServiceByName(@PathVariable String name) throws NotFoundException {
        return serviceDao.findByName(name);
    }

    @GetMapping("/services/prefix/{prefix}")
    public Service getServiceByPrefix(@PathVariable Character prefix) throws NotFoundException {
        return serviceDao.findByPrefix(prefix);
    }

    @PostMapping("/services")
    public Service createService(@RequestBody CreateServiceRequest request)
            throws BadRequestException, NotFoundException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.name() == null || request.name().isBlank() || request.name().trim().length() > 50) {
            throw new BadRequestException("name is required and must be at most 50 characters");
        }
        if (request.prefix() == null || !Character.isLetter(request.prefix())) {
            throw new BadRequestException("prefix must be a letter");
        }
        return serviceDao.create(request.name().trim(), Character.toUpperCase(request.prefix()));
    }

    public record CreateServiceRequest(String name, Character prefix) {
    }
}
