package controllers.auth;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import services.user.*;
import utils.*;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;
public class VerificationController implements Initializable {
    @FXML private TextField tokenField;
    @FXML private Label tokenError;
    @FXML private Label errorMessage;
    @FXML private Label successMessage;
    @FXML private Button verifyButton;
    @FXML private ProgressIndicator loadingIndicator;
    private UtilisateurService utilisateurService;
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        utilisateurService = new UtilisateurService();
        tokenField.textProperty().addListener((obs, old, val) -> {
            tokenError.setVisible(false);
            tokenError.setManaged(false);
        });
        System.out.println("[LOG] Verification controller initialized");
    }
    @FXML
    private void handleVerify() {
        clearMessages();
        String token = tokenField.getText().trim();
        if (token.isEmpty()) {
            showFieldError("Veuillez entrer le code de vérification");
            return;
        }
        setLoading(true);
        new Thread(() -> {
            try {
                boolean verified = utilisateurService.verifyEmail(token);
                Platform.runLater(() -> {
                    setLoading(false);
                    if (verified) {
                        showSuccess("Email vérifié avec succès! Vous pouvez maintenant vous connecter.");
                        new Thread(() -> {
                            try {
                                Thread.sleep(2000);
                                Platform.runLater(() -> NavigationManager.navigateToLogin());
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }).start();
                    } else {
                        showError("Code invalide ou expiré. Veuillez vérifier et réessayer.");
                    }
                });
            } catch (SQLException e) {
                Platform.runLater(() -> {
                    setLoading(false);
                    showError("Erreur de connexion à la base de données.");
                    e.printStackTrace();
                });
            }
        }).start();
    }
    @FXML
    private void handleGoToLogin() {
        NavigationManager.navigateToLogin();
    }
    private void showFieldError(String message) {
        tokenError.setText(message);
        tokenError.setVisible(true);
        tokenError.setManaged(true);
    }
    private void clearMessages() {
        tokenError.setVisible(false);
        tokenError.setManaged(false);
        errorMessage.setVisible(false);
        errorMessage.setManaged(false);
        successMessage.setVisible(false);
        successMessage.setManaged(false);
    }
    private void showError(String message) {
        errorMessage.setText(message);
        errorMessage.setVisible(true);
        errorMessage.setManaged(true);
    }
    private void showSuccess(String message) {
        successMessage.setText(message);
        successMessage.setVisible(true);
        successMessage.setManaged(true);
    }
    private void setLoading(boolean loading) {
        verifyButton.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
}
