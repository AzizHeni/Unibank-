package controllers.client;

import models.Carte;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import services.carte.CarteService;

/**
 * Controller for the "Modifier Carte" dialog.
 */
public class EditCarteController {

    @FXML private ComboBox<String> typeCarteBox;
    @FXML private TextField        adresseField;

    private Carte carte;
    private final CarteService carteService = new CarteService();

    // ──────────────────────────────────────────────────────────────────────────
    // Called by the parent controller before showing the dialog
    // ──────────────────────────────────────────────────────────────────────────
    public void setCarte(Carte carte) {
        this.carte = carte;
        typeCarteBox.setValue(carte.getTypeCarte());
        adresseField.setText(carte.getAdresse());
    }

    @FXML
    public void initialize() {
        typeCarteBox.getItems().addAll("Visa Classic", "MasterCard Gold", "Visa Platinum");
    }

    // ──────────────────────────────────────────────────────────────────────────
    // SAVE
    // ──────────────────────────────────────────────────────────────────────────
    @FXML
    public void save() {
        if ("BLOQUEE".equals(carte.getStatus())) return; // cannot edit blocked card

        carte.setTypeCarte(typeCarteBox.getValue());
        carte.setAdresse(adresseField.getText());
        carteService.updateCarte(carte);

        Stage stage = (Stage) adresseField.getScene().getWindow();
        stage.close();
    }
}
