package sk.upjs.dbs.kju.desks;

import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

public interface DeskDao {
    Desk findById(long id) throws NotFoundException;

    Desk findByBranchIdAndDeskNumber(long branchId, int deskNumber) throws NotFoundException;

    List<Desk> findByBranchId(long branchId);

    Long create(long branchId, int deskNumber);

    void updateStatus(long id, Desk.Status status) throws NotFoundException;

    void delete(long id) throws NotFoundException;
}