package services.auth;
import models.*;
import utils.MyDatabase;
import utils.DeviceUtils;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
public class HistoriqueConnexionService {
    private Connection connection;
    public HistoriqueConnexionService() {
        this.connection = MyDatabase.getInstance().getConnection();
    }
    public HistoriqueConnexion recordLogin(int userId, boolean success, String failureReason) throws SQLException {
        String ipAddress = DeviceUtils.getLocalIpAddress();
        String deviceInfo = DeviceUtils.getDeviceInfo();
        String sql = """
            INSERT INTO historique_connexion (id_utilisateur, ip_address, device_info, browser_info, statut, raison_echec)
            VALUES (?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, ipAddress);
            pstmt.setString(3, deviceInfo);
            pstmt.setString(4, System.getProperty("os.name") + " - JavaFX App");
            pstmt.setString(5, success ? "SUCCESS" : "FAILED");
            pstmt.setString(6, failureReason);
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        HistoriqueConnexion history = new HistoriqueConnexion();
                        history.setIdHistorique(rs.getInt(1));
                        history.setIdUtilisateur(userId);
                        history.setIpAddress(ipAddress);
                        history.setDeviceInfo(deviceInfo);
                        history.setDateConnexion(LocalDateTime.now());
                        history.setStatut(success ? "SUCCESS" : "FAILED");
                        System.out.println("[LOG] Login " + (success ? "SUCCESS" : "FAILED") + " - User: " + userId + ", IP: " + ipAddress);
                        return history;
                    }
                }
            }
        }
        return null;
    }
    public List<HistoriqueConnexion> getHistoryByUser(int userId) throws SQLException {
        List<HistoriqueConnexion> history = new ArrayList<>();
        String sql = "SELECT * FROM historique_connexion WHERE id_utilisateur = ? ORDER BY date_connexion DESC";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    history.add(mapResultSetToHistory(rs));
                }
            }
        }
        return history;
    }
    public List<HistoriqueConnexion> getRecentHistory(int userId, int limit) throws SQLException {
        List<HistoriqueConnexion> history = new ArrayList<>();
        String sql = "SELECT * FROM historique_connexion WHERE id_utilisateur = ? ORDER BY date_connexion DESC LIMIT ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, limit);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    history.add(mapResultSetToHistory(rs));
                }
            }
        }
        return history;
    }
    public List<HistoriqueConnexion> getAllHistory() throws SQLException {
        List<HistoriqueConnexion> history = new ArrayList<>();
        String sql = "SELECT * FROM historique_connexion ORDER BY date_connexion DESC";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                history.add(mapResultSetToHistory(rs));
            }
        }
        return history;
    }
    public int getRecentFailedAttempts(int userId, int minutes) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM historique_connexion
            WHERE id_utilisateur = ? AND statut = 'FAILED'
            AND date_connexion > DATE_SUB(NOW(), INTERVAL ? MINUTE)
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, minutes);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }
    private HistoriqueConnexion mapResultSetToHistory(ResultSet rs) throws SQLException {
        HistoriqueConnexion history = new HistoriqueConnexion();
        history.setIdHistorique(rs.getInt("id_historique"));
        history.setIdUtilisateur(rs.getInt("id_utilisateur"));
        history.setIpAddress(rs.getString("ip_address"));
        history.setDeviceInfo(rs.getString("device_info"));
        history.setBrowserInfo(rs.getString("browser_info"));
        history.setStatut(rs.getString("statut"));
        history.setRaisonEchec(rs.getString("raison_echec"));
        Timestamp dateConnexion = rs.getTimestamp("date_connexion");
        if (dateConnexion != null) {
            history.setDateConnexion(dateConnexion.toLocalDateTime());
        }
        return history;
    }
    public HistoriqueConnexion findBySessionToken(String token) throws SQLException {
        String sql = "SELECT * FROM historique_connexion WHERE session_token = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, token);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToHistory(rs);
                }
            }
        }
        return null;
    }
    public boolean hasSuspiciousActivity(int userId) throws SQLException {
        String sql = "SELECT COUNT(DISTINCT ip_address) FROM historique_connexion " +
                     "WHERE id_utilisateur = ? AND date_connexion > DATE_SUB(NOW(), INTERVAL 1 HOUR)";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int distinctIps = rs.getInt(1);
                    return distinctIps > 3;
                }
            }
        }
        return false;
    }
}
