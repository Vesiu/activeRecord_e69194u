package activeRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class TestFilm {

    private static final String DEFAULT_DATABASE = "testpersonne";
    private static final String CRUD_DATABASE = "testpersonne_crud_test";

    private final DBConnection dbConnection = DBConnection.getInstance();
    private boolean personneTableCreatedByTest;
    private boolean filmTableCreatedByTest;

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
    void createAndPopulateTables() throws SQLException, RealisateurAbsentException {
        personneTableCreatedByTest = false;
        filmTableCreatedByTest = false;
        dbConnection.setNomDB(CRUD_DATABASE);
        Connection connection = dbConnection.getConnection();
        verifyCrudDatabase(connection);
        assertCrudDatabaseIsEmpty(connection);

        Personne.createTable();
        personneTableCreatedByTest = true;
        new Personne("Spielberg", "Steven").save();
        new Personne("Scott", "Ridley").save();
        new Personne("Kubrick", "Stanley").save();
        new Personne("Fincher", "David").save();

        Film.createTable();
        filmTableCreatedByTest = true;
        addFilm("Arche perdue", 1);
        addFilm("Alien", 2);
        addFilm("Temple Maudit", 1);
        addFilm("Blade Runner", 2);
        addFilm("Alien3", 4);
        addFilm("Fight Club", 4);
        addFilm("Orange Mecanique", 3);
    }

    @AfterEach
    void deleteTablesAndRestoreDefaultDatabase() throws SQLException {
        try {
            if (filmTableCreatedByTest) {
                verifyCrudDatabase(dbConnection.getConnection());
                Film.deleteTable();
                filmTableCreatedByTest = false;
            }
            if (personneTableCreatedByTest) {
                verifyCrudDatabase(dbConnection.getConnection());
                Personne.deleteTable();
                personneTableCreatedByTest = false;
            }

            Connection connection = dbConnection.getConnection();
            verifyCrudDatabase(connection);
            assertCrudDatabaseIsEmpty(connection);
        } finally {
            dbConnection.setNomDB(DEFAULT_DATABASE);
        }
    }

    private static void addFilm(String titre, int idRealisateur) throws RealisateurAbsentException {
        Personne realisateur = Personne.findById(idRealisateur);
        if (realisateur == null) {
            throw new IllegalStateException("Le realisateur de test est introuvable.");
        }
        new Film(titre, realisateur).save();
    }

    private static void verifyCrudDatabase(Connection connection) throws SQLException {
        if (!CRUD_DATABASE.equals(connection.getCatalog())) {
            throw new IllegalStateException("Refus d'effectuer une operation hors de la base CRUD de test.");
        }
    }

    private static void assertCrudDatabaseIsEmpty(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CRUD_DATABASE);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next() || results.getInt(1) != 0) {
                    throw new IllegalStateException("La base CRUD de test doit etre vide.");
                }
            }
        }
    }

    @Test
    void constructorSetsTitleRealizerAndInitialId() {
        Personne realisateur = Personne.findById(1);
        assertNotNull(realisateur);

        Film film = new Film("Nouveau film", realisateur);

        assertEquals(-1, film.getId());
        assertEquals("Nouveau film", film.getTitre());
        assertEquals(1, film.getId_real());
    }

    @Test
    void findByIdReturnsAnExistingFilm() {
        Film film = Film.findById(1);

        assertNotNull(film);
        assertEquals(1, film.getId());
        assertEquals("Arche perdue", film.getTitre());
        assertEquals(1, film.getId_real());
    }

    @Test
    void findByIdReturnsNullWhenFilmDoesNotExist() {
        assertNull(Film.findById(-1));
    }

    @Test
    void getRealisateurReturnsTheMatchingPerson() {
        Film film = Film.findById(5);
        assertNotNull(film);

        Personne realisateur = film.getRealisateur();

        assertNotNull(realisateur);
        assertEquals(4, realisateur.getId());
        assertEquals("Fincher", realisateur.getNom());
        assertEquals("David", realisateur.getPrenom());
    }

    @Test
    void multipleFilmsResolveToTheirDifferentRealizers() {
        Map<Integer, Integer> expectedRealizerByFilm = Map.of(
                1, 1,
                2, 2,
                3, 1,
                4, 2,
                5, 4,
                6, 4,
                7, 3);

        for (Map.Entry<Integer, Integer> entry : expectedRealizerByFilm.entrySet()) {
            Film film = Film.findById(entry.getKey());
            assertNotNull(film);
            assertEquals(entry.getValue(), film.getId_real());

            Personne realisateur = film.getRealisateur();
            assertNotNull(realisateur);
            assertEquals(entry.getValue(), realisateur.getId());
        }
    }

    @Test
    void saveInsertsFilmAndAssignsGeneratedId() throws RealisateurAbsentException {
        Personne realisateur = Personne.findById(1);
        Film film = new Film("Nouveau film", realisateur);

        film.save();

        assertTrue(film.getId() > 0);
        Film savedFilm = Film.findById(film.getId());
        assertNotNull(savedFilm);
        assertEquals("Nouveau film", savedFilm.getTitre());
        assertEquals(1, savedFilm.getId_real());
        assertEquals(3, Film.findByRealisateur(realisateur).size());
    }

    @Test
    void saveUpdatesFilmTitleWithoutAddingADuplicate() throws RealisateurAbsentException {
        Film film = Film.findById(2);
        assertNotNull(film);
        int filmId = film.getId();

        film.setTitre("Alien modifie");
        film.save();

        Film updatedFilm = Film.findById(filmId);
        assertNotNull(updatedFilm);
        assertEquals("Alien modifie", updatedFilm.getTitre());
        assertEquals(2, Film.findByRealisateur(updatedFilm.getRealisateur()).size());
    }

    @Test
    void deleteRemovesFilmResetsIdAndCanBeRepeated() {
        Film film = Film.findById(3);
        assertNotNull(film);
        int filmId = film.getId();

        film.delete();

        assertEquals(-1, film.getId());
        assertNull(Film.findById(filmId));
        assertEquals(1, Film.findByRealisateur(Personne.findById(1)).size());

        film.delete();

        assertEquals(-1, film.getId());
        assertEquals(1, Film.findByRealisateur(Personne.findById(1)).size());
    }

    @Test
    void findByRealisateurReturnsTheMatchingFilms() {
        Personne realisateur = Personne.findById(4);
        assertNotNull(realisateur);

        ArrayList<Film> films = Film.findByRealisateur(realisateur);

        assertEquals(2, films.size());
        assertEquals(5, films.get(0).getId());
        assertEquals(6, films.get(1).getId());
    }

    @Test
    void findByRealisateurReturnsAnEmptyListWhenThereAreNoFilms() {
        Personne realisateur = new Personne("Nouveau", "Realisateur");
        realisateur.save();

        assertEquals(0, Film.findByRealisateur(realisateur).size());
    }

    @Test
    void saveRejectsFilmWhoseRealizerHasNoDatabaseId() {
        Personne realisateur = new Personne("Absent", "Realisateur");
        Film film = new Film("Film sans realisateur en base", realisateur);

        assertThrows(RealisateurAbsentException.class, film::save);
        assertEquals(-1, film.getId());
    }
}
