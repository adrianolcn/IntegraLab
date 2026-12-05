package com.integralab.health;

import org.junit.jupiter.api.Test;
import javax.sql.DataSource;
import java.sql.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class HealthControllerTest {
    @Test void readinessChecksDatabaseAndClosesConnection() throws Exception {
        var source = mock(DataSource.class); var connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection); when(connection.isValid(2)).thenReturn(true);
        var result = new HealthController(source).healthCheck();
        assertEquals(200, result.getStatusCode().value()); assertEquals("UP", result.getBody().get("database"));
        verify(connection).close();
    }
    @Test void unavailableDatabaseIsNotReportedAsReadyAndDoesNotLeakDetails() throws Exception {
        var source = mock(DataSource.class); when(source.getConnection()).thenThrow(new SQLException("private database connection details"));
        var controller = new HealthController(source);
        assertEquals(503, controller.healthCheck().getStatusCode().value());
        assertFalse(controller.healthCheck().getBody().toString().contains("private"));
        assertEquals("UP", controller.liveness().get("status"));
    }
}
