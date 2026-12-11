package activeRecord;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

public class Film {

    private int id;
    private String titre;
    private int id_real;

    public Film(String titre, Personne realisateur) {
        this.id = -1;
        this.titre = titre;
        this.id_real = realisateur.getId();
    }

    private Film(int id, String titre, int id_real) {
        this.id = id;
        this.titre = titre;
        this.id_real = id_real;
    }

    public int getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public int getId_real() {
        return id_real;
    }

    public static void createTable() {
        String sql = "CREATE TABLE film ("
                + "id INT(11) NOT NULL AUTO_INCREMENT, "
                + "titre VARCHAR(40) NOT NULL, "
                + "id_rea INT(11) DEFAULT NULL, "
                + "PRIMARY KEY (id), "
                + "KEY id_rea (id_rea), "
                + "CONSTRAINT film_ibfk_1 FOREIGN KEY (id_rea) REFERENCES personne (id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=latin1";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de creer la table film.", e);
        }
    }

    public static void deleteTable() {
        String sql = "DROP TABLE film";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer la table film.", e);
        }
    }

    public void save() throws RealisateurAbsentException {
        if (id_real == -1) {
            throw new RealisateurAbsentException(
                    "Le realisateur doit etre enregistre avant de sauvegarder le film.");
        }

        if (id == -1) {
            saveNew();
        } else {
            update();
        }
    }

    private void saveNew() {
        String sql = "INSERT INTO film (titre, id_rea) VALUES (?, ?)";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, titre);
            statement.setInt(2, id_real);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("L'insertion du film a echoue.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new SQLException("Aucun identifiant genere pour le film.");
                }
                id = generatedKeys.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'inserer le film.", e);
        }
    }

    private void update() {
        String sql = "UPDATE film SET titre = ?, id_rea = ? WHERE id = ?";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setString(1, titre);
            statement.setInt(2, id_real);
            statement.setInt(3, id);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Aucun film mis a jour pour l'identifiant " + id + ".");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de mettre a jour le film.", e);
        }
    }

    public void delete() {
        if (id == -1) {
            return;
        }

        String sql = "DELETE FROM film WHERE id = ?";
        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setInt(1, id);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Aucun film supprime pour l'identifiant " + id + ".");
            }
            id = -1;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer le film.", e);
        }
    }

    public static Film findById(int id) {
        String sql = "SELECT id, titre, id_rea FROM film WHERE id = ?";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return new Film(
                            results.getInt("id"),
                            results.getString("titre"),
                            results.getInt("id_rea"));
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de rechercher le film par identifiant.", e);
        }
    }

    public static ArrayList<Film> findByRealisateur(Personne personne) {
        ArrayList<Film> films = new ArrayList<>();
        String sql = "SELECT id, titre, id_rea FROM film WHERE id_rea = ? ORDER BY id";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setInt(1, personne.getId());
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    films.add(new Film(
                            results.getInt("id"),
                            results.getString("titre"),
                            results.getInt("id_rea")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de rechercher les films par realisateur.", e);
        }

        return films;
    }

    public Personne getRealisateur() {
        return Personne.findById(id_real);
    }
}
