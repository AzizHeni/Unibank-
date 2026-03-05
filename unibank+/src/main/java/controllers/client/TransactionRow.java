package controllers.client;

import javafx.beans.property.*;
import java.time.LocalDateTime;

/**
 * JavaFX observable row for the transaction_carte TableView.
 */
public class TransactionRow {

    private final StringProperty type;
    private final StringProperty description;
    private final DoubleProperty montant;
    private final StringProperty statut;
    private final ObjectProperty<LocalDateTime> date;

    public TransactionRow(String type, String description,
                          double montant, String statut,
                          LocalDateTime date) {
        this.type        = new SimpleStringProperty(type);
        this.description = new SimpleStringProperty(description);
        this.montant     = new SimpleDoubleProperty(montant);
        this.statut      = new SimpleStringProperty(statut);
        this.date        = new SimpleObjectProperty<>(date);
    }

    // ── Getters ──────────────────────────────────────────────────────────────
    public String getType()          { return type.get(); }
    public String getDescription()   { return description.get(); }
    public double getMontant()       { return montant.get(); }
    public String getStatut()        { return statut.get(); }
    public LocalDateTime getDate()   { return date.get(); }

    // ── Properties ───────────────────────────────────────────────────────────
    public StringProperty typeProperty()                    { return type; }
    public StringProperty descriptionProperty()             { return description; }
    public DoubleProperty montantProperty()                 { return montant; }
    public StringProperty statutProperty()                  { return statut; }
    public ObjectProperty<LocalDateTime> dateProperty()     { return date; }
}
