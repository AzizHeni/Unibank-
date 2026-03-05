package models;
import java.time.LocalDateTime;
public class Session {
    private int idSession;
    private int idUtilisateur;
    private String token;
    private LocalDateTime dateCreation;
    private LocalDateTime dateExpiration;
    private boolean estActive;
    public Session() {
        this.dateCreation = LocalDateTime.now();
        this.dateExpiration = LocalDateTime.now().plusHours(24);
        this.estActive = true;
    }
    public Session(int idUtilisateur, String token) {
        this();
        this.idUtilisateur = idUtilisateur;
        this.token = token;
    }
    public Session(int idSession, int idUtilisateur, String token, LocalDateTime dateCreation,
                   LocalDateTime dateExpiration, boolean estActive) {
        this.idSession = idSession;
        this.idUtilisateur = idUtilisateur;
        this.token = token;
        this.dateCreation = dateCreation;
        this.dateExpiration = dateExpiration;
        this.estActive = estActive;
    }
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(dateExpiration);
    }
    public boolean isValid() {
        return estActive && !isExpired();
    }
    public int getIdSession() {
        return idSession;
    }
    public void setIdSession(int idSession) {
        this.idSession = idSession;
    }
    public int getIdUtilisateur() {
        return idUtilisateur;
    }
    public void setIdUtilisateur(int idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }
    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }
    public LocalDateTime getDateCreation() {
        return dateCreation;
    }
    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }
    public LocalDateTime getDateExpiration() {
        return dateExpiration;
    }
    public void setDateExpiration(LocalDateTime dateExpiration) {
        this.dateExpiration = dateExpiration;
    }
    public boolean isEstActive() {
        return estActive;
    }
    public void setEstActive(boolean estActive) {
        this.estActive = estActive;
    }
    @Override
    public String toString() {
        return "Session{" +
                "idSession=" + idSession +
                ", idUtilisateur=" + idUtilisateur +
                ", estActive=" + estActive +
                ", isExpired=" + isExpired() +
                '}';
    }
}
