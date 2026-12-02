package sk.upjs.dbs.kju.branches;

import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

public interface BranchDao {

    Branch findByName(String name) throws NotFoundException;

    Branch findByCode(String code) throws NotFoundException;

    List<Branch> findAll();

    Branch createBranch(Branch branch);
}
