package models;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Contrat {
    private int idContrat;
    private int idCredit;
    private int idClient;
    private int idAgent;
    private String numeroContrat;
    private String cheminFichier;
    private double montantCredit;
    private double tauxInteret;
    private int dureeEnMois;
    private double mensualite;
    private double montantTotal;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private LocalDateTime dateGeneration;
    private LocalDateTime dateSignature;
    private String statut;
    private LocalDateTime dateCreation;
    private LocalDateTime dateMaj;

    private String clientNom;
    private String clientPrenom;
    private String clientEmail;
    private String clientCin;

    public Contrat() {
        this.dateCreation = LocalDateTime.now();
        this.dateMaj = LocalDateTime.now();
        this.dateGeneration = LocalDateTime.now();
        this.statut = "ACTIVE";
    }

    public String getClientFullName() {
        String full = "";
        if (clientPrenom != null) full += clientPrenom;
        if (clientNom != null) full += (full.isEmpty() ? "" : " ") + clientNom;
        return full.isEmpty() ? "N/A" : full;
    }

    public int getIdContrat() { return idContrat; }
    public void setIdContrat(int idContrat) { this.idContrat = idContrat; }

    public int getIdCredit() { return idCredit; }
    public void setIdCredit(int idCredit) { this.idCredit = idCredit; }

    public int getIdClient() { return idClient; }
    public void setIdClient(int idClient) { this.idClient = idClient; }

    public int getIdAgent() { return idAgent; }
    public void setIdAgent(int idAgent) { this.idAgent = idAgent; }

    public String getNumeroContrat() { return numeroContrat; }
    public void setNumeroContrat(String numeroContrat) { this.numeroContrat = numeroContrat; }

    public String getCheminFichier() { return cheminFichier; }
    public void setCheminFichier(String cheminFichier) { this.cheminFichier = cheminFichier; }

    public double getMontantCredit() { return montantCredit; }
    public void setMontantCredit(double montantCredit) { this.montantCredit = montantCredit; }

    public double getTauxInteret() { return tauxInteret; }
    public void setTauxInteret(double tauxInteret) { this.tauxInteret = tauxInteret; }

    public int getDureeEnMois() { return dureeEnMois; }
    public void setDureeEnMois(int dureeEnMois) { this.dureeEnMois = dureeEnMois; }

    public double getMensualite() { return mensualite; }
    public void setMensualite(double mensualite) { this.mensualite = mensualite; }

    public double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(double montantTotal) { this.montantTotal = montantTotal; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public LocalDateTime getDateGeneration() { return dateGeneration; }
    public void setDateGeneration(LocalDateTime dateGeneration) { this.dateGeneration = dateGeneration; }

    public LocalDateTime getDateSignature() { return dateSignature; }
    public void setDateSignature(LocalDateTime dateSignature) { this.dateSignature = dateSignature; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateMaj() { return dateMaj; }
    public void setDateMaj(LocalDateTime dateMaj) { this.dateMaj = dateMaj; }

    public String getClientNom() { return clientNom; }
    public void setClientNom(String clientNom) { this.clientNom = clientNom; }

    public String getClientPrenom() { return clientPrenom; }
    public void setClientPrenom(String clientPrenom) { this.clientPrenom = clientPrenom; }

    public String getClientEmail() { return clientEmail; }
    public void setClientEmail(String clientEmail) { this.clientEmail = clientEmail; }

    public String getClientCin() { return clientCin; }
    public void setClientCin(String clientCin) { this.clientCin = clientCin; }
}
