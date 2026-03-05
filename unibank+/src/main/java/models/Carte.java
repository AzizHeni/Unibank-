package models;

public class Carte {

    private int id;
    private int userId;          // references utilisateur.id_utilisateur
    private String nom;
    private String prenom;
    private String adresse;
    private String bank;
    private String status;
    private String typeCarte;
    private String cardNumber;
    private String expirationDate;
    private double solde;

    public Carte() {}

    public Carte(int id, int userId, String typeCarte,
                 String nom, String prenom,
                 String adresse, String bank,
                 String status,
                 String cardNumber,
                 String expirationDate) {
        this.id = id;
        this.userId = userId;
        this.typeCarte = typeCarte;
        this.nom = nom;
        this.prenom = prenom;
        this.adresse = adresse;
        this.bank = bank;
        this.status = status;
        this.cardNumber = cardNumber;
        this.expirationDate = expirationDate;
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public int getId()               { return id; }
    public int getUserId()           { return userId; }
    public String getNom()           { return nom; }
    public String getPrenom()        { return prenom; }
    public String getAdresse()       { return adresse; }
    public String getBank()          { return bank; }
    public String getStatus()        { return status; }
    public String getTypeCarte()     { return typeCarte; }
    public String getCardNumber()    { return cardNumber; }
    public String getExpirationDate(){ return expirationDate; }
    public double getSolde()         { return solde; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(int id)                         { this.id = id; }
    public void setUserId(int userId)                 { this.userId = userId; }
    public void setNom(String nom)                    { this.nom = nom; }
    public void setPrenom(String prenom)              { this.prenom = prenom; }
    public void setAdresse(String adresse)            { this.adresse = adresse; }
    public void setBank(String bank)                  { this.bank = bank; }
    public void setStatus(String status)              { this.status = status; }
    public void setTypeCarte(String typeCarte)        { this.typeCarte = typeCarte; }
    public void setCardNumber(String cardNumber)      { this.cardNumber = cardNumber; }
    public void setExpirationDate(String expirationDate){ this.expirationDate = expirationDate; }
    public void setSolde(double solde)                { this.solde = solde; }

    @Override
    public String toString() {
        return id + " - " + (cardNumber != null ? cardNumber : "En attente");
    }
}
