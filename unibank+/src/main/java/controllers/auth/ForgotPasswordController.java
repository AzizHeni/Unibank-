package controllers.auth;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import services.auth.EmailService;
import services.user.UtilisateurService;
import utils.NavigationManager;
import utils.SessionManager;
import utils.ValidationUtils;
import models.Utilisateur;

import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class ForgotPasswordController implements Initializable {
    
    @FXML private TextField emailField;
    @FXML private Label emailError;
    @FXML private Label messageLabel;
    @FXML private Button submitButton;
    @FXML private ProgressIndicator loadingIndicator;
    
    private UtilisateurService utilisateurService;
    private EmailService emailService;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        utilisateurService = new UtilisateurService();
        emailService = new EmailService();
        
        emailField.textProperty().addListener((obs, old, val) -> clearFieldError());
        emailField.setOnAction(e -> handleSubmit());
    }
    
    @FXML
    private void handleSubmit() {
        clearAllMessages();
        
        String email = emailField.getText().trim();
        
        ValidationUtils.ValidationResult emailValidation = ValidationUtils.validateEmail(email);
        if (!emailValidation.isValid()) {
            showFieldError(emailValidation.getErrorMessage());
            return;
        }
        
        setLoading(true);
        
        new Thread(() -> {
            try {
                Utilisateur user = utilisateurService.findByEmail(email);
                
                Platform.runLater(() -> {
                    setLoading(false);
                    
                    if (user == null) {
                        showError("Aucun compte n'est associé à cette adresse email.");
                        return;
                    }
                    
                    if (!user.isVerified()) {
                        showError("Votre compte n'est pas encore vérifié. Veuillez d'abord vérifier votre email.");
                        return;
                    }
                    
                    try {
                        String otp = utilisateurService.generatePasswordResetToken(user.getIdUtilisateur());
                        
                        if (otp != null) {
                            emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), otp);
                            
                            SessionManager.getInstance().setPasswordResetEmail(email);
                            
                            showSuccess("Un code de vérification a été envoyé à votre adresse email.");
                            
                            new Thread(() -> {
                                try {
                                    Thread.sleep(2000);
                                    Platform.runLater(() -> NavigationManager.navigateToResetPassword());
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                }
                            }).start();
                        } else {
                            showError("Une erreur est survenue. Veuillez réessayer.");
                        }
                    } catch (SQLException e) {
                        showError("Erreur lors de la génération du code. Veuillez réessayer.");
                        e.printStackTrace();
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
    private void handleBackToLogin() {
        NavigationManager.navigateToLogin();
    }
    
    private void showFieldError(String message) {
        emailField.setStyle(emailField.getStyle() + "-fx-border-color: #E53E3E;");
        emailError.setText(message);
        emailError.setVisible(true);
        emailError.setManaged(true);
    }
    
    private void clearFieldError() {
        emailField.setStyle(emailField.getStyle().replace("-fx-border-color: #E53E3E;", ""));
        emailError.setVisible(false);
        emailError.setManaged(false);
    }
    
    private void clearAllMessages() {
        clearFieldError();
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }
    
    private void showError(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #fee2e2; -fx-background-radius: 10;");
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }
    
    private void showSuccess(String message) {
        messageLabel.setText(message);
        messageLabel.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-padding: 12; -fx-background-color: #d1fae5; -fx-background-radius: 10;");
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }
    
    private void setLoading(boolean loading) {
        submitButton.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
}
