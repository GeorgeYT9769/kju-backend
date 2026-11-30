package sk.upjs.dbs.kju.branches;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import sk.upjs.dbs.kju.Factory;
import sk.upjs.dbs.kju.exceptions.NotFoundException;

import java.util.List;

@RestController
public class BranchRestApi {

    private final BranchDao branchDao = Factory.INSTANCE.getBranchDao();

    @GetMapping("/branches/{name}")
    public Branch getBranchByName(@PathVariable String name) throws NotFoundException {
        return branchDao.findByName(name);
    }

    @GetMapping("/branches/code/{code}")
    public Branch getBranchByCode(@PathVariable String code) throws NotFoundException {
        return branchDao.findByCode(code);
    }

    @GetMapping("/branches")
    public List<Branch> getAllBranches() {
        return branchDao.findAll();
    }

}
