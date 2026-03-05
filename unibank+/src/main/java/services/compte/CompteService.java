package services.compte;

import models.Compte;
import models.TypeCompte;
import utils.MyDatabase;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CompteService {

    private Connection connection;

    public CompteService() {
        this.connection = MyDatabase.getInstance().getConnection();
    }

    public String generateNumeroCompte() {
        return "UB" + String.format("%010d", (long) (Math.random() * 9999999999L));
    }

    public Compte createCompte(int idUtilisateur, TypeCompte typeCompte) throws SQLException {
        String numero = generateNumeroCompte();
        String sql = "INSERT INTO compte (id_utilisateur, numero_compte, solde, type_compte) VALUES (?, ?, 0, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idUtilisateur);
            ps.setString(2, numero);
            ps.setString(3, typeCompte.name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    Compte compte = new Compte(idUtilisateur, numero, typeCompte);
                    compte.setIdCompte(rs.getInt(1));
                    return compte;
                }
            }
        }
        return null;
    }

    public Compte getCompteByUserId(int userId) throws SQLException {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email
            FROM compte c
            JOIN utilisateur u ON c.id_utilisateur = u.id_utilisateur
            WHERE c.id_utilisateur = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCompte(rs);
                }
            }
        }
        return null;
    }

    public Compte getCompteByNumero(String numero) throws SQLException {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email
            FROM compte c
            JOIN utilisateur u ON c.id_utilisateur = u.id_utilisateur
            WHERE c.numero_compte = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCompte(rs);
                }
            }
        }
        return null;
    }

    public Compte getCompteById(int compteId) throws SQLException {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email
            FROM compte c
            JOIN utilisateur u ON c.id_utilisateur = u.id_utilisateur
            WHERE c.id_compte = ?
        """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapCompte(rs);
                }
            }
        }
        return null;
    }

    public List<Compte> getAllComptes() throws SQLException {
        String sql = """
            SELECT c.*, u.nom, u.prenom, u.email
            FROM compte c
            JOIN utilisateur u ON c.id_utilisateur = u.id_utilisateur
            ORDER BY c.date_creation DESC
        """;
        List<Compte> comptes = new ArrayList<>();
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                comptes.add(mapCompte(rs));
            }
        }
        return comptes;
    }

    public void updateSolde(int compteId, double newSolde) throws SQLException {
        String sql = "UPDATE compte SET solde = ? WHERE id_compte = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDouble(1, newSolde);
            ps.setInt(2, compteId);
            ps.executeUpdate();
        }
    }

    public void toggleActive(int compteId) throws SQLException {
        String sql = "UPDATE compte SET est_actif = NOT est_actif WHERE id_compte = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, compteId);
            ps.executeUpdate();
        }
    }

    public int getTotalComptes() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM compte")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int getActiveComptes() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM compte WHERE est_actif = TRUE")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public double getTotalSolde() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COALESCE(SUM(solde), 0) FROM compte WHERE est_actif = TRUE")) {
            return rs.next() ? rs.getDouble(1) : 0;
        }
    }

    public boolean hasCompte(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM compte WHERE id_utilisateur = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public void updateTypeCompte(int compteId, TypeCompte newType) throws SQLException {
        String sql = "UPDATE compte SET type_compte = ? WHERE id_compte = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, newType.name());
            ps.setInt(2, compteId);
            ps.executeUpdate();
        }
    }

    private Compte mapCompte(ResultSet rs) throws SQLException {
        Compte c = new Compte();
        c.setIdCompte(rs.getInt("id_compte"));
        c.setIdUtilisateur(rs.getInt("id_utilisateur"));
        c.setNumeroCompte(rs.getString("numero_compte"));
        c.setSolde(rs.getDouble("solde"));
        c.setTypeCompte(TypeCompte.valueOf(rs.getString("type_compte")));
        Timestamp ts = rs.getTimestamp("date_creation");
        if (ts != null) c.setDateCreation(ts.toLocalDateTime());
        c.setEstActif(rs.getBoolean("est_actif"));
        c.setNomClient(rs.getString("nom"));
        c.setPrenomClient(rs.getString("prenom"));
        c.setEmailClient(rs.getString("email"));
        return c;
    }
}
