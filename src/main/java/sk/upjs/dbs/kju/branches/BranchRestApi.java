package sk.upjs.dbs.kju.branches;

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
public class BranchRestApi {

    private final BranchDao branchDao;

    public BranchRestApi() {
        this(Factory.INSTANCE.getBranchDao());
    }

    BranchRestApi(BranchDao branchDao) {
        this.branchDao = branchDao;
    }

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

    @PostMapping("/branches")
    public Branch createBranch(@RequestBody CreateBranchRequest request) throws BadRequestException {
        if (request == null) {
            throw new BadRequestException("Request body is required");
        }
        if (request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("name is required");
        }
        if (request.code() == null || request.code().isBlank()) {
            throw new BadRequestException("code is required");
        }

        var name = request.name().trim();
        var code = request.code().trim();
        if (name.length() > 100 || code.length() > 20) {
            throw new BadRequestException("name must be at most 100 characters and code at most 20 characters");
        }

        var isActive = request.isActive() == null || request.isActive();
        return branchDao.createBranch(new Branch(null, name, code, isActive, null));
    }

    public record CreateBranchRequest(String name, String code, Boolean isActive) {
    }

}
