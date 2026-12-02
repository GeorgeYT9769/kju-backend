package sk.upjs.dbs.kju.branches;

import org.junit.jupiter.api.Test;
import sk.upjs.dbs.kju.exceptions.BadRequestException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BranchRestApiTest {

    @Test
    void createsActiveBranchWhenIsActiveIsOmitted() throws Exception {
        BranchDao branchDao = mock(BranchDao.class);
        var api = new BranchRestApi(branchDao);
        var createdBranch = new Branch(1L, "Central", "CTR", true, null);
        when(branchDao.createBranch(any(Branch.class))).thenReturn(createdBranch);

        var result = api.createBranch(new BranchRestApi.CreateBranchRequest(" Central ", " CTR ", null));

        assertEquals(createdBranch, result);
        verify(branchDao).createBranch(new Branch(null, "Central", "CTR", true, null));
    }

    @Test
    void rejectsMissingBranchName() {
        BranchDao branchDao = mock(BranchDao.class);
        var api = new BranchRestApi(branchDao);

        assertThrows(BadRequestException.class,
                () -> api.createBranch(new BranchRestApi.CreateBranchRequest(" ", "CTR", null)));
        verifyNoInteractions(branchDao);
    }
}