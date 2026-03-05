package models;

import java.time.LocalDateTime;

public class TransactionBancaire {
    private int idTransaction;
    private int idCompteSource;
    private Integer idCompteDestination;
    private TransactionType type;
    private double montant;
    private String description;
    private LocalDateTime dateCreation;

    private String sourceNumeroCompte;
    private String destinationNumeroCompte;
    private String sourceNomClient;
    private String destinationNomClient;

    public TransactionBancaire() {
        this.dateCreation = LocalDateTime.now();
    }

    public TransactionBancaire(int idCompteSource, TransactionType type, double montant, String description) {
        this();
        this.idCompteSource = idCompteSource;
        this.type = type;
        this.montant = montant;
        this.description = description;
    }

    public int getIdTransaction() { return idTransaction; }
    public void setIdTransaction(int idTransaction) { this.idTransaction = idTransaction; }

    public int getIdCompteSource() { return idCompteSource; }
    public void setIdCompteSource(int idCompteSource) { this.idCompteSource = idCompteSource; }

    public Integer getIdCompteDestination() { return idCompteDestination; }
    public void setIdCompteDestination(Integer idCompteDestination) { this.idCompteDestination = idCompteDestination; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public String getSourceNumeroCompte() { return sourceNumeroCompte; }
    public void setSourceNumeroCompte(String sourceNumeroCompte) { this.sourceNumeroCompte = sourceNumeroCompte; }

    public String getDestinationNumeroCompte() { return destinationNumeroCompte; }
    public void setDestinationNumeroCompte(String destinationNumeroCompte) { this.destinationNumeroCompte = destinationNumeroCompte; }

    public String getSourceNomClient() { return sourceNomClient; }
    public void setSourceNomClient(String sourceNomClient) { this.sourceNomClient = sourceNomClient; }

    public String getDestinationNomClient() { return destinationNomClient; }
    public void setDestinationNomClient(String destinationNomClient) { this.destinationNomClient = destinationNomClient; }
}
