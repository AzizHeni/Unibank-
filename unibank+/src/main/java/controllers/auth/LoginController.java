package controllers.auth;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.*;
import netscape.javascript.JSObject;
import services.auth.*;
import services.user.*;
import utils.*;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;
public class LoginController implements Initializable {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisible;
    @FXML private Label togglePassword;
    @FXML private Label emailError;
    @FXML private Label passwordError;
    @FXML private Label errorMessage;
    @FXML private Button loginButton;
    @FXML private Button signupButton;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Button captchaButton;
    @FXML private Label captchaStatus;
    @FXML private Label captchaError;
    private String captchaToken = null;
    private Stage captchaDialog;
    private CaptchaBridge captchaBridgeRef;
    private UtilisateurService utilisateurService;
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        utilisateurService = new UtilisateurService();
        emailField.textProperty().addListener((obs, old, val) -> clearFieldError(emailField, emailError));
        passwordField.textProperty().addListener((obs, old, val) -> clearFieldError(passwordField, passwordError));
        passwordVisible.textProperty().bindBidirectional(passwordField.textProperty());
        passwordField.setOnAction(e -> handleLogin());
        emailField.setOnAction(e -> passwordField.requestFocus());
        System.out.println("[LOG] Login controller initialized");
    }
    @FXML
    private void openCaptchaPopup() {
        if (captchaToken != null) return;
        captchaDialog = new Stage();
        captchaDialog.initStyle(StageStyle.TRANSPARENT);
        captchaDialog.initModality(Modality.APPLICATION_MODAL);
        VBox root = new VBox(16);
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-padding: 24; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 20, 0, 0, 5);");
        Label title = new Label("\uD83D\uDD12 Vérification de sécurité");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        WebView webView = new WebView();
        webView.setPrefSize(340, 500);
        webView.setMaxSize(340, 500);
        WebEngine engine = webView.getEngine();
        engine.setJavaScriptEnabled(true);
        engine.getLoadWorker().stateProperty().addListener((obs, old, state) -> {
            if (state == Worker.State.SUCCEEDED) {
                captchaBridgeRef = new CaptchaBridge();
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("javaBridge", captchaBridgeRef);
            }
        });
        String captchaUrl = HCaptchaService.getCaptchaUrl();
        if (captchaUrl != null) {
            engine.load(captchaUrl);
        }
        Button cancelBtn = new Button("Annuler");
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-padding: 8 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> captchaDialog.close());
        root.getChildren().addAll(title, webView, cancelBtn);
        VBox wrapper = new VBox(root);
        wrapper.setAlignment(Pos.CENTER);
        wrapper.setStyle("-fx-background-color: rgba(0,0,0,0.3); -fx-padding: 40;");
        Scene scene = new Scene(wrapper, 420, 600);
        scene.setFill(Color.TRANSPARENT);
        captchaDialog.setScene(scene);
        captchaDialog.showAndWait();
    }
    public class CaptchaBridge {
        public void onToken(String token) {
            Platform.runLater(() -> {
                captchaToken = (token != null && !token.isEmpty()) ? token : null;
                if (captchaToken != null) {
                    captchaError.setVisible(false);
                    captchaError.setManaged(false);
                    captchaButton.setText("✅ Vérifié");
                    captchaButton.setStyle("-fx-background-color: #f0fdf4; -fx-border-color: #86efac; -fx-border-radius: 8; -fx-background-radius: 8; -fx-font-size: 13px; -fx-text-fill: #16a34a; -fx-cursor: default;");
                    captchaStatus.setText("✅");
                    captchaStatus.setVisible(true);
                    captchaStatus.setManaged(true);
                    if (captchaDialog != null) captchaDialog.close();
                }
            });
        }
    }
    @FXML
    private void handleLogin() {
        clearAllErrors();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        boolean isValid = true;
        ValidationUtils.ValidationResult emailValidation = ValidationUtils.validateEmail(email);
        if (!emailValidation.isValid()) {
            showFieldError(emailField, emailError, emailValidation.getErrorMessage());
            isValid = false;
        }
        if (ValidationUtils.isEmpty(password)) {
            showFieldError(passwordField, passwordError, "Le mot de passe est requis");
            isValid = false;
        }
        if (!isValid) return;
        if (captchaToken == null) {
            captchaError.setText("Veuillez compléter la vérification captcha");
            captchaError.setVisible(true);
            captchaError.setManaged(true);
            return;
        }
        setLoading(true);
        new Thread(() -> {
            boolean captchaValid = HCaptchaService.verify(captchaToken);
            if (!captchaValid) {
                Platform.runLater(() -> {
                    setLoading(false);
                    captchaToken = null;
                    captchaError.setText("Vérification captcha échouée. Réessayez.");
                    captchaError.setVisible(true);
                    captchaError.setManaged(true);
                    resetCaptchaButton();
                });
                return;
            }
            try {
                Utilisateur user = utilisateurService.authenticate(email, password);
                Platform.runLater(() -> {
                    setLoading(false);
                    if (user == null) {
                        showError("Email ou mot de passe incorrect.");
                        return;
                    }
                    if (!user.isEstActif()) {
                        showError("Votre compte a été banni. Contactez le support.");
                        return;
                    }
                    if (!user.isVerified()) {
                        try {
                            String otp = utilisateurService.regenerateVerificationToken(user.getIdUtilisateur());
                            if (otp != null) {
                                System.out.println("[LOG] Unverified user login attempt: " + email);
                                System.out.println("[LOG] New OTP sent. Check console for code.");
                            }
                        } catch (SQLException e) {
                            e.printStackTrace();
                        }
                        SessionManager.getInstance().setCurrentUser(user);
                        NavigationManager.navigateToVerification();
                        return;
                    }
                    System.out.println("[DEBUG] User role: " + user.getRole() + ", isClient: " + user.isClient());
                    if (user.isClient()) {
                        ClientStatus status = user.getClientStatus();
                        System.out.println("[DEBUG] User client status: " + status);
                        if (status == ClientStatus.REJECTED) {
                            showError("Votre demande a été rejetée. Contactez le support.");
                            return;
                        }
                        if (status == ClientStatus.SUSPENDED) {
                            showError("Votre compte est suspendu. Contactez le support.");
                            return;
                        }
                        if (!SessionManager.getInstance().startSession(user)) {
                            showError("Erreur de session. Réessayez.");
                            return;
                        }
                        if (status == ClientStatus.PENDING) {
                            if (user.getSelectedOffer() == null || user.getSelectedOffer().isEmpty()) {
                                System.out.println("[DEBUG] Navigating to offers...");
                                NavigationManager.navigateToOffers();
                            } else {
                                System.out.println("[DEBUG] Navigating to waiting approval...");
                                NavigationManager.navigateToWaitingApproval();
                            }
                        } else if (status == ClientStatus.APPROVED) {
                            System.out.println("[DEBUG] Navigating to client dashboard...");
                            NavigationManager.navigateToClientDashboard();
                        } else {
                            System.out.println("[DEBUG] Unknown status, navigating to offers...");
                            NavigationManager.navigateToOffers();
                        }
                    } else {
                        if (!SessionManager.getInstance().startSession(user)) {
                            showError("Erreur de session. Réessayez.");
                            return;
                        }
                        NavigationManager.navigateToAdminDashboard();
                    }
                    System.out.println("[LOG] Login successful: " + email);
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
    private void togglePasswordVisibility() {
        boolean showing = passwordVisible.isVisible();
        passwordField.setVisible(showing);
        passwordField.setManaged(showing);
        passwordVisible.setVisible(!showing);
        passwordVisible.setManaged(!showing);
        togglePassword.setText(showing ? "👁" : "🔒");
    }

    @FXML
    private void handleGoToSignup() {
        NavigationManager.navigateToSignup();
    }
    
    @FXML
    private void handleForgotPassword() {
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
    private void clearAllErrors() {
        clearFieldError(emailField, emailError);
        clearFieldError(passwordField, passwordError);
        errorMessage.setVisible(false);
        errorMessage.setManaged(false);
        captchaError.setVisible(false);
        captchaError.setManaged(false);
    }
    private void showError(String message) {
        errorMessage.setText(message);
        errorMessage.setVisible(true);
        errorMessage.setManaged(true);
    }
    private void setLoading(boolean loading) {
        loginButton.setDisable(loading);
        signupButton.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }
    private void resetCaptchaButton() {
        captchaToken = null;
        captchaButton.setText("\uD83D\uDD12 Vérifier que vous n'êtes pas un robot");
        captchaButton.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #cbd5e1; -fx-border-radius: 8; -fx-background-radius: 8; -fx-font-size: 13px; -fx-text-fill: #475569; -fx-cursor: hand;");
        captchaStatus.setVisible(false);
        captchaStatus.setManaged(false);
    }
}
