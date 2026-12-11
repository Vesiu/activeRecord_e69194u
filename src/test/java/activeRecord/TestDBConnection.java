package activeRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TestDBConnection {

    private static final String DEFAULT_DATABASE = "testpersonne";
    private static final String TEST_DATABASE = "testpersonne_test";

    private final DBConnection dbConnection = DBConnection.getInstance();

    @BeforeAll
    static void createTestDatabaseIfMissing() throws SQLException {
        DBConnection dbConnection = DBConnection.getInstance();
        try (Connection connection = dbConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE IF NOT EXISTS " + TEST_DATABASE);
        }
    }

    @BeforeEach
    void selectDefaultDatabase() throws SQLException {
        dbConnection.setNomDB(DEFAULT_DATABASE);
    }

    @AfterEach
    void restoreDefaultDatabase() throws SQLException {
        dbConnection.setNomDB(DEFAULT_DATABASE);
    }

    @Test
    void getConnectionReturnsTheSameJdbcConnection() throws SQLException {
        Connection firstConnection = dbConnection.getConnection();
        Connection secondConnection = dbConnection.getConnection();

        assertInstanceOf(Connection.class, firstConnection);
        assertSame(firstConnection, secondConnection);
    }

    @Test
    void changingDatabaseCreatesANewConnectionAndCanReturnToDefault() throws SQLException {
        Connection defaultConnection = dbConnection.getConnection();
        assertEquals(DEFAULT_DATABASE, defaultConnection.getCatalog());

        dbConnection.setNomDB(TEST_DATABASE);
        assertTrue(defaultConnection.isClosed());

        Connection testConnection = dbConnection.getConnection();
        assertNotSame(defaultConnection, testConnection);
        assertEquals(TEST_DATABASE, testConnection.getCatalog());

        dbConnection.setNomDB(DEFAULT_DATABASE);
        assertTrue(testConnection.isClosed());

        Connection restoredConnection = dbConnection.getConnection();
        assertNotSame(testConnection, restoredConnection);
        assertEquals(DEFAULT_DATABASE, restoredConnection.getCatalog());
    }
}
