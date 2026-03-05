package controllers.admin;

import models.Carte;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import services.carte.CarteService;
import services.carte.SmsService;

/**
 * Controller for the agent/admin card-management panel.
 * Allows agents to approve, refuse, and monitor card requests.
 */
public class AdminCarteController {

    // ── FXML bindings ─────────────────────────────────────────────────────────
    @FXML private TableView<Carte>            tableCartes;
    @FXML private TableColumn<Carte, Integer> colId;
    @FXML private TableColumn<Carte, String>  colNom;
    @FXML private TableColumn<Carte, String>  colType;
    @FXML private TableColumn<Carte, String>  colAdresse;
    @FXML private TableColumn<Carte, String>  colStatus;

    // ── Services ──────────────────────────────────────────────────────────────
    private final CarteService              carteService = new CarteService();
    private final ObservableList<Carte>     list         = FXCollections.observableArrayList();

    // ──────────────────────────────────────────────────────────────────────────
    // INITIALIZE
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        colId.setCellValueFactory(d ->
                new SimpleIntegerProperty(d.getValue().getId()).asObject());
        colNom.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getNom() + " " + d.getValue().getPrenom()));
        colType.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getTypeCarte()));
        colAdresse.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getAdresse()));
        colStatus.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getStatus()));

        // Colour-code the status column
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle(switch (item) {
                    case "APPROUVEE"   -> "-fx-text-fill:#16a34a; -fx-font-weight:bold;";
                    case "REFUSEE"     -> "-fx-text-fill:#dc2626; -fx-font-weight:bold;";
                    case "BLOQUEE"     -> "-fx-text-fill:#f59e0b; -fx-font-weight:bold;";
                    case "EN_ATTENTE"  -> "-fx-text-fill:#2563eb;";
                    default            -> "";
                });
            }
        });

        refreshTable();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // REFRESH TABLE
    // ──────────────────────────────────────────────────────────────────────────
    public void refreshTable() {
        list.clear();
        list.addAll(carteService.getAllCartes());
        tableCartes.setItems(list);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // APPROVE CARD – generates card number + security, sends SMS
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void approveCarte() {
        Carte selected = tableCartes.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Sélectionnez une carte."); return; }

        if (!"EN_ATTENTE".equals(selected.getStatus())) {
            showInfo("Seules les demandes EN_ATTENTE peuvent être approuvées.");
            return;
        }

        String pin = carteService.approveCarte(selected.getId());

        if (pin != null) {
            String phone = carteService.getClientPhone(selected.getId());
            if (phone != null) {
                try {
                    new SmsService().sendPin(phone, pin);
                    showInfo("✅ Carte approuvée. PIN envoyé par SMS au client.");
                } catch (Exception e) {
                    showInfo("✅ Carte approuvée. PIN : " + pin + "\n(Échec SMS : " + e.getMessage() + ")");
                }
            } else {
                showInfo("✅ Carte approuvée. PIN : " + pin + "\n(Numéro client introuvable)");
            }
            refreshTable();
        } else {
            showInfo("❌ Erreur lors de l'approbation.");
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // REFUSE CARD
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void refuseCarte() {
        Carte selected = tableCartes.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Sélectionnez une carte."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmation");
        confirm.setHeaderText("Refuser cette demande de carte ?");
        confirm.setContentText("La demande sera définitivement rejetée.");

        confirm.showAndWait().ifPresent(r -> {
            if (r == ButtonType.OK) {
                carteService.refuseCarte(selected.getId());
                refreshTable();
            }
        });
    }

    // ──────────────────────────────────────────────────────────────────────────
    // BLOCK CARD
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void bloquerCarte() {
        Carte selected = tableCartes.getSelectionModel().getSelectedItem();
        if (selected == null) { showInfo("Sélectionnez une carte."); return; }

        carteService.blockCarte(selected.getId());
        refreshTable();
        showInfo("Carte bloquée.");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ──────────────────────────────────────────────────────────────────────────
    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
