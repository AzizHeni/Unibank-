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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ResourceBundle;
import javafx.util.StringConverter;
public class SignupController implements Initializable {
    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField emailField;
    @FXML private TextField telephoneField;
    @FXML private TextField cinField;
    @FXML private DatePicker dateNaissanceField;
    @FXML private TextArea adresseField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField passwordVisible;
    @FXML private TextField confirmPasswordVisible;
    @FXML private Label togglePassword;
    @FXML private Label toggleConfirmPassword;
    @FXML private Label nomError;
    @FXML private Label prenomError;
    @FXML private Label emailError;
    @FXML private Label telephoneError;
    @FXML private Label cinError;
    @FXML private Label dateNaissanceError;
    @FXML private Label adresseError;
    @FXML private Label passwordError;
    @FXML private Label confirmPasswordError;
    @FXML private Label errorMessage;
    @FXML private Label successMessage;
    @FXML private Button signupButton;
    @FXML private Hyperlink loginLink;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Button captchaButton;
    @FXML private Label captchaStatus;
    @FXML private Label captchaError;
    private String captchaToken = null;
    private Stage captchaDialog;
    private CaptchaBridge captchaBridgeRef;
    private UtilisateurService utilisateurService;
    private EmailService emailService;
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        utilisateurService = new UtilisateurService();
        emailService = new EmailService();
        passwordVisible.textProperty().bindBidirectional(passwordField.textProperty());
        confirmPasswordVisible.textProperty().bindBidirectional(confirmPasswordField.textProperty());
        dateNaissanceField.setEditable(true);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        dateNaissanceField.setConverter(new StringConverter<LocalDate>() {
            @Override
            public String toString(LocalDate date) {
                return date != null ? dateFormatter.format(date) : "";
            }
            @Override
            public LocalDate fromString(String string) {
                if (string != null && !string.trim().isEmpty()) {
                    try {
                        return LocalDate.parse(string.trim(), dateFormatter);
                    } catch (DateTimeParseException e) {
                        return null;
                    }
                }
                return null;
            }
        });
        dateNaissanceField.setPromptText("jj/mm/aaaa");
        
        dateNaissanceField.getEditor().setTextFormatter(new TextFormatter<>(change -> {
            if (change.isContentChange()) {
                String oldText = change.getControlText();
                String newText = change.getControlNewText();

                String digitsOnly = newText.replaceAll("[^0-9]", "");

                if (digitsOnly.length() > 8) {
                    digitsOnly = digitsOnly.substring(0, 8);
                }

                StringBuilder formatted = new StringBuilder();
                for (int i = 0; i < digitsOnly.length(); i++) {
                    if (i == 2 || i == 4) {
                        formatted.append("/");
                    }
                    formatted.append(digitsOnly.charAt(i));
                }

                String formattedStr = formatted.toString();

                int caretInNew = change.getCaretPosition();
                int digitsBefore = 0;
                for (int i = 0; i < caretInNew && i < newText.length(); i++) {
                    if (Character.isDigit(newText.charAt(i))) {
                        digitsBefore++;
                    }
                }

                int newCaretPos = 0;
                int digitCount = 0;
                for (int i = 0; i < formattedStr.length(); i++) {
                    if (digitCount == digitsBefore) {
                        newCaretPos = i;
                        break;
                    }
                    if (Character.isDigit(formattedStr.charAt(i))) {
                        digitCount++;
                    }
                    newCaretPos = i + 1;
                }

                change.setText(formattedStr);
                change.setRange(0, oldText.length());
                change.selectRange(newCaretPos, newCaretPos);
            }
            return change;
        }));
        dateNaissanceField.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setDisable(empty || date.isAfter(LocalDate.now().minusYears(18)));
            }
        });
        System.out.println("[LOG] Signup controller initialized");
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
    private void handleSignup() {
        clearAllErrors();
        String nom = nomField.getText().trim();
        String prenom = prenomField.getText().trim();
        String email = emailField.getText().trim();
        String telephone = telephoneField.getText().trim();
        String cin = cinField.getText().trim();
        LocalDate dateNaissance = dateNaissanceField.getValue();
        String adresse = adresseField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        boolean isValid = true;
        ValidationUtils.ValidationResult nomValidation = ValidationUtils.validateName(nom, "Nom");
        if (!nomValidation.isValid()) {
            showFieldError(nomError, nomValidation.getErrorMessage());
            isValid = false;
        }
        ValidationUtils.ValidationResult prenomValidation = ValidationUtils.validateName(prenom, "Prénom");
        if (!prenomValidation.isValid()) {
            showFieldError(prenomError, prenomValidation.getErrorMessage());
            isValid = false;
        }
        ValidationUtils.ValidationResult emailValidation = ValidationUtils.validateEmail(email);
        if (!emailValidation.isValid()) {
            showFieldError(emailError, emailValidation.getErrorMessage());
            isValid = false;
        }
        if (telephone.isEmpty()) {
            showFieldError(telephoneError, "Le telephone est requis");
            isValid = false;
        } else {
            ValidationUtils.ValidationResult phoneValidation = ValidationUtils.validatePhone(telephone);
            if (!phoneValidation.isValid()) {
                showFieldError(telephoneError, phoneValidation.getErrorMessage());
                isValid = false;
            }
        }
        if (cin.isEmpty()) {
            showFieldError(cinError, "Le CIN est requis");
            isValid = false;
        } else {
            ValidationUtils.ValidationResult cinValidation = ValidationUtils.validateCIN(cin);
            if (!cinValidation.isValid()) {
                showFieldError(cinError, cinValidation.getErrorMessage());
                isValid = false;
            }
        }
        if (dateNaissance == null) {
            showFieldError(dateNaissanceError, "La date de naissance est requise");
            isValid = false;
        } else if (dateNaissance.isAfter(LocalDate.now().minusYears(18))) {
            showFieldError(dateNaissanceError, "Vous devez avoir au moins 18 ans");
            isValid = false;
        }
        if (ValidationUtils.isEmpty(adresse)) {
            showFieldError(adresseError, "L'adresse est requise");
            isValid = false;
        } else if (adresse.length() < 10) {
            showFieldError(adresseError, "L'adresse doit contenir au moins 10 caractères");
            isValid = false;
        }
        ValidationUtils.ValidationResult passwordValidation = ValidationUtils.validatePassword(password);
        if (!passwordValidation.isValid()) {
            showFieldError(passwordError, passwordValidation.getErrorMessage());
            isValid = false;
        }
        if (!password.equals(confirmPassword)) {
            showFieldError(confirmPasswordError, "Les mots de passe ne correspondent pas");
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
                if (utilisateurService.emailExists(email)) {
                    Platform.runLater(() -> {
                        setLoading(false);
                        showError("Cette adresse email est déjà utilisée.");
                    });
                    return;
                }
                if (utilisateurService.cinExists(cin)) {
                    Platform.runLater(() -> {
                        setLoading(false);
                        showError("Ce numéro CIN est déjà enregistré.");
                    });
                    return;
                }
                Utilisateur newUser = new Utilisateur(nom, prenom, email, password, telephone, cin, adresse, dateNaissance);
                Utilisateur createdUser = utilisateurService.createClient(newUser);
                if (createdUser != null) {
                    emailService.sendVerificationEmail(createdUser.getEmail(), createdUser.getFullName(), createdUser.getVerificationToken());
                    Platform.runLater(() -> {
                        setLoading(false);
                        showSuccess("Compte créé avec succès! Un email de vérification a été envoyé à " + email + ". Vérifiez votre boîte de réception.");
                        clearForm();
                        new Thread(() -> {
                            try {
                                Thread.sleep(3000);
                                Platform.runLater(() -> NavigationManager.navigateToVerification());
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                        }).start();
                    });
                } else {
                    Platform.runLater(() -> {
                        setLoading(false);
                        showError("Erreur lors de la création du compte. Veuillez réessayer.");
                    });
                }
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
    private void toggleConfirmPasswordVisibility() {
        boolean showing = confirmPasswordVisible.isVisible();
        confirmPasswordField.setVisible(showing);
        confirmPasswordField.setManaged(showing);
        confirmPasswordVisible.setVisible(!showing);
        confirmPasswordVisible.setManaged(!showing);
        toggleConfirmPassword.setText(showing ? "👁" : "🔒");
    }

    @FXML
    private void handleGoToLogin() {
        NavigationManager.navigateToLogin();
    }
    private void showFieldError(Label errorLabel, String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
    private void clearAllErrors() {
        Label[] errors = {nomError, prenomError, emailError, telephoneError, cinError,
                         dateNaissanceError, adresseError, passwordError, confirmPasswordError};
        for (Label error : errors) {
            error.setVisible(false);
            error.setManaged(false);
        }
        errorMessage.setVisible(false);
        errorMessage.setManaged(false);
        successMessage.setVisible(false);
        successMessage.setManaged(false);
        captchaError.setVisible(false);
        captchaError.setManaged(false);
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
    private void clearForm() {
        nomField.clear();
        prenomField.clear();
        emailField.clear();
        telephoneField.clear();
        cinField.clear();
        dateNaissanceField.setValue(null);
        adresseField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        captchaToken = null;
        resetCaptchaButton();
    }
    private void setLoading(boolean loading) {
        signupButton.setDisable(loading);
        loginLink.setDisable(loading);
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
