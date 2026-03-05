package models;

import java.time.LocalDateTime;

public class Compte {
    private int idCompte;
    private int idUtilisateur;
    private String numeroCompte;
    private double solde;
    private TypeCompte typeCompte;
    private LocalDateTime dateCreation;
    private boolean estActif;

    private String nomClient;
    private String prenomClient;
    private String emailClient;

    public Compte() {
        this.dateCreation = LocalDateTime.now();
        this.estActif = true;
        this.solde = 0;
    }

    public Compte(int idUtilisateur, String numeroCompte, TypeCompte typeCompte) {
        this();
        this.idUtilisateur = idUtilisateur;
        this.numeroCompte = numeroCompte;
        this.typeCompte = typeCompte;
    }

    public int getIdCompte() { return idCompte; }
    public void setIdCompte(int idCompte) { this.idCompte = idCompte; }

    public int getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(int idUtilisateur) { this.idUtilisateur = idUtilisateur; }

    public String getNumeroCompte() { return numeroCompte; }
    public void setNumeroCompte(String numeroCompte) { this.numeroCompte = numeroCompte; }

    public double getSolde() { return solde; }
    public void setSolde(double solde) { this.solde = solde; }

    public TypeCompte getTypeCompte() { return typeCompte; }
    public void setTypeCompte(TypeCompte typeCompte) { this.typeCompte = typeCompte; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public boolean isEstActif() { return estActif; }
    public void setEstActif(boolean estActif) { this.estActif = estActif; }

    public String getNomClient() { return nomClient; }
    public void setNomClient(String nomClient) { this.nomClient = nomClient; }

    public String getPrenomClient() { return prenomClient; }
    public void setPrenomClient(String prenomClient) { this.prenomClient = prenomClient; }

    public String getEmailClient() { return emailClient; }
    public void setEmailClient(String emailClient) { this.emailClient = emailClient; }

    public String getFullName() {
        return (prenomClient != null ? prenomClient : "") + " " + (nomClient != null ? nomClient : "");
    }
}
