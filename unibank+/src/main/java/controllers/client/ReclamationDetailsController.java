package controllers.client;

import models.Reponse;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class ReclamationDetailsController {

    @FXML
    private TextField idUserTF;

    @FXML
    private TextField idReclamationTF;

    @FXML
    private Label titreReclamationLabel;

    @FXML
    private TextArea contenuReclamationArea;

    @FXML
    private TextArea contenuReponseArea;

    @FXML
    private Label dateReponseLabel;

    @FXML
    private Label statutLabel;

    @FXML
    private Button fermerButton;

    private Reponse reponseActuelle;

    @FXML
    public void initialize() {
        // Initialisation si nécessaire
    }

    @FXML
    public void handleFermer(ActionEvent event) {
        // Fermer la fenêtre
        Stage stage = (Stage) ((Button) event.getSource()).getScene().getWindow();
        stage.close();
    }

    // Méthode pour recevoir la réponse et afficher ses détails
    public void setReponseDetails(Reponse reponse) {
        this.reponseActuelle = reponse;

        if (reponse != null) {
            // Afficher les détails de la réponse
            if (idReclamationTF != null) {
                idReclamationTF.setText(String.valueOf(reponse.getIdReclamation()));
            }

            if (contenuReponseArea != null) {
                contenuReponseArea.setText(reponse.getContenu());
            }

            if (dateReponseLabel != null) {
                dateReponseLabel.setText("Date: " + formatDate(reponse));
            }

            // Vous pouvez également afficher les détails de la réclamation associée
            loadReclamationDetails(reponse.getIdReclamation());
        }
    }

    private void loadReclamationDetails(int reclamationId) {
        // TODO: Charger les détails de la réclamation depuis la base de données
        // Exemple:
        // Reclamation reclamation = reclamationService.getById(reclamationId);
        // if (reclamation != null) {
        //     titreReclamationLabel.setText(reclamation.getTitre());
        //     contenuReclamationArea.setText(reclamation.getDescription());
        //     statutLabel.setText("Statut: " + reclamation.getStatut());
        // }
    }

    private String formatDate(Reponse reponse) {
        // Formater la date selon vos besoins
        if (reponse.getDateReponse() != null) {
            return reponse.getDateReponse().toString();
        }
        return "Date non disponible";
    }


}