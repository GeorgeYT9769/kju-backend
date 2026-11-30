package sk.upjs.dbs.kju.desks;

import org.junit.jupiter.api.Test;

import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeskTest {

    @Test
    void mapsDatabaseColumnsToDesk() throws SQLException {
        ResultSet resultSet = mock(ResultSet.class);
        when(resultSet.getLong("id")).thenReturn(15L);
        when(resultSet.getLong("branch_id")).thenReturn(3L);
        when(resultSet.getInt("desk_number")).thenReturn(2);
        when(resultSet.getString("status")).thenReturn("BUSY");

        var desk = Desk.fromResultSet(resultSet);

        assertEquals(new Desk(15L, 3L, 2, Desk.Status.BUSY), desk);
    }
}