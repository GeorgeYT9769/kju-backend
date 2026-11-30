package sk.upjs.dbs.kju.deskservices;

import sk.upjs.dbs.kju.desks.Desk;
import sk.upjs.dbs.kju.services.Service;

import java.util.List;

public interface DeskServiceDao {
    List<Service> findServicesByDeskId(long deskId);

    List<Desk> findDesksByServiceId(int serviceId);

    void assignService(long deskId, int serviceId);

    boolean removeService(long deskId, int serviceId);
}