package services.Reclamtion;



import models.Reclamation;
import utils.MyDatabase;

import java.sql.*;
import java.util.*;

public class ReclamationService implements IService<Reclamation> {

    private Connection connection;

    public ReclamationService() {
        this.connection =MyDatabase.getInstance().getConnection();
    }

    // ================= ADD =================
    @Override
    public void add(Reclamation reclamation) {
        String SQL = "INSERT INTO reclamation (sujet, description, statut, id_user, date_reclamation, sentiment, image_path, image_analyse, image_appropriate, date_analyse_image) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = connection.prepareStatement(SQL, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, reclamation.getSujet());
            ps.setString(2, reclamation.getDescription());
            ps.setString(3, reclamation.getStatut());
            ps.setInt(4, reclamation.getIdUser());
            ps.setString(5, reclamation.getDateReclamation());
            ps.setString(6, reclamation.getSentiment());

            // Nouveaux champs
            ps.setString(7, reclamation.getImagePath());
            ps.setString(8, reclamation.getImageAnalyse());
            ps.setBoolean(9, reclamation.isImageAppropriate());
            ps.setString(10, reclamation.getDateAnalyseImage());

            int affectedRows = ps.executeUpdate();

            if (affectedRows > 0) {
                ResultSet rs = ps.getGeneratedKeys();
                if (rs.next()) {
                    reclamation.setId(rs.getInt(1));
                    System.out.println("✅ Réclamation ajoutée avec ID: " + reclamation.getId());
                    System.out.println("   Sujet: " + reclamation.getSujet());
                    System.out.println("   Image: " + (reclamation.getImagePath() != null ? "Oui" : "Non"));
                }
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur add : " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ================= UPDATE =================
    @Override
    public void update(Reclamation reclamation) {
        String SQL = "UPDATE reclamation SET sujet = ?, description = ?, statut = ?, id_user = ?, sentiment = ? WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ps.setString(1, reclamation.getSujet());
            ps.setString(2, reclamation.getDescription());
            ps.setString(3, reclamation.getStatut());
            ps.setInt(4, reclamation.getIdUser());
            ps.setString(5, reclamation.getSentiment());
            ps.setInt(6, reclamation.getId());

            int affectedRows = ps.executeUpdate();
            System.out.println("✅ Réclamation #" + reclamation.getId() + " mise à jour");

        } catch (SQLException e) {
            System.out.println("❌ Erreur update : " + e.getMessage());
        }
    }

    // ================= DELETE =================
    @Override
    public void delete(Reclamation reclamation) {
        String SQL = "DELETE FROM reclamation WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ps.setInt(1, reclamation.getId());
            int affectedRows = ps.executeUpdate();
            System.out.println("✅ Réclamation #" + reclamation.getId() + " supprimée");

        } catch (SQLException e) {
            System.out.println("❌ Erreur delete : " + e.getMessage());
        }
    }

    // ================= GET ALL (CORRIGÉ) =================
    @Override
    public List<Reclamation> getAll() {
        List<Reclamation> reclamations = new ArrayList<>();
        String SQL = "SELECT * FROM reclamation ORDER BY date_reclamation DESC";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                // ⚠️ IMPORTANT: Utiliser le constructeur complet pour avoir l'ID
                Reclamation r = new Reclamation(
                        rs.getString("sujet"),
                        rs.getString("description"),
                        rs.getString("statut"),
                        rs.getInt("id_user"),
                        rs.getString("date_reclamation")
                );

                // 🔴 AJOUTER CETTE LIGNE POUR RÉCUPÉRER L'ID
                r.setId(rs.getInt("id"));

                // Ajouter aussi le sentiment
                r.setSentiment(rs.getString("sentiment"));

                reclamations.add(r);
            }

            System.out.println("📋 " + reclamations.size() + " réclamation(s) chargée(s)");

        } catch (SQLException e) {
            System.out.println("❌ Erreur getAll : " + e.getMessage());
        }

        return reclamations;
    }

    // ================= GET BY ID (NOUVELLE MÉTHODE) =================
    public Reclamation getById(int id) {
        String SQL = "SELECT * FROM reclamation WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                Reclamation r = new Reclamation(
                        rs.getString("sujet"),
                        rs.getString("description"),
                        rs.getString("statut"),
                        rs.getInt("id_user"),
                        rs.getString("date_reclamation")
                );
                r.setId(rs.getInt("id"));
                r.setSentiment(rs.getString("sentiment"));
                return r;
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur getById : " + e.getMessage());
        }

        return null;
    }

    // ================= UPDATE STATUT =================
    public void updateStatut(int id, String statut) {
        String SQL = "UPDATE reclamation SET statut = ? WHERE id = ?";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ps.setString(1, statut);
            ps.setInt(2, id);
            int affectedRows = ps.executeUpdate();
            System.out.println("✅ Statut réclamation #" + id + " mis à jour: " + statut);

        } catch (SQLException e) {
            System.out.println("❌ Erreur updateStatut : " + e.getMessage());
        }
    }

    // ================= FILTRE NEGATIF =================
    public List<Reclamation> getReclamationsNegatives() {
        List<Reclamation> list = new ArrayList<>();
        String SQL = "SELECT * FROM reclamation WHERE sentiment = 'NEGATIF' ORDER BY date_reclamation DESC";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Reclamation r = new Reclamation(
                        rs.getString("sujet"),
                        rs.getString("description"),
                        rs.getString("statut"),
                        rs.getInt("id_user"),
                        rs.getString("date_reclamation")
                );
                r.setId(rs.getInt("id"));
                r.setSentiment(rs.getString("sentiment"));
                list.add(r);
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur filtre négatif : " + e.getMessage());
        }

        return list;
    }

    // ================= TRI PAR SENTIMENT =================
    public List<Reclamation> trierParSentiment() {
        List<Reclamation> list = new ArrayList<>();
        String SQL = "SELECT * FROM reclamation ORDER BY sentiment ASC";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Reclamation r = new Reclamation(
                        rs.getString("sujet"),
                        rs.getString("description"),
                        rs.getString("statut"),
                        rs.getInt("id_user"),
                        rs.getString("date_reclamation")
                );
                r.setId(rs.getInt("id"));
                r.setSentiment(rs.getString("sentiment"));
                list.add(r);
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur tri sentiment : " + e.getMessage());
        }

        return list;
    }

    // ================= STATISTIQUES SENTIMENT =================
    public Map<String, Integer> getStatistiquesSentiment() {
        Map<String, Integer> stats = new HashMap<>();
        String SQL = "SELECT sentiment, COUNT(*) as total FROM reclamation GROUP BY sentiment";

        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                String sentiment = rs.getString("sentiment");
                int total = rs.getInt("total");
                stats.put(sentiment, total);
            }

        } catch (SQLException e) {
            System.out.println("❌ Erreur statistiques : " + e.getMessage());
        }

        return stats;
    }

    // ================= VÉRIFIER SI UNE RÉCLAMATION EXISTE =================
    public boolean exists(int id) {
        String SQL = "SELECT COUNT(*) FROM reclamation WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(SQL)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.out.println("❌ Erreur exists : " + e.getMessage());
        }
        return false;
    }


    // ================= GET RECLAMATIONS BY CLIENT =================
    // ================= GET RECLAMATIONS BY CLIENT (version robuste) =================
    public List<Reclamation> getReclamationsByClient(int clientId) {
        List<Reclamation> reclamations = new ArrayList<>();
        String query = "SELECT * FROM reclamation WHERE id_user = ? ORDER BY date_reclamation DESC";

        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, clientId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                // Récupérer les valeurs avec gestion des null
                String sujet = rs.getString("sujet");
                String description = rs.getString("description");
                String statut = rs.getString("statut");
                int idUser = rs.getInt("id_user");
                String dateReclamation = rs.getString("date_reclamation");
                String sentiment = rs.getString("sentiment");
                String imagePath = rs.getString("image_path");
                String imageAnalyse = rs.getString("image_analyse");
                boolean imageAppropriate = rs.getBoolean("image_appropriate");
                String dateAnalyseImage = rs.getString("date_analyse_image");

                // Créer la réclamation avec le constructeur complet
                Reclamation r = new Reclamation(
                        sujet != null ? sujet : "",
                        description != null ? description : "",
                        statut != null ? statut : "EN_ATTENTE",
                        idUser,
                        dateReclamation != null ? dateReclamation : "",
                        sentiment,
                        imagePath,
                        imageAnalyse,
                        imageAppropriate,
                        dateAnalyseImage
                );

                // Ajouter l'ID
                r.setId(rs.getInt("id"));

                reclamations.add(r);
            }

            System.out.println("📋 " + reclamations.size() + " réclamation(s) chargée(s) pour le client #" + clientId);

        } catch (SQLException e) {
            System.out.println("❌ Erreur getReclamationsByClient : " + e.getMessage());
            e.printStackTrace();
        }

        return reclamations;
    }
}