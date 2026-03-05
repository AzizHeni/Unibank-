package controllers.client;

import models.Carte;
import models.Utilisateur;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import services.carte.CarteService;
import services.carte.CardSecurityService;

/**
 * Controller for the "Demander une nouvelle carte" dialog.
 */
public class AddCarteController {

    @FXML private ComboBox<String> typeCarteBox;
    @FXML private ComboBox<String> deviseBox;
    @FXML private TextField        plafondField;
    @FXML private TextField        adresseField;
    @FXML private CheckBox         confirmCheck;
    @FXML private Label            messageLabel;

    private Utilisateur currentUser;
    private final CarteService        carteService    = new CarteService();
    private final CardSecurityService securityService = new CardSecurityService();

    // ──────────────────────────────────────────────────────────────────────────
    // Called by the parent controller before showing the dialog
    // ──────────────────────────────────────────────────────────────────────────
    public void setUser(Utilisateur user) {
        this.currentUser = user;
    }

    @FXML
    public void initialize() {
        typeCarteBox.getItems().addAll("Visa Classic", "MasterCard Gold", "Visa Platinum");
        deviseBox.getItems().addAll("TND", "EUR", "USD");

        // Auto-fill plafond based on card type
        typeCarteBox.setOnAction(e -> {
            String type = typeCarteBox.getValue();
            if (type == null) return;
            if      (type.contains("Classic"))  plafondField.setText("2000");
            else if (type.contains("Gold"))     plafondField.setText("5000");
            else if (type.contains("Platinum")) plafondField.setText("10000");
        });
    }

    // ──────────────────────────────────────────────────────────────────────────
    // SUBMIT
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void submit() {
        if (typeCarteBox.getValue() == null ||
            deviseBox.getValue() == null ||
            adresseField.getText().isBlank() ||
            !confirmCheck.isSelected()) {
            messageLabel.setText("Veuillez remplir tous les champs !");
            return;
        }

        Carte c = new Carte(
                0,
                currentUser.getId(),
                typeCarteBox.getValue(),
                currentUser.getNom(),
                currentUser.getPrenom(),
                adresseField.getText(),
                "UniBank+",
                "EN_ATTENTE",
                null,
                null
        );

        int newCardId = carteService.addCarte(c);
        if (newCardId != -1) {
            securityService.createSecurity(newCardId, "1234", "999");
            messageLabel.setText("Demande envoyée avec succès !");
            Stage stage = (Stage) adresseField.getScene().getWindow();
            stage.close();
        } else {
            messageLabel.setText("Erreur lors de la création.");
        }
    }
}
