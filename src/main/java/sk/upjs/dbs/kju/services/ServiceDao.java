package sk.upjs.dbs.kju.services;

public interface ServiceDao {
    Service findById(Integer id) throws sk.upjs.dbs.kju.exceptions.NotFoundException;

    Service findByName(String name) throws sk.upjs.dbs.kju.exceptions.NotFoundException;

    Service findByPrefix(Character prefix) throws sk.upjs.dbs.kju.exceptions.NotFoundException;
}
