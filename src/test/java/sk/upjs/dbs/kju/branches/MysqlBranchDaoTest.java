package sk.upjs.dbs.kju.branches;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MysqlBranchDaoTest {

    @Test
    void insertsBranchAndReturnsPersistedRecord() {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        var expected = new Branch(1L, "Central", "CTR", false, null);
        when(jdbcOperations.queryForObject(anyString(), ArgumentMatchers.<RowMapper<Branch>>any(), eq("CTR")))
                .thenReturn(expected);
        var dao = new MysqlBranchDao(jdbcOperations);

        var result = dao.createBranch(new Branch(null, "Central", "CTR", false, null));

        assertEquals(expected, result);
        verify(jdbcOperations).update(anyString(), eq("Central"), eq("CTR"), eq(false));
        verify(jdbcOperations).queryForObject(anyString(), ArgumentMatchers.<RowMapper<Branch>>any(), eq("CTR"));
    }
}