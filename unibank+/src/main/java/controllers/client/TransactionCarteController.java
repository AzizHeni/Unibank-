package controllers.client;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import controllers.client.FaceIDController;
import models.Utilisateur;
import services.carte.TransactionCarteService;
import utils.MyDatabase;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * Controller for the Gestion des Transactions Carte view.
 * Shows transaction history and allows creating new transactions.
 */
public class TransactionCarteController {

    @FXML private TableView<TransactionRow>                 transactionTable;
    @FXML private TableColumn<TransactionRow, String>       colType;
    @FXML private TableColumn<TransactionRow, String>       colDescription;
    @FXML private TableColumn<TransactionRow, Double>       colMontant;
    @FXML private TableColumn<TransactionRow, String>       colStatut;
    @FXML private TableColumn<TransactionRow, LocalDateTime> colDate;
    @FXML private ComboBox<String>                          typeCombo;
    @FXML private TextField                                 descriptionField;
    @FXML private TextField                                 amountField;
    @FXML private ComboBox<String>                          cardCombo;
    @FXML private TextArea                                  detailsArea;

    private Utilisateur currentUser;

    /** Called externally to scope transactions to a specific user. */
    public void initData(Utilisateur user) {
        this.currentUser = user;
        cardCombo.getItems().clear();
        loadCards();
    }

    @FXML
    public void initialize() {
        // Selection listener → fill details area
        transactionTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, old, newSel) -> {
                if (newSel != null) {
                    detailsArea.setText(
                            "Type: "        + newSel.getType()        + "\n" +
                            "Description: " + newSel.getDescription() + "\n" +
                            "Montant: "     + newSel.getMontant()      + " TND\n" +
                            "Statut: "      + newSel.getStatut()       + "\n" +
                            "Date: "        + newSel.getDate()
                    );
                }
            }
        );

        // Colour-code the Statut column
        colStatut.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setStyle("");
                } else {
                    setText(item);
                    setStyle("SUCCESS".equals(item)
                            ? "-fx-text-fill: #4CAF50; -fx-font-weight:bold;"
                            : "-fx-text-fill: #FF4D4D; -fx-font-weight:bold;");
                }
            }
        });

        typeCombo.getItems().addAll("ATM", "FACTURE", "RECHARGE", "EN_LIGNE");

        // Bind columns to TransactionRow properties
        colType.setCellValueFactory(d -> d.getValue().typeProperty());
        colDescription.setCellValueFactory(d -> d.getValue().descriptionProperty());
        colMontant.setCellValueFactory(d -> d.getValue().montantProperty().asObject());
        colStatut.setCellValueFactory(d -> d.getValue().statutProperty());
        colDate.setCellValueFactory(d -> d.getValue().dateProperty());

        loadCards();
        loadTransactions();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // ADD TRANSACTION (with optional Face-ID verification)
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    private void handleAddTransaction() {
        try {
            // ── Face ID verification ────────────────────────────────────────
            FXMLLoader faceLoader = new FXMLLoader(
                    getClass().getResource("/views/client/faceid.fxml"));
            Parent faceRoot = faceLoader.load();
            FaceIDController faceCtrl = faceLoader.getController();
            if (currentUser != null) { faceCtrl.setUserId(currentUser.getId()); }

            Stage faceStage = new Stage();
            faceStage.setScene(new Scene(faceRoot));
            faceStage.initModality(Modality.APPLICATION_MODAL);
            faceStage.setTitle("🔐 Face ID — Vérification biométrique");
            faceStage.setResizable(false);
            faceStage.showAndWait();

            if (!faceCtrl.isVerified()) {
                showAlert("❌ Vérification faciale échouée. Transaction annulée.");
                return;
            }

            // ── Validation ─────────────────────────────────────────────────
            if (cardCombo.getValue() == null) {
                showAlert("Veuillez sélectionner une carte.");
                return;
            }
            if (typeCombo.getValue() == null) {
                showAlert("Veuillez sélectionner un type de transaction.");
                return;
            }
            if (amountField.getText().isBlank()) {
                showAlert("Veuillez saisir un montant.");
                return;
            }

            // ── Execute transaction ────────────────────────────────────────
            String selectedCard = cardCombo.getValue();
            int carteId = Integer.parseInt(selectedCard.split(" - ")[0]);

            String type        = typeCombo.getValue();
            String description = descriptionField.getText();
            double montant     = Double.parseDouble(amountField.getText());

            TransactionCarteService service = new TransactionCarteService();
            boolean success = service.effectuerTransaction(carteId, type, description, montant);

            showAlert(success ? "✅ Transaction réussie !" : "❌ Solde insuffisant !");

            descriptionField.clear();
            amountField.clear();
            loadTransactions();

        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur lors de la transaction !");
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // LOAD TRANSACTIONS from DB
    // ──────────────────────────────────────────────────────────────────────────
    public void loadTransactions() {
        ObservableList<TransactionRow> list = FXCollections.observableArrayList();
        try {
            Connection cnx = MyDatabase.getInstance().getConnection();
            ResultSet rs = cnx.createStatement().executeQuery("SELECT * FROM transaction_carte ORDER BY date_transaction DESC");
            while (rs.next()) {
                list.add(new TransactionRow(
                        rs.getString("type"),
                        rs.getString("description"),
                        rs.getDouble("montant"),
                        rs.getString("statut"),
                        rs.getTimestamp("date_transaction").toLocalDateTime()
                ));
            }
            transactionTable.setItems(list);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ──────────────────────────────────────────────────────────────────────────
    // LOAD CARDS into ComboBox
    // ──────────────────────────────────────────────────────────────────────────
    private void loadCards() {
        try {
            Connection cnx = MyDatabase.getInstance().getConnection();
            String sql = (currentUser != null)
                ? "SELECT id, card_number FROM cartes WHERE status = 'APPROUVEE' AND user_id = " + currentUser.getId()
                : "SELECT id, card_number FROM cartes WHERE status = 'APPROUVEE'";
            ResultSet rs = cnx.createStatement().executeQuery(sql);
            while (rs.next()) {
                cardCombo.getItems().add(rs.getInt("id") + " - " + rs.getString("card_number"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.show();
    }
}
