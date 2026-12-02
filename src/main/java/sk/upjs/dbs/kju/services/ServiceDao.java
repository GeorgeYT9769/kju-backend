package sk.upjs.dbs.kju.services;

import java.util.List;

public interface ServiceDao {
    List<Service> findAllActive();

    Service findById(Integer id) throws sk.upjs.dbs.kju.exceptions.NotFoundException;

    Service findByName(String name) throws sk.upjs.dbs.kju.exceptions.NotFoundException;

    Service findByPrefix(Character prefix) throws sk.upjs.dbs.kju.exceptions.NotFoundException;

    Service create(String name, Character prefix) throws sk.upjs.dbs.kju.exceptions.NotFoundException;
}
