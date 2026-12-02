package sk.upjs.dbs.kju.services;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MysqlServiceDaoTest {

    @Test
    void insertsServiceAndReturnsPersistedRecord() throws Exception {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        var expected = new Service(1, "Packages", 'P', true);
        when(jdbcOperations.queryForObject(anyString(), ArgumentMatchers.<RowMapper<Service>>any(), eq("P")))
                .thenReturn(expected);
        var dao = new MysqlServiceDao(jdbcOperations);

        var result = dao.create("Packages", 'P');

        assertEquals(expected, result);
        verify(jdbcOperations).update(anyString(), eq("Packages"), eq("P"));
        verify(jdbcOperations).queryForObject(anyString(), ArgumentMatchers.<RowMapper<Service>>any(), eq("P"));
    }

    @Test
    void findsServiceUsingStringJdbcParameter() throws Exception {
        JdbcOperations jdbcOperations = mock(JdbcOperations.class);
        var expected = new Service(1, "Packages", 'P', true);
        when(jdbcOperations.queryForObject(anyString(), ArgumentMatchers.<RowMapper<Service>>any(), eq("P")))
                .thenReturn(expected);
        var dao = new MysqlServiceDao(jdbcOperations);

        var result = dao.findByPrefix('P');

        assertEquals(expected, result);
        verify(jdbcOperations).queryForObject(anyString(), ArgumentMatchers.<RowMapper<Service>>any(), eq("P"));
    }
}