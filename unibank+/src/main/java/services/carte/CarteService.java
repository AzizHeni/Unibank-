package services.carte;

import models.Carte;
import utils.MyDatabase;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for managing Carte (bank card) CRUD operations.
 * Adapted for the unibank+ project using MyDatabase connection.
 */
public class CarteService {

    private Connection getConnection() {
        return MyDatabase.getInstance().getConnection();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ADD – client submits a card request
    // ──────────────────────────────────────────────────────────────────────────
    public int addCarte(Carte c) {
        String sql = "INSERT INTO cartes (user_id, type_carte, nom, prenom, adresse, bank, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, c.getUserId());
            ps.setString(2, c.getTypeCarte());
            ps.setString(3, c.getNom());
            ps.setString(4, c.getPrenom());
            ps.setString(5, c.getAdresse());
            ps.setString(6, c.getBank());
            ps.setString(7, c.getStatus());
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET BY USER
    // ──────────────────────────────────────────────────────────────────────────
    public List<Carte> getCartesByUser(int userId) {
        List<Carte> list = new ArrayList<>();
        String sql = "SELECT * FROM cartes WHERE user_id = ?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Carte c = mapRow(rs);
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET ALL
    // ──────────────────────────────────────────────────────────────────────────
    public List<Carte> getAllCartes() {
        List<Carte> list = new ArrayList<>();
        String sql = "SELECT * FROM cartes";
        try {
            Statement st = getConnection().createStatement();
            ResultSet rs = st.executeQuery(sql);
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // APPROVE – agent approves a card request, generates card number + security
    // ──────────────────────────────────────────────────────────────────────────
    public String approveCarte(int id) {
        String generatedPin = null;
        try {
            Connection cnx = getConnection();

            // 1. Generate card number
            String cardNumber = "4532 " +
                    (int)(Math.random() * 9000 + 1000) + " " +
                    (int)(Math.random() * 9000 + 1000) + " " +
                    (int)(Math.random() * 9000 + 1000);

            java.time.YearMonth future = java.time.YearMonth.now().plusYears(3);
            String expiration = future.getMonthValue() + "/" + (future.getYear() % 100);

            // 2. Update carte
            PreparedStatement psUpdate = cnx.prepareStatement(
                "UPDATE cartes SET status='APPROUVEE', card_number=?, expiration_date=? WHERE id=?");
            psUpdate.setString(1, cardNumber);
            psUpdate.setString(2, expiration);
            psUpdate.setInt(3, id);
            psUpdate.executeUpdate();

            // 3. Generate PIN + CVV
            generatedPin = String.valueOf((int)(Math.random() * 9000 + 1000));
            String cvv = String.valueOf((int)(Math.random() * 900 + 100));

            // 4. Hash PIN
            String hashedPin = utils.HashUtil.hashPin(generatedPin);

            // 5. Delete old security record (if any)
            PreparedStatement psDelete = cnx.prepareStatement(
                "DELETE FROM card_security WHERE carte_id=?");
            psDelete.setInt(1, id);
            psDelete.executeUpdate();

            // 6. Insert new security record
            PreparedStatement psInsert = cnx.prepareStatement(
                "INSERT INTO card_security (carte_id, pin_code, cvv, failed_attempts, is_locked) " +
                "VALUES (?, ?, ?, 0, 0)");
            psInsert.setInt(1, id);
            psInsert.setString(2, hashedPin);
            psInsert.setString(3, cvv);
            psInsert.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
        return generatedPin;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // UPDATE (type + address only)
    // ──────────────────────────────────────────────────────────────────────────
    public void updateCarte(Carte c) {
        String sql = "UPDATE cartes SET type_carte=?, adresse=? WHERE id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setString(1, c.getTypeCarte());
            ps.setString(2, c.getAdresse());
            ps.setInt(3, c.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BLOCK
    // ──────────────────────────────────────────────────────────────────────────
    public void blockCarte(int id) {
        updateStatus(id, "BLOQUEE");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // REFUSE
    // ──────────────────────────────────────────────────────────────────────────
    public void refuseCarte(int id) {
        updateStatus(id, "REFUSEE");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // DELETE
    // ──────────────────────────────────────────────────────────────────────────
    public void deleteCarte(int id) {
        String sql = "DELETE FROM cartes WHERE id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ALIMENTER (top-up balance)
    // ──────────────────────────────────────────────────────────────────────────
    public void alimenterCarte(int carteId, double montant) {
        String sql = "UPDATE cartes SET solde = solde + ? WHERE id = ?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setDouble(1, montant);
            ps.setInt(2, carteId);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // GET CLIENT PHONE (for SMS notifications) – uses utilisateur table
    // ──────────────────────────────────────────────────────────────────────────
    public String getClientPhone(int carteId) {
        String sql = "SELECT u.telephone FROM utilisateur u " +
                     "JOIN cartes c ON u.id_utilisateur = c.user_id " +
                     "WHERE c.id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setInt(1, carteId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("telephone");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // PRIVATE HELPERS
    // ──────────────────────────────────────────────────────────────────────────
    private void updateStatus(int id, String status) {
        String sql = "UPDATE cartes SET status=? WHERE id=?";
        try {
            PreparedStatement ps = getConnection().prepareStatement(sql);
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private Carte mapRow(ResultSet rs) throws SQLException {
        Carte c = new Carte(
                rs.getInt("id"),
                rs.getInt("user_id"),
                rs.getString("type_carte"),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getString("adresse"),
                rs.getString("bank"),
                rs.getString("status"),
                rs.getString("card_number"),
                rs.getString("expiration_date")
        );
        c.setSolde(rs.getDouble("solde"));
        return c;
    }
}
