package activeRecord;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;

public class Personne {

    private int id;
    private String nom;
    private String prenom;

    public Personne(String nom, String prenom) {
        this.id = -1;
        this.nom = nom;
        this.prenom = prenom;
    }

    private Personne(int id, String nom, String prenom) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public static void createTable() {
        String sql = "CREATE TABLE personne ("
                + "id INT(11) NOT NULL AUTO_INCREMENT, "
                + "nom VARCHAR(40) NOT NULL, "
                + "prenom VARCHAR(40) NOT NULL, "
                + "PRIMARY KEY (id)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=latin1";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de creer la table personne.", e);
        }
    }

    public static void deleteTable() {
        String sql = "DROP TABLE personne";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer la table personne.", e);
        }
    }

    public void save() {
        if (id == -1) {
            saveNew();
        } else {
            update();
        }
    }

    private void saveNew() {
        String sql = "INSERT INTO personne (nom, prenom) VALUES (?, ?)";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, nom);
            statement.setString(2, prenom);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("L'insertion de la personne a echoue.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new SQLException("Aucun identifiant genere pour la personne.");
                }
                id = generatedKeys.getInt(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'inserer la personne.", e);
        }
    }

    private void update() {
        String sql = "UPDATE personne SET nom = ?, prenom = ? WHERE id = ?";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setString(1, nom);
            statement.setString(2, prenom);
            statement.setInt(3, id);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Aucune personne mise a jour pour l'identifiant " + id + ".");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de mettre a jour la personne.", e);
        }
    }

    public void delete() {
        if (id == -1) {
            return;
        }

        String sql = "DELETE FROM personne WHERE id = ?";
        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setInt(1, id);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Aucune personne supprimee pour l'identifiant " + id + ".");
            }
            id = -1;
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de supprimer la personne.", e);
        }
    }

    public static ArrayList<Personne> findAll() {
        ArrayList<Personne> personnes = new ArrayList<>();
        String sql = "SELECT id, nom, prenom FROM personne ORDER BY id";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                personnes.add(fromResultSet(results));
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de recuperer les personnes.", e);
        }

        return personnes;
    }

    public static Personne findById(int id) {
        String sql = "SELECT id, nom, prenom FROM personne WHERE id = ?";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return fromResultSet(results);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de rechercher la personne par identifiant.", e);
        }
    }

    public static ArrayList<Personne> findByName(String nom) {
        ArrayList<Personne> personnes = new ArrayList<>();
        String sql = "SELECT id, nom, prenom FROM personne WHERE nom = ? ORDER BY id";

        try (PreparedStatement statement = DBConnection.getInstance()
                .getConnection().prepareStatement(sql)) {
            statement.setString(1, nom);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    personnes.add(fromResultSet(results));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible de rechercher les personnes par nom.", e);
        }

        return personnes;
    }

    private static Personne fromResultSet(ResultSet results) throws SQLException {
        return new Personne(
                results.getInt("id"),
                results.getString("nom"),
                results.getString("prenom"));
    }

    @Override
    public String toString() {
        return "Personne{id=" + id + ", nom='" + nom + "', prenom='" + prenom + "'}";
    }
}
