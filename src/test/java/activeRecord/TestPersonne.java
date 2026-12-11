package activeRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TestPersonne {

    private static final String DEFAULT_DATABASE = "testpersonne";
    private static final String CRUD_DATABASE = "testpersonne_crud_test";

    private final DBConnection dbConnection = DBConnection.getInstance();
    private boolean tableCreatedByTest;

    @BeforeAll
    static void createAndCheckCrudDatabase() throws SQLException {
        DBConnection dbConnection = DBConnection.getInstance();
        dbConnection.setNomDB(DEFAULT_DATABASE);
        try (PreparedStatement statement = dbConnection.getConnection()
                .prepareStatement("CREATE DATABASE IF NOT EXISTS " + CRUD_DATABASE)) {
            statement.executeUpdate();
        }

        try {
            dbConnection.setNomDB(CRUD_DATABASE);
            Connection connection = dbConnection.getConnection();
            if (!CRUD_DATABASE.equals(connection.getCatalog())) {
                throw new IllegalStateException("La base CRUD active n'est pas la base de test.");
            }

            String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ?";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, CRUD_DATABASE);
                try (ResultSet results = statement.executeQuery()) {
                    if (!results.next() || results.getInt(1) != 0) {
                        throw new IllegalStateException(
                                "La base testpersonne_crud_test doit etre vide avant les tests.");
                    }
                }
            }
        } finally {
            dbConnection.setNomDB(DEFAULT_DATABASE);
        }
    }

    @BeforeEach
    void createAndPopulatePersonneTable() throws SQLException {
        tableCreatedByTest = false;
        dbConnection.setNomDB(CRUD_DATABASE);
        Connection connection = dbConnection.getConnection();
        if (!CRUD_DATABASE.equals(connection.getCatalog())) {
            throw new IllegalStateException("Refus de creer une table hors de la base CRUD de test.");
        }

        String tableQuery = "SELECT COUNT(*) FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_name = 'personne'";
        try (PreparedStatement statement = connection.prepareStatement(tableQuery)) {
            statement.setString(1, CRUD_DATABASE);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next() || results.getInt(1) != 0) {
                    throw new IllegalStateException(
                            "La table personne existe deja; elle ne sera pas supprimee.");
                }
            }
        }

        Personne.createTable();
        tableCreatedByTest = true;
        new Personne("Spielberg", "Steven").save();
        new Personne("Scott", "Ridley").save();
        new Personne("Kubrick", "Stanley").save();
        new Personne("Fincher", "David").save();
    }

    @AfterEach
    void deleteTestTableAndRestoreDefaultDatabase() throws SQLException {
        try {
            if (tableCreatedByTest) {
                Connection connection = dbConnection.getConnection();
                if (!CRUD_DATABASE.equals(connection.getCatalog())) {
                    throw new IllegalStateException(
                            "Refus de supprimer personne hors de la base CRUD de test.");
                }
                Personne.deleteTable();
                tableCreatedByTest = false;

                String sql = "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = ? AND table_name = 'personne'";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, CRUD_DATABASE);
                    try (ResultSet results = statement.executeQuery()) {
                        if (!results.next() || results.getInt(1) != 0) {
                            throw new IllegalStateException("La table personne existe encore apres le test.");
                        }
                    }
                }
            }
        } finally {
            dbConnection.setNomDB(DEFAULT_DATABASE);
        }
    }

    @Test
    void findAllReturnsTheFourProvidedPeople() {
        ArrayList<Personne> personnes = Personne.findAll();
        Map<Integer, String> actual = new HashMap<>();

        for (Personne personne : personnes) {
            actual.put(personne.getId(), personne.getNom() + ", " + personne.getPrenom());
        }

        Map<Integer, String> expected = Map.of(
                1, "Spielberg, Steven",
                2, "Scott, Ridley",
                3, "Kubrick, Stanley",
                4, "Fincher, David");
        assertEquals(4, personnes.size());
        assertEquals(expected, actual);
    }

    @Test
    void findByIdReturnsMatchingPersonOrNull() {
        Personne personne = Personne.findById(2);

        assertNotNull(personne);
        assertEquals("Scott", personne.getNom());
        assertEquals("Ridley", personne.getPrenom());
        assertNull(Personne.findById(-1));
    }

    @Test
    void findByNameReturnsMatchingPeopleOrAnEmptyList() {
        ArrayList<Personne> personnes = Personne.findByName("Scott");

        assertEquals(1, personnes.size());
        assertEquals(2, personnes.get(0).getId());
        assertEquals("Ridley", personnes.get(0).getPrenom());
        assertEquals(0, Personne.findByName("NomInexistant").size());
    }

    @Test
    void newPersonStartsWithoutDatabaseId() {
        Personne personne = new Personne("Nouveau", "Test");

        assertEquals(-1, personne.getId());
    }

    @Test
    void saveInsertsPersonAndAssignsGeneratedId() {
        Personne personne = new Personne("Nouveau", "Test");

        personne.save();

        assertTrue(personne.getId() > 0);
        Personne savedPersonne = Personne.findById(personne.getId());
        assertNotNull(savedPersonne);
        assertEquals("Nouveau", savedPersonne.getNom());
        assertEquals("Test", savedPersonne.getPrenom());
        assertEquals(5, Personne.findAll().size());
    }

    @Test
    void saveUpdatesExistingPersonWithoutCreatingADuplicate() {
        Personne personne = Personne.findById(2);
        assertNotNull(personne);

        personne.setNom("Scott-Updated");
        personne.setPrenom("Ridley-Updated");
        personne.save();

        Personne updatedPersonne = Personne.findById(2);
        assertNotNull(updatedPersonne);
        assertEquals("Scott-Updated", updatedPersonne.getNom());
        assertEquals("Ridley-Updated", updatedPersonne.getPrenom());
        assertEquals(1, Personne.findByName("Scott-Updated").size());
        assertEquals(0, Personne.findByName("Scott").size());
        assertEquals(4, Personne.findAll().size());
    }

    @Test
    void deleteRemovesPersonResetsIdAndCanBeRepeated() {
        Personne personne = Personne.findById(3);
        assertNotNull(personne);
        int deletedId = personne.getId();

        personne.delete();

        assertEquals(-1, personne.getId());
        assertNull(Personne.findById(deletedId));
        assertEquals(3, Personne.findAll().size());

        personne.delete();

        assertEquals(-1, personne.getId());
        assertEquals(3, Personne.findAll().size());
    }

    @Test
    void testUsesOnlyTheDedicatedCrudDatabase() throws SQLException {
        assertEquals(CRUD_DATABASE, dbConnection.getConnection().getCatalog());
        assertEquals(4, Personne.findAll().size());
    }
}
