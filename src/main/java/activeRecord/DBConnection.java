package activeRecord;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final DBConnection INSTANCE = new DBConnection();

    private final String serverName = "127.0.0.1";
    private final String portNumber = "3306";
    private final String userName = "root";
    private final String password = "";
    private String nomDB = "testpersonne";
    private Connection connection;

    private DBConnection() {
    }

    public static DBConnection getInstance() {
        return INSTANCE;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String url = "jdbc:mysql://" + serverName + ":" + portNumber + "/" + nomDB;
            connection = DriverManager.getConnection(url, userName, password);
        }
        return connection;
    }

    public synchronized void setNomDB(String nomDB) throws SQLException {
        if (nomDB == null || nomDB.isBlank()) {
            throw new IllegalArgumentException("Le nom de la base ne peut pas etre vide.");
        }

        if (connection != null) {
            connection.close();
            connection = null;
        }
        this.nomDB = nomDB;
    }
}
