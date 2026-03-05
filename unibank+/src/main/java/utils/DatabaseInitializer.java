package utils;
import java.sql.*;
public class DatabaseInitializer {
    private static final String DB_NAME = "unibank_plus";
    private static final String URL_WITHOUT_DB = "jdbc:mysql://localhost:3306/";
    private static final String URL_WITH_DB = "jdbc:mysql://localhost:3306/" + DB_NAME;
    private static final String USER = "root";
    private static final String PASSWORD = "";
    public static void initialize() {
        System.out.println("[DB] Initializing database...");
        try {
            createDatabaseIfNotExists();
            createTables();
            runMigrations();
            insertDefaultAdmin();
            System.out.println("[DB] Database initialization completed successfully!");
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to initialize database: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void runMigrations() throws SQLException {
        try (Connection conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            try {
                stmt.executeQuery("SELECT est_actif FROM utilisateur LIMIT 1");
                System.out.println("[DB] Column 'est_actif' already exists.");
                int fixed = stmt.executeUpdate("UPDATE utilisateur SET est_actif = TRUE WHERE client_status = 'REJECTED' AND est_actif = FALSE");
                if (fixed > 0) {
                    System.out.println("[DB] Fixed " + fixed + " rejected user(s) who were incorrectly banned.");
                }
            } catch (SQLException e) {
                stmt.executeUpdate("ALTER TABLE utilisateur ADD COLUMN est_actif BOOLEAN DEFAULT TRUE");
                stmt.executeUpdate("UPDATE utilisateur SET est_actif = TRUE");
                System.out.println("[DB] Added 'est_actif' column and set all users to active.");
            }

            try {
                stmt.executeQuery("SELECT salaire_mensuel FROM credit LIMIT 1");
                System.out.println("[DB] Credit new columns already exist.");
            } catch (SQLException e) {
                stmt.executeUpdate("ALTER TABLE credit ADD COLUMN salaire_mensuel DOUBLE");
                stmt.executeUpdate("ALTER TABLE credit ADD COLUMN type_contrat ENUM('PRELEVEMENT_AUTOMATIQUE', 'PAIEMENT_MENSUEL', 'PAIEMENT_DIFFERE')");
                stmt.executeUpdate("ALTER TABLE credit ADD COLUMN motif_choix_contrat TEXT");
                stmt.executeUpdate("ALTER TABLE credit ADD COLUMN date_prise DATE");
                stmt.executeUpdate("ALTER TABLE credit ADD COLUMN date_debut_paiement DATE");
                System.out.println("[DB] Added new credit columns (salaire, type_contrat, dates).");
            }

            try {
                stmt.executeUpdate("ALTER TABLE credit MODIFY COLUMN statut ENUM('PENDING', 'APPROVED', 'CONTRACT_PENDING', 'REJECTED', 'ACTIVE', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING'");
                System.out.println("[DB] Updated credit statut enum.");
            } catch (SQLException e) {
                System.out.println("[DB] Credit statut enum update skipped.");
            }

            try {
                ResultSet rs = stmt.executeQuery(
                    "SELECT u.id_utilisateur, u.selected_offer FROM utilisateur u " +
                    "LEFT JOIN compte c ON u.id_utilisateur = c.id_utilisateur " +
                    "WHERE u.role = 'CLIENT' AND u.client_status = 'APPROVED' AND c.id_compte IS NULL"
                );
                int created = 0;
                while (rs.next()) {
                    int userId = rs.getInt("id_utilisateur");
                    String offer = rs.getString("selected_offer");
                    String type = (offer != null && offer.equals("EPARGNE")) ? "EPARGNE" : "COURANT";
                    String numero = "UB" + String.format("%010d", (long)(Math.random() * 9999999999L));
                    PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO compte (id_utilisateur, numero_compte, solde, type_compte) VALUES (?, ?, 0, ?)"
                    );
                    ps.setInt(1, userId);
                    ps.setString(2, numero);
                    ps.setString(3, type);
                    ps.executeUpdate();
                    ps.close();
                    created++;
                }
                if (created > 0) {
                    System.out.println("[DB] Auto-created " + created + " account(s) for approved clients.");
                }
            } catch (SQLException e) {
                System.out.println("[DB] Account auto-creation skipped: " + e.getMessage());
            }
        }
    }
    private static void createDatabaseIfNotExists() throws SQLException {
        try (Connection conn = DriverManager.getConnection(URL_WITHOUT_DB, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS " + DB_NAME +
                             " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            System.out.println("[DB] Database '" + DB_NAME + "' ready.");
        }
    }
    private static void createTables() throws SQLException {
        try (Connection conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS utilisateur (
                    id_utilisateur INT PRIMARY KEY AUTO_INCREMENT,
                    nom VARCHAR(100) NOT NULL,
                    prenom VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    mot_de_passe VARCHAR(255) NOT NULL,
                    telephone VARCHAR(20),
                    role ENUM('CLIENT', 'AGENT') NOT NULL DEFAULT 'CLIENT',
                    is_verified BOOLEAN DEFAULT FALSE,
                    est_actif BOOLEAN DEFAULT TRUE,
                    verification_token VARCHAR(255),
                    token_expiry DATETIME,
                    date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    date_maj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    -- Client-specific fields (nullable for agents)
                    cin VARCHAR(20),
                    adresse TEXT,
                    date_naissance DATE,
                    selected_offer VARCHAR(50),
                    client_status ENUM('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED') DEFAULT 'PENDING',
                    -- Agent-specific fields (nullable for clients)
                    matricule VARCHAR(50),
                    departement VARCHAR(100),
                    INDEX idx_email (email),
                    INDEX idx_role (role),
                    INDEX idx_verification_token (verification_token)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'utilisateur' ready.");
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS session (
                    id_session INT PRIMARY KEY AUTO_INCREMENT,
                    id_utilisateur INT NOT NULL,
                    token VARCHAR(255) NOT NULL UNIQUE,
                    ip_address VARCHAR(45),
                    device_info VARCHAR(255),
                    date_debut DATETIME DEFAULT CURRENT_TIMESTAMP,
                    date_expiration DATETIME NOT NULL,
                    est_active BOOLEAN DEFAULT TRUE,
                    FOREIGN KEY (id_utilisateur) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    INDEX idx_token (token),
                    INDEX idx_user_session (id_utilisateur, est_active)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'session' ready.");
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS historique_connexion (
                    id_historique INT PRIMARY KEY AUTO_INCREMENT,
                    id_utilisateur INT NOT NULL,
                    ip_address VARCHAR(45),
                    device_info VARCHAR(255),
                    browser_info VARCHAR(255),
                    date_connexion DATETIME DEFAULT CURRENT_TIMESTAMP,
                    statut ENUM('SUCCESS', 'FAILED') DEFAULT 'SUCCESS',
                    raison_echec VARCHAR(255),
                    FOREIGN KEY (id_utilisateur) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    INDEX idx_user_history (id_utilisateur),
                    INDEX idx_date_connexion (date_connexion)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'historique_connexion' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS credit (
                    id_credit INT PRIMARY KEY AUTO_INCREMENT,
                    id_client INT NOT NULL,
                    id_agent INT,
                    montant DOUBLE NOT NULL,
                    taux_interet DOUBLE NOT NULL,
                    duree_en_mois INT NOT NULL,
                    mensualite DOUBLE NOT NULL,
                    montant_total DOUBLE NOT NULL,
                    statut ENUM('PENDING', 'APPROVED', 'CONTRACT_PENDING', 'REJECTED', 'ACTIVE', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
                    motif_demande TEXT,
                    motif_rejet TEXT,
                    contract_path VARCHAR(500),
                    salaire_mensuel DOUBLE,
                    type_contrat ENUM('PRELEVEMENT_AUTOMATIQUE', 'PAIEMENT_MENSUEL', 'PAIEMENT_DIFFERE'),
                    motif_choix_contrat TEXT,
                    date_prise DATE,
                    date_debut_paiement DATE,
                    date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    date_traitement DATETIME,
                    date_maj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    FOREIGN KEY (id_client) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    FOREIGN KEY (id_agent) REFERENCES utilisateur(id_utilisateur) ON DELETE SET NULL,
                    INDEX idx_client_credit (id_client),
                    INDEX idx_statut_credit (statut)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'credit' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS contrat (
                    id_contrat INT PRIMARY KEY AUTO_INCREMENT,
                    id_credit INT NOT NULL,
                    id_client INT NOT NULL,
                    id_agent INT,
                    numero_contrat VARCHAR(50) NOT NULL UNIQUE,
                    chemin_fichier VARCHAR(500) NOT NULL,
                    montant_credit DOUBLE NOT NULL,
                    taux_interet DOUBLE NOT NULL,
                    duree_en_mois INT NOT NULL,
                    mensualite DOUBLE NOT NULL,
                    montant_total DOUBLE NOT NULL,
                    date_debut DATE NOT NULL,
                    date_fin DATE NOT NULL,
                    date_generation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    date_signature DATETIME,
                    statut ENUM('ACTIVE', 'TERMINATED', 'EXPIRED', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
                    date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    date_maj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    FOREIGN KEY (id_credit) REFERENCES credit(id_credit) ON DELETE CASCADE,
                    FOREIGN KEY (id_client) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    FOREIGN KEY (id_agent) REFERENCES utilisateur(id_utilisateur) ON DELETE SET NULL,
                    INDEX idx_contrat_credit (id_credit),
                    INDEX idx_contrat_client (id_client),
                    INDEX idx_contrat_numero (numero_contrat),
                    INDEX idx_contrat_statut (statut)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'contrat' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS compte (
                    id_compte INT PRIMARY KEY AUTO_INCREMENT,
                    id_utilisateur INT NOT NULL,
                    numero_compte VARCHAR(20) NOT NULL UNIQUE,
                    solde DOUBLE DEFAULT 0,
                    type_compte ENUM('COURANT', 'EPARGNE') NOT NULL DEFAULT 'COURANT',
                    date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    est_actif BOOLEAN DEFAULT TRUE,
                    FOREIGN KEY (id_utilisateur) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    INDEX idx_compte_utilisateur (id_utilisateur),
                    INDEX idx_compte_numero (numero_compte)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'compte' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS transaction_bancaire (
                    id_transaction INT PRIMARY KEY AUTO_INCREMENT,
                    id_compte_source INT NOT NULL,
                    id_compte_destination INT,
                    type ENUM('VIREMENT', 'RETRAIT', 'DEPOT') NOT NULL,
                    montant DOUBLE NOT NULL,
                    description TEXT,
                    date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (id_compte_source) REFERENCES compte(id_compte) ON DELETE CASCADE,
                    FOREIGN KEY (id_compte_destination) REFERENCES compte(id_compte) ON DELETE SET NULL,
                    INDEX idx_transaction_source (id_compte_source),
                    INDEX idx_transaction_destination (id_compte_destination),
                    INDEX idx_transaction_type (type)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'transaction_bancaire' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS reclamation (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    sujet VARCHAR(255) NOT NULL,
                    description TEXT NOT NULL,
                    statut VARCHAR(50) NOT NULL DEFAULT 'EN_ATTENTE',
                    id_user INT NOT NULL,
                    date_reclamation VARCHAR(50),
                    sentiment VARCHAR(50),
                    image_path VARCHAR(500),
                    image_analyse TEXT,
                    image_appropriate BOOLEAN DEFAULT TRUE,
                    date_analyse_image VARCHAR(50),
                    FOREIGN KEY (id_user) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    INDEX idx_reclamation_user (id_user),
                    INDEX idx_reclamation_statut (statut),
                    INDEX idx_reclamation_sentiment (sentiment)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'reclamation' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS reponse (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    id_reclamation INT NOT NULL,
                    contenu TEXT NOT NULL,
                    auteur VARCHAR(255),
                    lu BOOLEAN DEFAULT FALSE,
                    date_reponse DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (id_reclamation) REFERENCES reclamation(id) ON DELETE CASCADE,
                    INDEX idx_reponse_reclamation (id_reclamation)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'reponse' ready.");

            // ═══════════════ CARTE MODULE ═══════════════
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS cartes (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    user_id INT NOT NULL,
                    nom VARCHAR(100),
                    prenom VARCHAR(100),
                    adresse VARCHAR(255),
                    bank VARCHAR(100) DEFAULT 'UniBank',
                    status VARCHAR(30) DEFAULT 'EN_ATTENTE',
                    type_carte VARCHAR(30) DEFAULT 'VISA',
                    card_number VARCHAR(20),
                    expiration_date VARCHAR(10),
                    solde DOUBLE DEFAULT 0,
                    FOREIGN KEY (user_id) REFERENCES utilisateur(id_utilisateur) ON DELETE CASCADE,
                    INDEX idx_carte_user (user_id),
                    INDEX idx_carte_status (status)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'cartes' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS card_security (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    carte_id INT NOT NULL,
                    pin_code VARCHAR(255),
                    cvv VARCHAR(10),
                    failed_attempts INT DEFAULT 0,
                    is_locked BOOLEAN DEFAULT FALSE,
                    FOREIGN KEY (carte_id) REFERENCES cartes(id) ON DELETE CASCADE,
                    INDEX idx_card_security_carte (carte_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'card_security' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS transaction_carte (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    carte_id INT NOT NULL,
                    type VARCHAR(50),
                    description VARCHAR(255),
                    montant DOUBLE,
                    statut VARCHAR(30) DEFAULT 'SUCCES',
                    date_transaction DATETIME DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (carte_id) REFERENCES cartes(id) ON DELETE CASCADE,
                    INDEX idx_transaction_carte (carte_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'transaction_carte' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS exchange_rate (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    base_currency VARCHAR(10),
                    target_currency VARCHAR(10),
                    rate DOUBLE,
                    date_rate DATETIME DEFAULT CURRENT_TIMESTAMP
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'exchange_rate' ready.");

            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS security_alert (
                    id INT PRIMARY KEY AUTO_INCREMENT,
                    carte_id INT,
                    detected_country VARCHAR(100),
                    message VARCHAR(500),
                    status VARCHAR(30) DEFAULT 'OPEN',
                    date_alert DATETIME DEFAULT CURRENT_TIMESTAMP,
                    INDEX idx_security_alert_carte (carte_id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
            """);
            System.out.println("[DB] Table 'security_alert' ready.");
        }
    }
    private static void insertDefaultAdmin() throws SQLException {
        try (Connection conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD)) {
            String checkSql = "SELECT COUNT(*) FROM utilisateur WHERE email = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setString(1, "admin@unibank.tn");
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    System.out.println("[DB] Default admin already exists.");
                    return;
                }
            }
            String hashedPassword = PasswordUtils.hashPassword("Admin@123");
            String insertSql = """
                INSERT INTO utilisateur (nom, prenom, email, mot_de_passe, telephone, role,
                                        is_verified, est_actif, matricule, departement)
                VALUES (?, ?, ?, ?, ?, 'AGENT', TRUE, TRUE, ?, ?)
            """;
            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, "Admin");
                insertStmt.setString(2, "UniBank");
                insertStmt.setString(3, "admin@unibank.tn");
                insertStmt.setString(4, hashedPassword);
                insertStmt.setString(5, "+216 71 000 000");
                insertStmt.setString(6, "ADM001");
                insertStmt.setString(7, "Administration");
                insertStmt.executeUpdate();
                System.out.println("[DB] Default admin created: admin@unibank.tn / Admin@123");
            }
        }
    }
    public static void cleanupExpiredUsers() {
        String sql = """
            DELETE FROM utilisateur
            WHERE is_verified = FALSE
            AND token_expiry IS NOT NULL
            AND token_expiry < NOW()
        """;
        try (Connection conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            int deleted = stmt.executeUpdate(sql);
            if (deleted > 0) {
                System.out.println("[DB] Cleaned up " + deleted + " expired unverified users.");
            }
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to cleanup expired users: " + e.getMessage());
        }
    }
    public static void cleanupExpiredSessions() {
        String sql = "UPDATE session SET est_active = FALSE WHERE date_expiration < NOW() AND est_active = TRUE";
        try (Connection conn = DriverManager.getConnection(URL_WITH_DB, USER, PASSWORD);
             Statement stmt = conn.createStatement()) {
            int updated = stmt.executeUpdate(sql);
            if (updated > 0) {
                System.out.println("[DB] Deactivated " + updated + " expired sessions.");
            }
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to cleanup expired sessions: " + e.getMessage());
        }
    }
}
