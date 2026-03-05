package models;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Credit {
    private int idCredit;
    private int idClient;
    private int idAgent;
    private double montant;
    private double tauxInteret;
    private int dureeEnMois;
    private double mensualite;
    private double montantTotal;
    private CreditStatus statut;
    private String motifDemande;
    private String motifRejet;
    private String contractPath;
    private double salaireMensuel;
    private TypeContrat typeContrat;
    private String motifChoixContrat;
    private LocalDate datePrise;
    private LocalDate dateDebutPaiement;
    private LocalDateTime dateCreation;
    private LocalDateTime dateTraitement;
    private LocalDateTime dateMaj;

    private String clientNom;
    private String clientPrenom;
    private String clientEmail;
    private String clientCin;

    public Credit() {
        this.dateCreation = LocalDateTime.now();
        this.dateMaj = LocalDateTime.now();
        this.statut = CreditStatus.PENDING;
    }

    public Credit(int idClient, double montant, double tauxInteret, int dureeEnMois, String motifDemande,
                  double salaireMensuel, TypeContrat typeContrat, String motifChoixContrat,
                  LocalDate datePrise, LocalDate dateDebutPaiement) {
        this();
        this.idClient = idClient;
        this.montant = montant;
        this.tauxInteret = tauxInteret;
        this.dureeEnMois = dureeEnMois;
        this.motifDemande = motifDemande;
        this.salaireMensuel = salaireMensuel;
        this.typeContrat = typeContrat;
        this.motifChoixContrat = motifChoixContrat;
        this.datePrise = datePrise;
        this.dateDebutPaiement = dateDebutPaiement;
        calculatePayments();
    }

    public void calculatePayments() {
        double tauxEffectif = tauxInteret;
        if (typeContrat != null) {
            tauxEffectif += typeContrat.getMajorationTaux();
        }
        double monthlyRate = tauxEffectif / 100.0 / 12.0;
        if (monthlyRate == 0) {
            this.mensualite = montant / dureeEnMois;
        } else {
            this.mensualite = montant * (monthlyRate * Math.pow(1 + monthlyRate, dureeEnMois))
                    / (Math.pow(1 + monthlyRate, dureeEnMois) - 1);
        }
        this.montantTotal = this.mensualite * this.dureeEnMois;
    }

    public double getTauxEffectif() {
        if (typeContrat != null) {
            return tauxInteret + typeContrat.getMajorationTaux();
        }
        return tauxInteret;
    }

    public int getIdCredit() { return idCredit; }
    public void setIdCredit(int idCredit) { this.idCredit = idCredit; }

    public int getIdClient() { return idClient; }
    public void setIdClient(int idClient) { this.idClient = idClient; }

    public int getIdAgent() { return idAgent; }
    public void setIdAgent(int idAgent) { this.idAgent = idAgent; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public double getTauxInteret() { return tauxInteret; }
    public void setTauxInteret(double tauxInteret) { this.tauxInteret = tauxInteret; }

    public int getDureeEnMois() { return dureeEnMois; }
    public void setDureeEnMois(int dureeEnMois) { this.dureeEnMois = dureeEnMois; }

    public double getMensualite() { return mensualite; }
    public void setMensualite(double mensualite) { this.mensualite = mensualite; }

    public double getMontantTotal() { return montantTotal; }
    public void setMontantTotal(double montantTotal) { this.montantTotal = montantTotal; }

    public CreditStatus getStatut() { return statut; }
    public void setStatut(CreditStatus statut) { this.statut = statut; }

    public String getMotifDemande() { return motifDemande; }
    public void setMotifDemande(String motifDemande) { this.motifDemande = motifDemande; }

    public String getMotifRejet() { return motifRejet; }
    public void setMotifRejet(String motifRejet) { this.motifRejet = motifRejet; }

    public String getContractPath() { return contractPath; }
    public void setContractPath(String contractPath) { this.contractPath = contractPath; }

    public double getSalaireMensuel() { return salaireMensuel; }
    public void setSalaireMensuel(double salaireMensuel) { this.salaireMensuel = salaireMensuel; }

    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }

    public String getMotifChoixContrat() { return motifChoixContrat; }
    public void setMotifChoixContrat(String motifChoixContrat) { this.motifChoixContrat = motifChoixContrat; }

    public LocalDate getDatePrise() { return datePrise; }
    public void setDatePrise(LocalDate datePrise) { this.datePrise = datePrise; }

    public LocalDate getDateDebutPaiement() { return dateDebutPaiement; }
    public void setDateDebutPaiement(LocalDate dateDebutPaiement) { this.dateDebutPaiement = dateDebutPaiement; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateTraitement() { return dateTraitement; }
    public void setDateTraitement(LocalDateTime dateTraitement) { this.dateTraitement = dateTraitement; }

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

    public String getClientFullName() {
        return (clientPrenom != null ? clientPrenom : "") + " " + (clientNom != null ? clientNom : "");
    }

    public int getDureeEnAnnees() {
        return dureeEnMois / 12;
    }

    public double getCoutCredit() {
        return montantTotal - montant;
    }
}
