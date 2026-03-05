package services.user;
import models.*;
import utils.JwtUtils;
import utils.MyDatabase;
import utils.PasswordUtils;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
public class UtilisateurService {
    private Connection connection;
    public UtilisateurService() {
        this.connection = MyDatabase.getInstance().getConnection();
    }
    public Utilisateur createClient(Utilisateur user) throws SQLException {
        String sql = """
            INSERT INTO utilisateur (nom, prenom, email, mot_de_passe, telephone, role,
                                    cin, adresse, date_naissance, client_status,
                                    verification_token, token_expiry, is_verified, est_actif)
            VALUES (?, ?, ?, ?, ?, 'CLIENT', ?, ?, ?, 'PENDING', ?, ?, FALSE, TRUE)
        """;
        String otp = JwtUtils.generateOtp();
        LocalDateTime tokenExpiry = LocalDateTime.now().plusHours(24);
        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, user.getNom());
            pstmt.setString(2, user.getPrenom());
            pstmt.setString(3, user.getEmail());
            pstmt.setString(4, PasswordUtils.hashPassword(user.getMotDePasse()));
            pstmt.setString(5, user.getTelephone());
            pstmt.setString(6, user.getCin());
            pstmt.setString(7, user.getAdresse());
            pstmt.setDate(8, user.getDateNaissance() != null ? Date.valueOf(user.getDateNaissance()) : null);
            pstmt.setString(9, otp);
            pstmt.setTimestamp(10, Timestamp.valueOf(tokenExpiry));
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        user.setIdUtilisateur(rs.getInt(1));
                        user.setVerificationToken(otp);
                        user.setTokenExpiry(tokenExpiry);
                        user.setRole(UserType.CLIENT);
                        user.setClientStatus(ClientStatus.PENDING);
                        System.out.println("\n======================================");
                        System.out.println("[OTP] New user created: " + user.getEmail());
                        System.out.println("[OTP] Verification Code: " + otp);
                        System.out.println("[OTP] Expires: " + tokenExpiry);
                        System.out.println("======================================\n");
                        return user;
                    }
                }
            }
        }
        return null;
    }
    public Utilisateur createAgent(Utilisateur user) throws SQLException {
        String sql = """
            INSERT INTO utilisateur (nom, prenom, email, mot_de_passe, telephone, role,
                                    matricule, departement, is_verified, est_actif)
            VALUES (?, ?, ?, ?, ?, 'AGENT', ?, ?, TRUE, TRUE)
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, user.getNom());
            pstmt.setString(2, user.getPrenom());
            pstmt.setString(3, user.getEmail());
            pstmt.setString(4, PasswordUtils.hashPassword(user.getMotDePasse()));
            pstmt.setString(5, user.getTelephone());
            pstmt.setString(6, user.getMatricule());
            pstmt.setString(7, user.getDepartement());
            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        user.setIdUtilisateur(rs.getInt(1));
                        user.setRole(UserType.AGENT);
                        user.setVerified(true);
                        user.setEstActif(true);
                        System.out.println("[LOG] Agent created: " + user.getEmail());
                        return user;
                    }
                }
            }
        }
        return null;
    }
    public Utilisateur findByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE email = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }
    public Utilisateur findById(int id) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }
    public Utilisateur findByVerificationToken(String token) throws SQLException {
        String sql = "SELECT * FROM utilisateur WHERE verification_token = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, token);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }
        return null;
    }
    public boolean verifyEmail(String token) throws SQLException {
        Utilisateur user = findByVerificationToken(token);
        if (user == null) {
            System.out.println("[LOG] Invalid verification token");
            return false;
        }
        if (user.getTokenExpiry() != null && LocalDateTime.now().isAfter(user.getTokenExpiry())) {
            System.out.println("[LOG] Token expired for: " + user.getEmail());
            return false;
        }
        String sql = "UPDATE utilisateur SET is_verified = TRUE, verification_token = NULL, token_expiry = NULL, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, user.getIdUtilisateur());
            if (pstmt.executeUpdate() > 0) {
                System.out.println("[LOG] Email verified for: " + user.getEmail());
                return true;
            }
        }
        return false;
    }
    public Utilisateur authenticate(String email, String password) throws SQLException {
        Utilisateur user = findByEmail(email);
        if (user == null) {
            System.out.println("[LOG] Auth failed - user not found: " + email);
            return null;
        }
        if (!PasswordUtils.checkPassword(password, user.getMotDePasse())) {
            System.out.println("[LOG] Auth failed - wrong password: " + email);
            return null;
        }
        System.out.println("[LOG] Auth successful: " + email);
        return user;
    }
    public boolean updateSelectedOffer(int userId, String offer) throws SQLException {
        String sql = "UPDATE utilisateur SET selected_offer = ?, client_status = 'PENDING', date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, offer);
            pstmt.setInt(2, userId);
            boolean updated = pstmt.executeUpdate() > 0;
            if (updated) {
                System.out.println("[LOG] Updated offer to " + offer + " and status to PENDING for user " + userId);
            }
            return updated;
        }
    }
    public boolean updateClientStatus(int userId, ClientStatus status) throws SQLException {
        String sql = "UPDATE utilisateur SET client_status = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, status.name());
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean updateActiveStatus(int userId, boolean isActive) throws SQLException {
        String sql = "UPDATE utilisateur SET est_actif = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setBoolean(1, isActive);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean updatePassword(int userId, String newPassword) throws SQLException {
        String sql = "UPDATE utilisateur SET mot_de_passe = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, PasswordUtils.hashPassword(newPassword));
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean updateEmail(int userId, String newEmail) throws SQLException {
        String sql = "UPDATE utilisateur SET email = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, newEmail);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean updateUser(Utilisateur user) throws SQLException {
        String sql = """
            UPDATE utilisateur SET nom = ?, prenom = ?, telephone = ?, adresse = ?, date_maj = NOW()
            WHERE id_utilisateur = ?
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, user.getNom());
            pstmt.setString(2, user.getPrenom());
            pstmt.setString(3, user.getTelephone());
            pstmt.setString(4, user.getAdresse());
            pstmt.setInt(5, user.getIdUtilisateur());
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean deleteUser(int userId) throws SQLException {
        String sql = "DELETE FROM utilisateur WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate() > 0;
        }
    }
    public boolean emailExists(String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM utilisateur WHERE email = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, email);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    public boolean cinExists(String cin) throws SQLException {
        String sql = "SELECT COUNT(*) FROM utilisateur WHERE cin = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, cin);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    public List<Utilisateur> getAllClients() throws SQLException {
        List<Utilisateur> clients = new ArrayList<>();
        String sql = "SELECT * FROM utilisateur WHERE role = 'CLIENT' ORDER BY date_creation DESC";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                clients.add(mapResultSetToUser(rs));
            }
        }
        return clients;
    }
    public List<Utilisateur> getPendingClients() throws SQLException {
        List<Utilisateur> clients = new ArrayList<>();
        String sql = "SELECT * FROM utilisateur WHERE role = 'CLIENT' AND client_status = 'PENDING' AND is_verified = TRUE AND selected_offer IS NOT NULL ORDER BY date_creation ASC";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                clients.add(mapResultSetToUser(rs));
            }
        }
        return clients;
    }
    public List<Utilisateur> getAllAgents() throws SQLException {
        List<Utilisateur> agents = new ArrayList<>();
        String sql = "SELECT * FROM utilisateur WHERE role = 'AGENT' ORDER BY date_creation DESC";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                agents.add(mapResultSetToUser(rs));
            }
        }
        return agents;
    }
    public int deleteExpiredUnverifiedUsers() throws SQLException {
        String sql = "DELETE FROM utilisateur WHERE is_verified = FALSE AND token_expiry IS NOT NULL AND token_expiry < NOW()";
        try (Statement stmt = connection.createStatement()) {
            int deleted = stmt.executeUpdate(sql);
            if (deleted > 0) {
                System.out.println("[LOG] Deleted " + deleted + " expired unverified users");
            }
            return deleted;
        }
    }
    private Utilisateur mapResultSetToUser(ResultSet rs) throws SQLException {
        Utilisateur user = new Utilisateur();
        user.setIdUtilisateur(rs.getInt("id_utilisateur"));
        user.setNom(rs.getString("nom"));
        user.setPrenom(rs.getString("prenom"));
        user.setEmail(rs.getString("email"));
        user.setMotDePasse(rs.getString("mot_de_passe"));
        user.setTelephone(rs.getString("telephone"));
        String roleStr = rs.getString("role");
        if (roleStr != null) {
            user.setRole(UserType.valueOf(roleStr));
        }
        user.setVerified(rs.getBoolean("is_verified"));
        user.setEstActif(rs.getBoolean("est_actif"));
        user.setVerificationToken(rs.getString("verification_token"));
        Timestamp tokenExpiry = rs.getTimestamp("token_expiry");
        if (tokenExpiry != null) {
            user.setTokenExpiry(tokenExpiry.toLocalDateTime());
        }
        Timestamp dateCreation = rs.getTimestamp("date_creation");
        if (dateCreation != null) {
            user.setDateCreation(dateCreation.toLocalDateTime());
        }
        Timestamp dateMaj = rs.getTimestamp("date_maj");
        if (dateMaj != null) {
            user.setDateMaj(dateMaj.toLocalDateTime());
        }
        user.setCin(rs.getString("cin"));
        user.setAdresse(rs.getString("adresse"));
        Date dateNaissance = rs.getDate("date_naissance");
        if (dateNaissance != null) {
            user.setDateNaissance(dateNaissance.toLocalDate());
        }
        user.setSelectedOffer(rs.getString("selected_offer"));
        String statusStr = rs.getString("client_status");
        if (statusStr != null) {
            user.setClientStatus(ClientStatus.valueOf(statusStr));
        }
        user.setMatricule(rs.getString("matricule"));
        user.setDepartement(rs.getString("departement"));
        return user;
    }
    public String regenerateVerificationToken(int userId) throws SQLException {
        String otp = JwtUtils.generateOtp();
        LocalDateTime tokenExpiry = LocalDateTime.now().plusHours(24);
        String sql = "UPDATE utilisateur SET verification_token = ?, token_expiry = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, otp);
            pstmt.setTimestamp(2, Timestamp.valueOf(tokenExpiry));
            pstmt.setInt(3, userId);
            if (pstmt.executeUpdate() > 0) {
                System.out.println("\n======================================");
                System.out.println("[OTP] New verification code generated!");
                System.out.println("[OTP] Code: " + otp);
                System.out.println("[OTP] Expires: " + tokenExpiry);
                System.out.println("======================================\n");
                return otp;
            }
        }
        return null;
    }
    public String regenerateVerificationTokenByEmail(String email) throws SQLException {
        Utilisateur user = findByEmail(email);
        if (user != null) {
            return regenerateVerificationToken(user.getIdUtilisateur());
        }
        return null;
    }
    public int[] getWeeklyInscriptions() throws SQLException {
        int[] counts = new int[7];
        String sql = """
            SELECT DAYOFWEEK(date_creation) as day, COUNT(*) as count
            FROM utilisateur
            WHERE role = 'CLIENT'
            AND date_creation >= DATE_SUB(CURDATE(), INTERVAL 7 DAY)
            GROUP BY DAYOFWEEK(date_creation)
        """;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int day = rs.getInt("day");
                int count = rs.getInt("count");
                int index = (day + 5) % 7;
                counts[index] = count;
            }
        }
        return counts;
    }
    public int[] getMonthlyInscriptions() throws SQLException {
        int[] counts = new int[4];
        String sql = """
            SELECT WEEK(date_creation, 1) - WEEK(DATE_SUB(CURDATE(), INTERVAL 1 MONTH), 1) as week_num, COUNT(*) as count
            FROM utilisateur
            WHERE role = 'CLIENT'
            AND date_creation >= DATE_SUB(CURDATE(), INTERVAL 1 MONTH)
            GROUP BY WEEK(date_creation, 1)
            ORDER BY WEEK(date_creation, 1)
        """;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            int i = 0;
            while (rs.next() && i < 4) {
                counts[i++] = rs.getInt("count");
            }
        }
        return counts;
    }
    public int[] getYearlyInscriptions() throws SQLException {
        int[] counts = new int[12];
        String sql = """
            SELECT MONTH(date_creation) as month, COUNT(*) as count
            FROM utilisateur
            WHERE role = 'CLIENT'
            AND date_creation >= DATE_SUB(CURDATE(), INTERVAL 12 MONTH)
            GROUP BY MONTH(date_creation)
            ORDER BY MONTH(date_creation)
        """;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                int month = rs.getInt("month");
                counts[month - 1] = rs.getInt("count");
            }
        }
        return counts;
    }
    public boolean updateClientFull(Utilisateur user) throws SQLException {
        String sql = """
            UPDATE utilisateur SET nom = ?, prenom = ?, email = ?, telephone = ?, 
                   cin = ?, adresse = ?, date_naissance = ?, selected_offer = ?,
                   client_status = ?, est_actif = ?, date_maj = NOW()
            WHERE id_utilisateur = ?
        """;
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, user.getNom());
            pstmt.setString(2, user.getPrenom());
            pstmt.setString(3, user.getEmail());
            pstmt.setString(4, user.getTelephone());
            pstmt.setString(5, user.getCin());
            pstmt.setString(6, user.getAdresse());
            pstmt.setDate(7, user.getDateNaissance() != null ? Date.valueOf(user.getDateNaissance()) : null);
            pstmt.setString(8, user.getSelectedOffer());
            pstmt.setString(9, user.getClientStatus() != null ? user.getClientStatus().name() : null);
            pstmt.setBoolean(10, user.isEstActif());
            pstmt.setInt(11, user.getIdUtilisateur());
            return pstmt.executeUpdate() > 0;
        }
    }
    
    public String generatePasswordResetToken(int userId) throws SQLException {
        String otp = JwtUtils.generateOtp();
        LocalDateTime tokenExpiry = LocalDateTime.now().plusMinutes(15);
        
        String sql = "UPDATE utilisateur SET verification_token = ?, token_expiry = ?, date_maj = NOW() WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, otp);
            pstmt.setTimestamp(2, Timestamp.valueOf(tokenExpiry));
            pstmt.setInt(3, userId);
            
            if (pstmt.executeUpdate() > 0) {
                System.out.println("\n======================================");
                System.out.println("[PASSWORD RESET] Token generated!");
                System.out.println("[PASSWORD RESET] Code: " + otp);
                System.out.println("[PASSWORD RESET] Expires in 15 minutes");
                System.out.println("======================================\n");
                return otp;
            }
        }
        return null;
    }
    
    public boolean verifyPasswordResetToken(int userId, String token) throws SQLException {
        String sql = "SELECT verification_token, token_expiry FROM utilisateur WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String storedToken = rs.getString("verification_token");
                    Timestamp expiry = rs.getTimestamp("token_expiry");
                    
                    if (storedToken == null || !storedToken.equals(token)) {
                        System.out.println("[PASSWORD RESET] Invalid token");
                        return false;
                    }
                    
                    if (expiry == null || LocalDateTime.now().isAfter(expiry.toLocalDateTime())) {
                        System.out.println("[PASSWORD RESET] Token expired");
                        return false;
                    }
                    
                    String clearSql = "UPDATE utilisateur SET verification_token = NULL, token_expiry = NULL WHERE id_utilisateur = ?";
                    try (PreparedStatement clearStmt = connection.prepareStatement(clearSql)) {
                        clearStmt.setInt(1, userId);
                        clearStmt.executeUpdate();
                    }
                    
                    System.out.println("[PASSWORD RESET] Token verified successfully");
                    return true;
                }
            }
        }
        return false;
    }
    
    public boolean verifyCurrentPassword(int userId, String currentPassword) throws SQLException {
        String sql = "SELECT mot_de_passe FROM utilisateur WHERE id_utilisateur = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("mot_de_passe");
                    return PasswordUtils.checkPassword(currentPassword, storedHash);
                }
            }
        }
        return false;
    }
}
