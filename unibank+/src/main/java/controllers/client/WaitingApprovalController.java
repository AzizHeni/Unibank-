package controllers.client;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import models.ClientStatus;
import models.Utilisateur;
import services.user.UtilisateurService;
import utils.SessionManager;
import java.io.IOException;
public class WaitingApprovalController {
    @FXML private Label userNameLabel;
    @FXML private Label userEmailLabel;
    @FXML private Label selectedOfferLabel;
    @FXML private Label accountIcon;
    @FXML private Label accountDescription;
    @FXML private VBox accountIconBox;
    @FXML private Label feature1;
    @FXML private Label feature2;
    @FXML private Label feature3;
    private final UtilisateurService utilisateurService = new UtilisateurService();
    private Utilisateur currentUser;
    @FXML
    public void initialize() {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            navigateToLogin(null);
            return;
        }
        displayUserInfo();
    }
    private void displayUserInfo() {
        userNameLabel.setText(currentUser.getFullName());
        userEmailLabel.setText(currentUser.getEmail());
        String offer = currentUser.getSelectedOffer();
        boolean isCourant = offer != null && offer.equals("COURANT");
        if (isCourant) {
            selectedOfferLabel.setText("Compte Courant");
            accountIcon.setText("💳");
            accountDescription.setText("Pour vos opérations quotidiennes");
            accountIconBox.setStyle("-fx-background-color: #d1cbf9; -fx-background-radius: 50;");
            feature1.setText("Carte gratuite");
            feature2.setText("Virements illimités");
            feature3.setText("Découvert autorisé");
        } else {
            selectedOfferLabel.setText("Compte Épargne");
            accountIcon.setText("🏦");
            accountDescription.setText("Faites fructifier votre argent");
            accountIconBox.setStyle("-fx-background-color: #C6F6D5; -fx-background-radius: 50;");
            feature1.setText("Taux 4.5%/an");
            feature2.setText("Capital garanti");
            feature3.setText("Retraits flexibles");
        }
    }
    @FXML
    public void checkStatus(ActionEvent event) {
        new Thread(() -> {
            try {
                Utilisateur updatedUser = utilisateurService.findById(currentUser.getId());
                Platform.runLater(() -> {
                    if (updatedUser != null) {
                        currentUser = updatedUser;
                        SessionManager.getInstance().setCurrentUser(currentUser);
                        if (updatedUser.getClientStatus() == ClientStatus.APPROVED) {
                            showAlert(Alert.AlertType.INFORMATION, "Bonne nouvelle !",
                                "Votre compte a été approuvé ! Vous allez être redirigé vers votre tableau de bord.");
                            navigateToDashboard();
                        } else if (updatedUser.getClientStatus() == ClientStatus.REJECTED) {
                            showAlert(Alert.AlertType.WARNING, "Demande refusée",
                                "Votre demande a été refusée. Veuillez contacter le support pour plus d'informations.");
                        } else {
                            showAlert(Alert.AlertType.INFORMATION, "Statut",
                                "Votre demande est toujours en cours de traitement. Merci de patienter.");
                        }
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showAlert(Alert.AlertType.ERROR, "Erreur",
                        "Impossible de vérifier le statut. Veuillez réessayer plus tard.");
                });
            }
        }).start();
    }
    @FXML
    public void handleLogout(ActionEvent event) {
        SessionManager.getInstance().endSession();
        navigateToLogin(event);
    }
    private void navigateToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/client_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) userNameLabel.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("UniBank+ - Tableau de bord");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de charger le tableau de bord.");
        }
    }
    private void navigateToLogin(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/auth/login.fxml"));
            Parent root = loader.load();
            Stage stage;
            if (event != null) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else if (userNameLabel != null && userNameLabel.getScene() != null) {
                stage = (Stage) userNameLabel.getScene().getWindow();
            } else {
                return;
            }
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("UniBank+ - Connexion");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
