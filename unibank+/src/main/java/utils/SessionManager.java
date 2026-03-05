package utils;
import models.*;
import services.auth.*;
import services.user.UtilisateurService;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import java.io.*;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicBoolean;
public class SessionManager {
    private static SessionManager instance;
    private static final String SESSION_FILE = System.getProperty("user.home") + "/.unibank_session";
    private Utilisateur currentUser;
    private Session currentSession;
    private SessionService sessionService;
    private HistoriqueConnexionService historiqueService;
    private UtilisateurService utilisateurService;
    private Timer sessionCheckTimer;
    private AtomicBoolean sessionExpiredShown = new AtomicBoolean(false);
    private Runnable onSessionExpired;
    private String passwordResetEmail;
    
    private SessionManager() {
        this.sessionService = new SessionService();
        this.historiqueService = new HistoriqueConnexionService();
        this.utilisateurService = new UtilisateurService();
    }
    public static synchronized SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }
    public boolean startSession(Utilisateur user) {
        try {
            this.currentUser = user;
            this.currentSession = sessionService.createOrUpdateSession(user.getIdUtilisateur(), user.getEmail());
            if (currentSession != null) {
                historiqueService.recordLogin(user.getIdUtilisateur(), true, null);
                saveSessionLocally(currentSession.getToken());
                startSessionMonitoring();
                System.out.println("[LOG] Session started for user: " + user.getEmail());
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to start session: " + e.getMessage());
        }
        return false;
    }
    public boolean restoreSession() {
        try {
            String savedToken = loadSessionLocally();
            if (savedToken == null || savedToken.isEmpty()) {
                System.out.println("[LOG] No saved session found");
                return false;
            }
            Session session = sessionService.validateSession(savedToken);
            if (session == null) {
                System.out.println("[LOG] Saved session is invalid or expired");
                clearLocalSession();
                return false;
            }
            Utilisateur user = utilisateurService.findById(session.getIdUtilisateur());
            if (user == null) {
                System.out.println("[LOG] User not found for session");
                clearLocalSession();
                return false;
            }
            this.currentUser = user;
            this.currentSession = session;
            startSessionMonitoring();
            System.out.println("[LOG] Session restored for user: " + user.getEmail());
            return true;
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to restore session: " + e.getMessage());
        }
        return false;
    }
    private void saveSessionLocally(String token) {
        try {
            Files.writeString(Path.of(SESSION_FILE), token);
            System.out.println("[LOG] Session saved locally");
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to save session: " + e.getMessage());
        }
    }
    private String loadSessionLocally() {
        try {
            Path path = Path.of(SESSION_FILE);
            if (Files.exists(path)) {
                return Files.readString(path).trim();
            }
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to load session: " + e.getMessage());
        }
        return null;
    }
    private void clearLocalSession() {
        try {
            Files.deleteIfExists(Path.of(SESSION_FILE));
            System.out.println("[LOG] Local session cleared");
        } catch (IOException e) {
            System.err.println("[ERROR] Failed to clear session: " + e.getMessage());
        }
    }
    public void recordFailedLogin(int userId, String reason) {
        try {
            historiqueService.recordLogin(userId, false, reason);
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to record login: " + e.getMessage());
        }
    }
    public void endSession() {
        try {
            if (currentSession != null) {
                sessionService.setSessionActive(currentSession.getIdSession(), false);
                System.out.println("[LOG] Session ended for user: " + (currentUser != null ? currentUser.getEmail() : "unknown"));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to end session: " + e.getMessage());
        } finally {
            stopSessionMonitoring();
            clearLocalSession();
            clearSession();
        }
    }
    public boolean isSessionValid() {
        if (currentSession == null) return false;
        try {
            Session validSession = sessionService.validateSession(currentSession.getToken());
            return validSession != null;
        } catch (SQLException e) {
            System.err.println("[ERROR] Failed to validate session: " + e.getMessage());
            return false;
        }
    }
    private void startSessionMonitoring() {
        stopSessionMonitoring();
        sessionCheckTimer = new Timer(true);
        sessionCheckTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                checkSessionExpiry();
            }
        }, 60000, 60000);
    }
    private void stopSessionMonitoring() {
        if (sessionCheckTimer != null) {
            sessionCheckTimer.cancel();
            sessionCheckTimer = null;
        }
    }
    private void checkSessionExpiry() {
        if (!isSessionValid() && !sessionExpiredShown.get()) {
            sessionExpiredShown.set(true);
            Platform.runLater(this::showSessionExpiredAlert);
        }
    }
    private void showSessionExpiredAlert() {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Session Expirée");
        alert.setHeaderText("Votre session a expiré");
        alert.setContentText("Pour des raisons de sécurité, votre session a expiré après 24 heures. Veuillez vous reconnecter.");
        try {
            alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles/main.css").toExternalForm()
            );
        } catch (Exception e) {
        }
        alert.showAndWait().ifPresent(response -> {
            clearSession();
            if (onSessionExpired != null) {
                onSessionExpired.run();
            }
        });
    }
    private void clearSession() {
        currentUser = null;
        currentSession = null;
        sessionExpiredShown.set(false);
    }
    public void setOnSessionExpired(Runnable callback) {
        this.onSessionExpired = callback;
    }
    public long getRemainingMinutes() {
        if (currentSession == null) return 0;
        try {
            return sessionService.getRemainingMinutes(currentSession.getToken());
        } catch (SQLException e) {
            return 0;
        }
    }
    public Utilisateur getCurrentUser() {
        return currentUser;
    }
    public void setCurrentUser(Utilisateur user) {
        this.currentUser = user;
    }
    public Session getCurrentSession() {
        return currentSession;
    }
    public boolean isLoggedIn() {
        return currentUser != null && currentSession != null && isSessionValid();
    }
    public boolean isClient() {
        return currentUser != null && currentUser.getRole() == UserType.CLIENT;
    }
    public boolean isAgent() {
        return currentUser != null && currentUser.getRole() == UserType.AGENT;
    }
    
    public void setPasswordResetEmail(String email) {
        this.passwordResetEmail = email;
    }
    
    public String getPasswordResetEmail() {
        return passwordResetEmail;
    }
    
    public void clearPasswordResetEmail() {
        this.passwordResetEmail = null;
    }
}
