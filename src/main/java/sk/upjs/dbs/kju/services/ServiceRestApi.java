package sk.upjs.dbs.kju.services;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

@RestController
public class ServiceRestApi {

    private final ServiceDao serviceDao = Factory.INSTANCE.getServiceDao();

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
}
