package models;
import java.time.LocalDate;
import java.time.LocalDateTime;
public class Utilisateur {
    private int idUtilisateur;
    private String nom;
    private String prenom;
    private String email;
    private String motDePasse;
    private String telephone;
    private UserType role;
    private boolean isVerified;
    private boolean estActif;
    private String verificationToken;
    private LocalDateTime tokenExpiry;
    private LocalDateTime dateCreation;
    private LocalDateTime dateMaj;
    private String cin;
    private String adresse;
    private LocalDate dateNaissance;
    private String selectedOffer;
    private ClientStatus clientStatus;
    private String matricule;
    private String departement;
    public Utilisateur() {
        this.dateCreation = LocalDateTime.now();
        this.dateMaj = LocalDateTime.now();
        this.estActif = false;
        this.isVerified = false;
    }
    public Utilisateur(String nom, String prenom, String email, String motDePasse,
                       String telephone, String cin, String adresse, LocalDate dateNaissance) {
        this();
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.telephone = telephone;
        this.cin = cin;
        this.adresse = adresse;
        this.dateNaissance = dateNaissance;
        this.role = UserType.CLIENT;
        this.clientStatus = ClientStatus.PENDING;
    }
    public Utilisateur(String nom, String prenom, String email, String motDePasse,
                       String telephone, String matricule, String departement) {
        this();
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.telephone = telephone;
        this.matricule = matricule;
        this.departement = departement;
        this.role = UserType.AGENT;
        this.isVerified = true;
        this.estActif = true;
    }
    public int getIdUtilisateur() { return idUtilisateur; }
    public int getId() { return idUtilisateur; }
    public void setIdUtilisateur(int idUtilisateur) { this.idUtilisateur = idUtilisateur; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public UserType getRole() { return role; }
    public void setRole(UserType role) { this.role = role; }
    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }
    public boolean isEstActif() { return estActif; }
    public void setEstActif(boolean estActif) { this.estActif = estActif; }
    public String getVerificationToken() { return verificationToken; }
    public void setVerificationToken(String verificationToken) { this.verificationToken = verificationToken; }
    public LocalDateTime getTokenExpiry() { return tokenExpiry; }
    public void setTokenExpiry(LocalDateTime tokenExpiry) { this.tokenExpiry = tokenExpiry; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public LocalDateTime getDateMaj() { return dateMaj; }
    public void setDateMaj(LocalDateTime dateMaj) { this.dateMaj = dateMaj; }
    public String getCin() { return cin; }
    public void setCin(String cin) { this.cin = cin; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public String getSelectedOffer() { return selectedOffer; }
    public void setSelectedOffer(String selectedOffer) { this.selectedOffer = selectedOffer; }
    public ClientStatus getClientStatus() { return clientStatus; }
    public void setClientStatus(ClientStatus clientStatus) { this.clientStatus = clientStatus; }
    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }
    public String getDepartement() { return departement; }
    public void setDepartement(String departement) { this.departement = departement; }
    public boolean isClient() { return role == UserType.CLIENT; }
    public boolean isAgent() { return role == UserType.AGENT; }
    public String getFullName() { return prenom + " " + nom; }
    @Override
    public String toString() {
        return "Utilisateur{" +
                "id=" + idUtilisateur +
                ", nom='" + nom + '\'' +
                ", prenom='" + prenom + '\'' +
                ", email='" + email + '\'' +
                ", role=" + role +
                ", isVerified=" + isVerified +
                ", estActif=" + estActif +
                '}';
    }
}
