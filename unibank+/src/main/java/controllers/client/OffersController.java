package controllers.client;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import models.ClientStatus;
import models.Utilisateur;
import services.user.UtilisateurService;
import utils.SessionManager;
import java.io.IOException;
public class OffersController {
    @FXML private VBox courantCard;
    @FXML private VBox epargneCard;
    @FXML private Button selectCourantBtn;
    @FXML private Button selectEpargneBtn;
    @FXML private ProgressIndicator loadingIndicator;
    private final UtilisateurService utilisateurService = new UtilisateurService();
    private Utilisateur currentUser;
    @FXML
    public void initialize() {
        currentUser = SessionManager.getInstance().getCurrentUser();
        if (currentUser == null) {
            navigateToLogin();
            return;
        }
        setupCardHoverEffects();
    }
    private void setupCardHoverEffects() {
        String normalStyle = "-fx-background-color: white; -fx-padding: 35; -fx-background-radius: 20; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 15, 0, 0, 5); -fx-cursor: hand;";
        String hoverStyle = "-fx-background-color: white; -fx-padding: 35; -fx-background-radius: 20; -fx-effect: dropshadow(gaussian, rgba(34,89,214,0.3), 20, 0, 0, 8); -fx-cursor: hand; -fx-border-color: #2259d6; -fx-border-width: 2; -fx-border-radius: 20;";
        String hoverEpargneStyle = "-fx-background-color: white; -fx-padding: 35; -fx-background-radius: 20; -fx-effect: dropshadow(gaussian, rgba(72,187,120,0.3), 20, 0, 0, 8); -fx-cursor: hand; -fx-border-color: #48BB78; -fx-border-width: 2; -fx-border-radius: 20;";
        courantCard.setOnMouseEntered(e -> courantCard.setStyle(hoverStyle));
        courantCard.setOnMouseExited(e -> courantCard.setStyle(normalStyle));
        epargneCard.setOnMouseEntered(e -> epargneCard.setStyle(hoverEpargneStyle));
        epargneCard.setOnMouseExited(e -> epargneCard.setStyle(normalStyle));
    }
    @FXML
    public void selectCourant() {
        selectOffer("COURANT");
    }
    @FXML
    public void selectEpargne() {
        selectOffer("EPARGNE");
    }
    private void selectOffer(String offerType) {
        if (currentUser == null) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Session expirée. Veuillez vous reconnecter.");
            navigateToLogin();
            return;
        }
        loadingIndicator.setVisible(true);
        loadingIndicator.setManaged(true);
        selectCourantBtn.setDisable(true);
        selectEpargneBtn.setDisable(true);
        new Thread(() -> {
            try {
                boolean success = utilisateurService.updateSelectedOffer(currentUser.getId(), offerType);
                Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loadingIndicator.setManaged(false);
                    if (success) {
                        currentUser.setSelectedOffer(offerType);
                        currentUser.setClientStatus(ClientStatus.PENDING);
                        SessionManager.getInstance().setCurrentUser(currentUser);
                        navigateToWaitingApproval();
                    } else {
                        selectCourantBtn.setDisable(false);
                        selectEpargneBtn.setDisable(false);
                        showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de sauvegarder votre choix. Veuillez réessayer.");
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loadingIndicator.setManaged(false);
                    selectCourantBtn.setDisable(false);
                    selectEpargneBtn.setDisable(false);
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Une erreur est survenue: " + e.getMessage());
                });
            }
        }).start();
    }
    @FXML
    public void handleLogout() {
        SessionManager.getInstance().endSession();
        navigateToLogin();
    }
    private void navigateToWaitingApproval() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/client/waiting_approval.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) courantCard.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("UniBank+ - En attente d'approbation");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de charger la page.");
        }
    }
    private void navigateToLogin() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/auth/login.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) courantCard.getScene().getWindow();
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
