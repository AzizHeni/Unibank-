package services.Reclamtion;

import models.Reponse;
import utils.MyDatabase;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReponseService {

    private final Connection conn;

    // ================= CONSTRUCTEUR =================
    public ReponseService() {
        conn = MyDatabase.getInstance().getConnection();
        if (conn == null) {
            throw new RuntimeException(
                    "❌ Connexion à la base de données non établie"
            );
        }
    }

    // ================= AJOUTER UNE RÉPONSE =================
    public void ajouter(Reponse r) {

        String sql =
                "INSERT INTO reponse (id_reclamation, contenu, auteur, lu) " +
                        "VALUES (?, ?, ?, 0)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, r.getIdReclamation());
            ps.setString(2, r.getContenu());
            ps.setString(3, r.getAuteur());
            ps.executeUpdate();

        } catch (SQLException e) {
            System.out.println("❌ Erreur ajout réponse : " + e.getMessage());
        }
    }

    // ================= RÉPONSES PAR RÉCLAMATION =================
    public List<Reponse> getByReclamation(int idReclamation) {

        List<Reponse> list = new ArrayList<>();
        String sql =
                "SELECT * FROM reponse " +
                        "WHERE id_reclamation = ? " +
                        "ORDER BY date_reponse ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idReclamation);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Reponse r = new Reponse(
                        rs.getInt("id"),
                        rs.getInt("id_reclamation"),
                        rs.getString("contenu"),
                        rs.getString("date_reponse"),
                        rs.getString("auteur")
                );
                list.add(r);
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur chargement réponses : " + e.getMessage());
        }

        return list;
    }

    // ================= 🔔 NOTIFICATIONS CLIENT =================
    public List<Reponse> getReponsesNonLues(int idUser) {

        List<Reponse> list = new ArrayList<>();

        String sql =
                "SELECT r.* FROM reponse r " +
                        "JOIN reclamation rc ON r.id_reclamation = rc.id " +
                        "WHERE rc.id_user = ? AND r.lu = 0";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Reponse r = new Reponse(
                        rs.getInt("id"),
                        rs.getInt("id_reclamation"),
                        rs.getString("contenu"),
                        rs.getString("date_reponse"),
                        rs.getString("auteur")
                );
                list.add(r);
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur notifications : " + e.getMessage());
        }

        return list;
    }

    // ================= MARQUER COMME LUE =================
    public void marquerCommeLue(int idReponse) {

        String sql = "UPDATE reponse SET lu = 1 WHERE id = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idReponse);
            ps.executeUpdate();

        } catch (SQLException e) {
            System.out.println("❌ Erreur mise à jour notification : " + e.getMessage());
        }
    }

    // ================= SUPPRIMER UNE RÉPONSE =================
    public void supprimer(Reponse r) {
        String sql = "DELETE FROM reponse WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, r.getId()); // <-- juste l'id de la réponse
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("❌ Erreur suppression réponse : " + e.getMessage());
        }
    }

    public void modifier(Reponse r) {
        String sql = "UPDATE reponse SET contenu = ? WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getContenu());
            ps.setInt(2, r.getId()); // ID de la réponse
            ps.executeUpdate();
        } catch (SQLException e) {
            System.out.println("❌ Erreur modification réponse : " + e.getMessage());
        }
    }



}
