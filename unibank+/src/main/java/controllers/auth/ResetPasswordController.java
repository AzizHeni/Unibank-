package controllers.auth;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import models.Utilisateur;
import services.auth.EmailService;
import services.user.UtilisateurService;
import utils.NavigationManager;
import utils.SessionManager;
import utils.ValidationUtils;

import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class ResetPasswordController implements Initializable {
    
    @FXML private Label emailLabel;
    @FXML private TextField code1, code2, code3, code4, code5, code6;
    @FXML private Label codeError;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisible;
    @FXML private Label togglePassword;
    @FXML private Label passwordError;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField confirmPasswordVisible;
    @FXML private Label toggleConfirmPassword;
    @FXML private Label confirmPasswordError;
    @FXML private Label messageLabel;
    @FXML private Button submitButton;
    @FXML private Hyperlink resendLink;
    @FXML private ProgressIndicator loadingIndicator;
    
    private TextField[] codeFields;
    private UtilisateurService utilisateurService;
    private EmailService emailService;
    private String userEmail;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        utilisateurService = new UtilisateurService();
        emailService = new EmailService();
        
        userEmail = SessionManager.getInstance().getPasswordResetEmail();
        if (userEmail == null || userEmail.isEmpty()) {
            NavigationManager.navigateToForgotPassword();
            return;
        }
        
        String maskedEmail = maskEmail(userEmail);
        emailLabel.setText(maskedEmail);
        
        codeFields = new TextField[]{code1, code2, code3, code4, code5, code6};
        setupCodeFields();
        
        passwordVisible.textProperty().bindBidirectional(passwordField.textProperty());
        confirmPasswordVisible.textProperty().bindBidirectional(confirmPasswordField.textProperty());
        passwordField.textProperty().addListener((obs, old, val) -> clearFieldError(passwordField, passwordError));
        confirmPasswordField.textProperty().addListener((obs, old, val) -> clearFieldError(confirmPasswordField, confirmPasswordError));
    }
    
    private void setupCodeFields() {
        for (int i = 0; i < codeFields.length; i++) {
            final int index = i;
            TextField field = codeFields[i];
            
            field.textProperty().addListener((obs, oldValue, newValue) -> {
                clearCodeError();
                if (newValue.length() > 1) {
                    field.setText(newValue.substring(0, 1).toUpperCase());
                } else if (newValue.length() == 1) {
                    field.setText(newValue.toUpperCase());
                    if (index < codeFields.length - 1) {
                        codeFields[index + 1].requestFocus();
                    }
                }
            });
            
            field.setOnKeyPressed(event -> {
                switch (event.getCode()) {
                    case BACK_SPACE:
                        if (field.getText().isEmpty() && index > 0) {
                            codeFields[index - 1].requestFocus();
                            codeFields[index - 1].clear();
                        }
                        break;
                    case LEFT:
                        if (index > 0) codeFields[index - 1].requestFocus();
                        break;
                    case RIGHT:
                        if (index < codeFields.length - 1) codeFields[index + 1].requestFocus();
                        break;
                    default:
                        break;
                }
            });
        }
    }
    
    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 3) {
            return email.substring(0, 1) + "***" + email.substring(atIndex);
        }
        return email.substring(0, 3) + "***" + email.substring(atIndex);
    }
    
    @FXML
    private void handleSubmit() {
        clearAllMessages();
        
        StringBuilder codeBuilder = new StringBuilder();
        for (TextField field : codeFields) {
            codeBuilder.append(field.getText());
        }
        String code = codeBuilder.toString();
        
        boolean isValid = true;
        
        if (code.length() != 6) {
            showCodeError("Veuillez entrer le code à 6 chiffres");
            isValid = false;
        }
        
        String password = passwordField.getText();
        ValidationUtils.ValidationResult passwordValidation = ValidationUtils.validatePassword(password);
        if (!passwordValidation.isValid()) {
            showFieldError(passwordField, passwordError, passwordValidation.getErrorMessage());
            isValid = false;
        }
        
        String confirmPassword = confirmPasswordField.getText();
        if (!password.equals(confirmPassword)) {
            showFieldError(confirmPasswordField, confirmPasswordError, "Les mots de passe ne correspondent pas");
            isValid = false;
        }
        
        if (!isValid) return;
        
        setLoading(true);
        
        new Thread(() -> {
            try {
                Utilisateur user = utilisateurService.findByEmail(userEmail);
                
                Platform.runLater(() -> {
                    if (user == null) {
                        setLoading(false);
                        showError("Utilisateur non trouvé.");
                        return;
                    }
                    
                    try {
                        boolean verified = utilisateurService.verifyPasswordResetToken(user.getIdUtilisateur(), code);
                        
                        if (!verified) {
                            setLoading(false);
                            showCodeError("Code invalide ou expiré");
                            return;
                        }
                        
                        boolean updated = utilisateurService.updatePassword(user.getIdUtilisateur(), password);
                        
                        setLoading(false);
                        
                        if (updated) {
                            SessionManager.getInstance().clearPasswordResetEmail();
                            showSuccess("Mot de passe réinitialisé avec succès !");
                            
                            new Thread(() -> {
                                try {
                                    Thread.sleep(2000);
                                    Platform.runLater(() -> NavigationManager.navigateToLogin());
                                } catch (InterruptedException e) {
                                    e.printStackTrace();
                                }
                            }).start();
                        } else {
                            showError("Erreur lors de la réinitialisation. Veuillez réessayer.");
                        }
                    } catch (SQLException e) {
                        setLoading(false);
                        showError("Erreur de base de données.");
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
    private void handleResend() {
        setLoading(true);
        resendLink.setDisable(true);
        
        new Thread(() -> {
            try {
                Utilisateur user = utilisateurService.findByEmail(userEmail);
                
                if (user != null) {
                    String otp = utilisateurService.generatePasswordResetToken(user.getIdUtilisateur());
                    
                    if (otp != null) {
                        emailService.sendPasswordResetEmail(user.getEmail(), user.getFullName(), otp);
                    }
                }
                
                Platform.runLater(() -> {
                    setLoading(false);
                    showSuccess("Un nouveau code a été envoyé à votre email.");
                    
                    new Thread(() -> {
                        try {
                            Thread.sleep(30000);
                            Platform.runLater(() -> resendLink.setDisable(false));
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    }).start();
                });
            } catch (SQLException e) {
                Platform.runLater(() -> {
                    setLoading(false);
                    resendLink.setDisable(false);
                    showError("Erreur lors de l'envoi du code.");
                    e.printStackTrace();
                });
            }
        }).start();
    }
    
    @FXML
    private void togglePasswordVisibility() {
        boolean showing = passwordVisible.isVisible();
        passwordField.setVisible(showing);
        passwordField.setManaged(showing);
        passwordVisible.setVisible(!showing);
        passwordVisible.setManaged(!showing);
        togglePassword.setText(showing ? "👁" : "🔒");
    }

    @FXML
    private void toggleConfirmPasswordVisibility() {
        boolean showing = confirmPasswordVisible.isVisible();
        confirmPasswordField.setVisible(showing);
        confirmPasswordField.setManaged(showing);
        confirmPasswordVisible.setVisible(!showing);
        confirmPasswordVisible.setManaged(!showing);
        toggleConfirmPassword.setText(showing ? "👁" : "🔒");
    }

    @FXML
    private void handleBack() {
        SessionManager.getInstance().clearPasswordResetEmail();
        NavigationManager.navigateToForgotPassword();
    }
    
    private void showFieldError(Control field, Label errorLabel, String message) {
        field.setStyle(field.getStyle() + "-fx-border-color: #E53E3E;");
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
    
    private void clearFieldError(Control field, Label errorLabel) {
        field.setStyle(field.getStyle().replace("-fx-border-color: #E53E3E;", ""));
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
    
    private void showCodeError(String message) {
        for (TextField field : codeFields) {
            field.setStyle(field.getStyle() + "-fx-border-color: #E53E3E;");
        }
        codeError.setText(message);
        codeError.setVisible(true);
        codeError.setManaged(true);
    }
    
    private void clearCodeError() {
        for (TextField field : codeFields) {
            field.setStyle(field.getStyle().replace("-fx-border-color: #E53E3E;", ""));
        }
        codeError.setVisible(false);
        codeError.setManaged(false);
    }
    
    private void clearAllMessages() {
        clearCodeError();
        clearFieldError(passwordField, passwordError);
        clearFieldError(confirmPasswordField, confirmPasswordError);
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
