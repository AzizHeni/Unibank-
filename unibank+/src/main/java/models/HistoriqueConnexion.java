package models;
import java.time.LocalDateTime;
public class HistoriqueConnexion {
    private int idHistorique;
    private int idUtilisateur;
    private String ipAddress;
    private String deviceInfo;
    private String browserInfo;
    private LocalDateTime dateConnexion;
    private String statut;
    private String raisonEchec;
    public HistoriqueConnexion() {
        this.dateConnexion = LocalDateTime.now();
        this.statut = "SUCCESS";
    }
    public int getIdHistorique() { return idHistorique; }
    public void setIdHistorique(int idHistorique) { this.idHistorique = idHistorique; }
    public int getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(int idUtilisateur) { this.idUtilisateur = idUtilisateur; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getDeviceInfo() { return deviceInfo; }
    public void setDeviceInfo(String deviceInfo) { this.deviceInfo = deviceInfo; }
    public String getBrowserInfo() { return browserInfo; }
    public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }
    public LocalDateTime getDateConnexion() { return dateConnexion; }
    public void setDateConnexion(LocalDateTime dateConnexion) { this.dateConnexion = dateConnexion; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public String getRaisonEchec() { return raisonEchec; }
    public void setRaisonEchec(String raisonEchec) { this.raisonEchec = raisonEchec; }
    public boolean isSuccess() { return "SUCCESS".equals(statut); }
    @Override
    public String toString() {
        return "HistoriqueConnexion{" +
                "id=" + idHistorique +
                ", userId=" + idUtilisateur +
                ", ip='" + ipAddress + '\'' +
                ", statut='" + statut + '\'' +
                ", date=" + dateConnexion +
                '}';
    }
}
