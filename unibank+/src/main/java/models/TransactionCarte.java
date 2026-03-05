package models;

import java.time.LocalDateTime;

public class TransactionCarte {

    private int id;
    private int carteId;
    private String type;
    private String description;
    private double montant;
    private String statut;
    private LocalDateTime dateTransaction;

    public TransactionCarte() {}

    public TransactionCarte(int id, int carteId, String type, String description,
                            double montant, String statut, LocalDateTime dateTransaction) {
        this.id = id;
        this.carteId = carteId;
        this.type = type;
        this.description = description;
        this.montant = montant;
        this.statut = statut;
        this.dateTransaction = dateTransaction;
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public int getId()                           { return id; }
    public int getCarteId()                      { return carteId; }
    public String getType()                      { return type; }
    public String getDescription()               { return description; }
    public double getMontant()                   { return montant; }
    public String getStatut()                    { return statut; }
    public LocalDateTime getDateTransaction()    { return dateTransaction; }

    // ── Setters ──────────────────────────────────────────────────────────────
    public void setId(int id)                                    { this.id = id; }
    public void setCarteId(int carteId)                          { this.carteId = carteId; }
    public void setType(String type)                             { this.type = type; }
    public void setDescription(String description)               { this.description = description; }
    public void setMontant(double montant)                       { this.montant = montant; }
    public void setStatut(String statut)                         { this.statut = statut; }
    public void setDateTransaction(LocalDateTime dateTransaction) { this.dateTransaction = dateTransaction; }
}
