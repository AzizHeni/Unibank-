package services.auth;
import models.*;
import utils.JwtUtils;
import utils.MyDatabase;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
public class SessionService {
    private Connection connection;
    private static final int SESSION_DURATION_DAYS = 1;
    public SessionService() {
        this.connection = MyDatabase.getInstance().getConnection();
    }
    public Session createOrUpdateSession(int userId, String email) throws SQLException {
        Session existingSession = findSessionByUserId(userId);
        String token = JwtUtils.generateSessionToken(userId, email);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiry = now.plusDays(SESSION_DURATION_DAYS);
        if (existingSession != null) {
            String sql = "UPDATE session SET token = ?, ip_address = ?, device_info = ?, date_debut = ?, date_expiration = ?, est_active = TRUE WHERE id_session = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, token);
                pstmt.setString(2, utils.DeviceUtils.getLocalIpAddress());
                pstmt.setString(3, utils.DeviceUtils.getDeviceInfo());
                pstmt.setTimestamp(4, Timestamp.valueOf(now));
                pstmt.setTimestamp(5, Timestamp.valueOf(expiry));
                pstmt.setInt(6, existingSession.getIdSession());
                pstmt.executeUpdate();
                existingSession.setToken(token);
                existingSession.setDateCreation(now);
                existingSession.setDateExpiration(expiry);
                existingSession.setEstActive(true);
                System.out.println("[LOG] Session updated for user " + userId);
                return existingSession;
            }
        } else {
            String sql = "INSERT INTO session (id_utilisateur, token, ip_address, device_info, date_expiration, est_active) VALUES (?, ?, ?, ?, ?, TRUE)";
            try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setInt(1, userId);
                pstmt.setString(2, token);
                pstmt.setString(3, utils.DeviceUtils.getLocalIpAddress());
                pstmt.setString(4, utils.DeviceUtils.getDeviceInfo());
                pstmt.setTimestamp(5, Timestamp.valueOf(expiry));
                int affectedRows = pstmt.executeUpdate();
                if (affectedRows > 0) {
                    try (ResultSet rs = pstmt.getGeneratedKeys()) {
                        if (rs.next()) {
                            Session session = new Session();
                            session.setIdSession(rs.getInt(1));
                            session.setIdUtilisateur(userId);
                            session.setToken(token);
                            session.setDateCreation(now);
                            session.setDateExpiration(expiry);
                            session.setEstActive(true);
                            System.out.println("[LOG] Session created for user " + userId);
                            return session;
                        }
                    }
                }
            }
        }
        return null;
    }
    public Session findSessionByUserId(int userId) throws SQLException {
        String sql = "SELECT * FROM session WHERE id_utilisateur = ? LIMIT 1";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSession(rs);
                }
            }
        }
        return null;
    }
    public Session validateSession(String token) throws SQLException {
        String sql = "SELECT * FROM session WHERE token = ? AND est_active = TRUE";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, token);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Session session = mapResultSetToSession(rs);
                    if (session.isExpired()) {
                        System.out.println("[LOG] Session expired");
                        setSessionActive(session.getIdSession(), false);
                        return null;
                    }
                    return session;
                }
            }
        }
        return null;
    }
    public Session findActiveSessionByUserId(int userId) throws SQLException {
        String sql = "SELECT * FROM session WHERE id_utilisateur = ? AND est_active = TRUE LIMIT 1";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Session session = mapResultSetToSession(rs);
                    if (session.isExpired()) {
                        setSessionActive(session.getIdSession(), false);
                        return null;
                    }
                    return session;
                }
            }
        }
        return null;
    }
    public boolean setSessionActive(int sessionId, boolean active) throws SQLException {
        String sql = "UPDATE session SET est_active = ? WHERE id_session = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setBoolean(1, active);
            pstmt.setInt(2, sessionId);
            boolean result = pstmt.executeUpdate() > 0;
            System.out.println("[LOG] Session " + sessionId + " est_active set to " + active);
            return result;
        }
    }
    public boolean invalidateSession(String token) throws SQLException {
        String sql = "UPDATE session SET est_active = FALSE WHERE token = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, token);
            boolean result = pstmt.executeUpdate() > 0;
            System.out.println("[LOG] Session invalidated");
            return result;
        }
    }
    public int cleanupExpiredSessions() throws SQLException {
        String sql = "UPDATE session SET est_active = FALSE WHERE date_expiration < NOW() AND est_active = TRUE";
        try (Statement stmt = connection.createStatement()) {
            int count = stmt.executeUpdate(sql);
            System.out.println("[LOG] Cleaned up " + count + " expired sessions");
            return count;
        }
    }
    public List<Session> getActiveSessions() throws SQLException {
        List<Session> sessions = new ArrayList<>();
        String sql = "SELECT * FROM session WHERE est_active = TRUE AND date_expiration > NOW()";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                sessions.add(mapResultSetToSession(rs));
            }
        }
        return sessions;
    }
    public long getRemainingMinutes(String token) throws SQLException {
        Session session = validateSession(token);
        if (session == null) return 0;
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiry = session.getDateExpiration();
        return java.time.Duration.between(now, expiry).toMinutes();
    }
    private Session mapResultSetToSession(ResultSet rs) throws SQLException {
        Session session = new Session();
        session.setIdSession(rs.getInt("id_session"));
        session.setIdUtilisateur(rs.getInt("id_utilisateur"));
        session.setToken(rs.getString("token"));
        Timestamp dateDebut = rs.getTimestamp("date_debut");
        if (dateDebut != null) {
            session.setDateCreation(dateDebut.toLocalDateTime());
        }
        Timestamp dateExpiration = rs.getTimestamp("date_expiration");
        if (dateExpiration != null) {
            session.setDateExpiration(dateExpiration.toLocalDateTime());
        }
        session.setEstActive(rs.getBoolean("est_active"));
        return session;
    }
}
