package controllers.client;

import models.Reclamation;
import models.Reponse;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import javafx.stage.Stage;
import java.io.File;

import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.geometry.*;
import javafx.scene.paint.*;
import javafx.scene.effect.*;
import javafx.scene.image.Image;

import javax.sound.sampled.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import services.Reclamtion.AIService;
import services.Reclamtion.ImageAnalysisService;
import services.Reclamtion.ReclamationService;
import services.Reclamtion.ReponseService;
import services.Reclamtion.VoiceToText;
import javafx.stage.Popup;

import java.io.IOException;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;

import java.util.List;
import java.util.stream.Collectors;
import services.Reclamtion.ToxicityService;  // Pas "services.Reclamtion.ToxicityService"
import javafx.scene.control.Alert;

public class AjouterReclamation {

    private Reclamation selectedReclamation = null;

    private final ReclamationService rs = new ReclamationService();
    private final ReponseService reponseService = new ReponseService();
    private final AIService aiService = new AIService();
    private ToxicityService toxicityService = new ToxicityService();
    // ===== Champs =====
    @FXML private TextField sujetTF;
    @FXML private TextArea descriptionTA;
    @FXML private TextField idUserTF;

    // ===== VBox pour affichage cartes =====
    @FXML private VBox vboxReclamations;

    // ===== Notifications =====
    @FXML private Label lblNotificationBadge;

    @FXML
    private ImageView imgNotification;     @FXML private Button btnDeconnexion;

    private int clientId = 1;
    private Clip errorClip = null;
    private boolean isFinancial;
    // ================= VARIABLES D'INSTANCE =================
    private VoiceToText voiceToText;
    private boolean isRecording = false;

    @FXML
    private Button btnVoice; // Bouton pour démarrer/arrêter l'enregistrement
    @FXML
    private Label voiceStatusLabel; // Label pour afficher le statut

    // ================= INITIALIZE =================
    @FXML
    public void initialize() {
        // Check if idUserTF exists before using it
        if (idUserTF != null) {
            idUserTF.setText(String.valueOf(clientId));
            idUserTF.setEditable(false);
        }

        // Only call these methods if their components exist
        afficherMesReclamations();
        actualiserBadgeNotification();

        if (imgNotification != null) {
            imgNotification.setOnMouseClicked(e -> afficherReponsesNonLues());
        }

        try {
            voiceToText = new VoiceToText();
            if (voiceStatusLabel != null) {
                voiceStatusLabel.setText("🎤 Cliquez pour enregistrer");
                voiceStatusLabel.setStyle("-fx-text-fill: #64748b;");
            }
        } catch (Throwable e) {
            System.err.println("Vosk non disponible: " + e.getMessage());
            voiceToText = null;
            if (btnVoice != null) {
                btnVoice.setDisable(true);
            }
            if (voiceStatusLabel != null) {
                voiceStatusLabel.setText("❌ Reconnaissance vocale non disponible");
                voiceStatusLabel.setStyle("-fx-text-fill: #94a3b8;");
            }
        }
    }

    // ================= AJOUTER RECLAMATION =================
// ================= BOUTON VOCAL =================
    @FXML
    private void toggleVoiceRecording() {
        if (voiceToText == null) {
            if (voiceStatusLabel != null)
                voiceStatusLabel.setText("❌ Reconnaissance vocale non disponible");
            return;
        }
        if (!isRecording) {
            // DÉMARRER
            try {
                voiceToText.startRecording();
                isRecording = true;
                btnVoice.setText("⏹️ Arrêter l'enregistrement");
                btnVoice.setStyle("-fx-background-color: #ef4444;");
                voiceStatusLabel.setText("🔴 Enregistrement en cours...");
                descriptionTA.setPromptText("Parlez maintenant...");
            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            // ARRÊTER
            String result = voiceToText.stopRecording();
            isRecording = false;
            btnVoice.setText("🎤 Enregistrer");
            btnVoice.setStyle("-fx-background-color: #2259d6;");

            if (result != null && !result.isEmpty() && !result.equals("Aucun texte reconnu")) {
                descriptionTA.setText(result);
                voiceStatusLabel.setText("✅ Texte transcrit: " + result);
            } else {
                voiceStatusLabel.setText("⚠️ Aucun texte reconnu");
            }
            descriptionTA.setPromptText("Description");
        }
    }

    private String fixFrenchEncoding(String text) {
        if (text == null || text.isEmpty()) return text;

        try {
            // Correction manuelle des caractères français courants
            text = text.replaceAll("Ã©", "é")
                    .replaceAll("Ã¨", "è")
                    .replaceAll("Ãª", "ê")
                    .replaceAll("Ã§", "ç")
                    .replaceAll("Ã ", "à")
                    .replaceAll("Ã®", "î")
                    .replaceAll("Ã´", "ô")
                    .replaceAll("Ã¹", "ù")
                    .replaceAll("Ã¼", "ü")
                    .replaceAll("Å“", "œ")
                    .replaceAll("Â", "")
                    .replaceAll("€", "euro");

            return text;
        } catch (Exception e) {
            return text;
        }
    }

    private void startVoiceRecording() {
        if (voiceToText == null) return;
        try {
            voiceToText.startRecording();
            isRecording = true;

            // Mettre à jour l'interface
            btnVoice.setText("⏹️ Arrêter");
            btnVoice.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-background-radius: 20; -fx-padding: 8 16;");
            voiceStatusLabel.setText("🔴 Enregistrement en cours... Cliquez sur 'Arrêter' quand vous avez fini");
            voiceStatusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            descriptionTA.setPromptText("Parlez maintenant...");

            System.out.println("🎤 Enregistrement vocal démarré");

        } catch (Exception e) {
            e.printStackTrace();
            afficherAlerteModerne(
                    Alert.AlertType.ERROR,
                    "❌ ERREUR",
                    "Impossible de démarrer l'enregistrement: " + e.getMessage(),
                    null
            );
        }
    }

    private void stopVoiceRecording() {
        if (voiceToText == null) return;
        try {
            String transcribedText = voiceToText.stopRecording();
            isRecording = false;
            transcribedText = fixFrenchEncoding(transcribedText); // Ajouter cette ligne

            // Réinitialiser l'interface
            btnVoice.setText("🎤 Enregistrer");
            btnVoice.setStyle("-fx-background-color: #2259d6; -fx-text-fill: white; -fx-background-radius: 20; -fx-padding: 8 16;");
            voiceStatusLabel.setText("✅ Enregistrement terminé");
            voiceStatusLabel.setStyle("-fx-text-fill: green;");
            descriptionTA.setPromptText("Description");

            // Afficher le texte transcrit dans la TextArea
            if (transcribedText != null && !transcribedText.isEmpty() && !transcribedText.startsWith("Erreur")) {
                descriptionTA.setText(transcribedText);
                voiceStatusLabel.setText("✅ Texte transcrit avec succès");

                // Optionnel: démarrer automatiquement la validation après transcription
                // Demander à l'utilisateur s'il veut continuer
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                confirm.setTitle("Confirmation");
                confirm.setHeaderText("Transcription terminée");
                confirm.setContentText("Voulez-vous ajouter cette réclamation maintenant ?");

                if (confirm.showAndWait().get() == ButtonType.OK) {
                    ajouterReclamation();                }

            } else if (transcribedText == null || transcribedText.isEmpty()) {
                descriptionTA.setText("");
                voiceStatusLabel.setText("⚠️ Aucun texte reconnu, réessayez");
                voiceStatusLabel.setStyle("-fx-text-fill: orange;");
            } else {
                descriptionTA.setText(transcribedText);
            }

            System.out.println("✅ Enregistrement terminé - Texte: " + transcribedText);

        } catch (Exception e) {
            e.printStackTrace();
            afficherAlerteModerne(
                    Alert.AlertType.ERROR,
                    "❌ ERREUR",
                    "Erreur lors de l'arrêt: " + e.getMessage(),
                    null
            );
        }
    }


    @FXML
    void ajouterReclamation() {

        if (!controleSaisie()) return;

        try {
            String description;

            // Si l'enregistrement est en cours, on l'arrête d'abord
            if (isRecording) {
                stopVoiceRecording();
                description = descriptionTA.getText().trim();
            } else {
                description = descriptionTA.getText().trim();
            }

            // Vérifier que la description n'est pas vide
            if (description.isEmpty() || description.equals("Aucun texte reconnu") || description.startsWith("⚠️")) {
                afficherAlerteModerne(
                        Alert.AlertType.WARNING,
                        "⚠️ DESCRIPTION REQUISE",
                        "Veuillez saisir une description ou utiliser l'enregistrement vocal.",
                        null
                );
                return;
            }

            // =======================
            // 🔹 Vérification toxicité du texte
            // =======================
            ToxicityService toxicityService = new ToxicityService();
            boolean toxique = toxicityService.isToxic(description);

            if (toxique) {
                playErrorSound();
                afficherAlerteModerne(
                        Alert.AlertType.ERROR,
                        "⛔ CONTENU INTERDIT",
                        "Votre réclamation contient des mots inappropriés ou offensants.\n" +
                                "Veuillez reformuler votre message avec un langage respectueux.",
                        () -> animateErrorButton(null)
                );
                return;
            }

            // =======================
            // 🔹 Gestion de l'image
            // =======================
            String imagePath = null;
            boolean isFinancialImage = true;
            String imageAnalyse = null;
            String dateAnalyseImage = null;

            if (selectedImagePath != null && !selectedImagePath.isBlank()) {
                try {
                    ImageAnalysisService imageService = new ImageAnalysisService();
                    ImageAnalysisService.ImageAnalysisResult analysis =
                            imageService.analyzeWithMetadata(selectedImagePath);

                    if (analysis == null) {
                        throw new Exception("Analyse image null");
                    }

                    imagePath = selectedImagePath;
                    boolean isAppropriate = analysis.isAppropriate();
                    isFinancialImage = analysis.isFinancial();
                    imageAnalyse = analysis.getJsonResult();
                    dateAnalyseImage = analysis.getAnalyseDateAsString();

                    // Sécurité si date null
                    if (dateAnalyseImage == null) {
                        dateAnalyseImage = LocalDateTime.now()
                                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                    }

                    // 🚫 Vérification NSFW
                    if (!isAppropriate) {
                        playErrorSound();
                        afficherAlerteModerne(
                                Alert.AlertType.ERROR,
                                "❌ IMAGE INAPPROPRIÉE",
                                "Cette image contient du contenu choquant ou inapproprié. " +
                                        "Veuillez sélectionner une image appropriée.",
                                () -> animateErrorButton(null)
                        );
                        return;
                    }

                    // 🚫 Vérification financière
                    if (!isFinancialImage) {
                        playErrorSound();
                        afficherAlerteModerne(
                                Alert.AlertType.ERROR,
                                "📄 IMAGE NON FINANCIÈRE",
                                "Veuillez joindre uniquement des images en lien avec la finance :\n\n" +
                                        "• Graphiques boursiers 📈\n" +
                                        "• Relevés bancaires 🏦\n" +
                                        "• Factures 🧾\n" +
                                        "• Documents comptables 📊\n\n" +
                                        "Légende détectée : " + analysis.getCaption(),
                                () -> animateErrorButton(null)
                        );
                        return;
                    }

                    System.out.println("✅ Image appropriée et financière validée");
                    System.out.println("📄 Caption détectée : " + analysis.getCaption());

                } catch (Exception e) {
                    System.err.println("❌ Erreur analyse image: " + e.getMessage());
                    playErrorSound();
                    afficherAlerteModerne(
                            Alert.AlertType.ERROR,
                            "❌ ERREUR ANALYSE",
                            "Impossible d'analyser l'image. Veuillez réessayer avec une autre image.",
                            () -> animateErrorButton(null)
                    );
                    return;
                }
            }

            // =======================
            // 🔹 Analyse sentiment texte
            // =======================
            String sentiment = aiService.analyzeSentiment(description);

            String dateNow = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            // =======================
            // 🔹 Création de la réclamation
            // =======================
            Reclamation r = new Reclamation(
                    sujetTF.getText().trim(),
                    description,
                    "EN_ATTENTE",
                    clientId,
                    dateNow,
                    sentiment,
                    imagePath,
                    imageAnalyse,
                    isFinancialImage,
                    dateAnalyseImage
            );

            rs.add(r);

            // Animation et message succès
            animateSuccess();

            String messageSucces = "Votre réclamation a été ajoutée avec succès !";
            if (imagePath != null) {
                messageSucces += "\n🖼️ Image financière jointe et validée.";
            }

            afficherAlerteModerne(
                    Alert.AlertType.INFORMATION,
                    "✅ SUCCÈS",
                    messageSucces,
                    null
            );

            resetForm();
            afficherMesReclamations();

        } catch (Exception e) {
            afficherAlerteModerne(
                    Alert.AlertType.ERROR,
                    "❌ ERREUR",
                    "Une erreur est survenue : " + e.getMessage(),
                    null
            );
        }
    }

    // ================= MÉTHODE DE NETTOYAGE =================
    public void cleanup() {
        if (voiceToText != null) {
            voiceToText.close();
        }
    }
    // ===== VARIABLE D'INSTANCE =====
    private String selectedImagePath = null;

    /**
     * Méthode à appeler quand l'utilisateur sélectionne une image
     */

    @FXML private Label lblImageSelectionnee;
    @FXML private ImageView imgPreview;

    @FXML
    private void choisirImage() {

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choisir une image financière");

        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Images",
                        "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp", "*.webp")
        );

        File selectedFile = fileChooser.showOpenDialog(null);

        if (selectedFile != null) {

            selectedImagePath = selectedFile.getAbsolutePath();

            lblImageSelectionnee.setText("📎 " + selectedFile.getName());
            lblImageSelectionnee.setStyle("-fx-text-fill: #ffffff;");

            try {
                Image image = new Image(selectedFile.toURI().toString());
                imgPreview.setImage(image);
                imgPreview.setVisible(true);
            } catch (Exception e) {
                System.err.println("❌ Erreur chargement image: " + e.getMessage());
            }
        }
    }
    /**
     * Joue un son d'erreur personnalisé
     */
    private void playErrorSound() {
        try {
            // Arrêter le son précédent s'il est encore en cours
            if (errorClip != null && errorClip.isRunning()) {
                errorClip.stop();
                errorClip.close();
            }

            File soundFile = new File("C:\\Users\\Lamis\\IdeaProjects\\Gestion_Reclamation\\src\\main\\resources\\son\\Wrong Buzzer.wav");

            if (!soundFile.exists()) {
                System.err.println("❌ Fichier son non trouvé!");
                java.awt.Toolkit.getDefaultToolkit().beep();
                return;
            }

            AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(soundFile);
            errorClip = AudioSystem.getClip();
            errorClip.open(audioInputStream);
            errorClip.start();

            System.out.println("✅ Son joué avec javax.sound");

        } catch (Exception e) {
            System.err.println("❌ Erreur javax.sound: " + e.getMessage());
            java.awt.Toolkit.getDefaultToolkit().beep();
        }
    }

    /**
     * Arrête le son d'erreur
     */
    private void stopErrorSound() {
        if (errorClip != null) {
            if (errorClip.isRunning()) {
                errorClip.stop();
                System.out.println("🔇 Son arrêté");
            }
            errorClip.close();
            errorClip = null;
        }
    }

    /**
     * Affiche une alerte moderne et stylisée
     */
    private void afficherAlerteModerne(Alert.AlertType type, String titre, String contenu, Runnable animationCallback) {

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("");

        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setPrefSize(420, 280);
        dialogPane.setPadding(new Insets(25));

        // Effet d'ombre
        DropShadow dropShadow = new DropShadow();
        dropShadow.setRadius(15);
        dropShadow.setOffsetX(0);
        dropShadow.setOffsetY(5);
        dropShadow.setColor(Color.rgb(0, 0, 0, 0.3));
        dialogPane.setEffect(dropShadow);

        // Configuration des couleurs selon le type
        String bgGradient, accentColor, iconEmoji, borderColor;
        switch(type) {
            case ERROR:
                bgGradient = "linear-gradient(to bottom right, #fff8f8, #ffebee)";
                accentColor = "#f44336";
                borderColor = "#ef5350";
                iconEmoji = "⛔";
                break;
            case WARNING:
                bgGradient = "linear-gradient(to bottom right, #fff9e6, #fff3e0)";
                accentColor = "#ff9800";
                borderColor = "#ffb74d";
                iconEmoji = "⚠️";
                break;
            case INFORMATION:
                bgGradient = "linear-gradient(to bottom right, #e3f2fd, #e1f5fe)";
                accentColor = "#2196f3";
                borderColor = "#42a5f5";
                iconEmoji = "ℹ️";
                break;
            default:
                bgGradient = "linear-gradient(to bottom right, #f5f5f5, #eeeeee)";
                accentColor = "#9e9e9e";
                borderColor = "#bdbdbd";
                iconEmoji = "📌";
        }

        dialogPane.setStyle(
                "-fx-background-color: " + bgGradient + ";" +
                        "-fx-border-color: " + borderColor + ";" +
                        "-fx-border-width: 2px;" +
                        "-fx-border-radius: 15px;" +
                        "-fx-background-radius: 15px;"
        );

        // Contenu
        VBox content = new VBox(20);
        content.setAlignment(Pos.CENTER);

        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER);

        Text iconText = new Text(iconEmoji);
        iconText.setStyle("-fx-font-size: 48px;");

        Text titleText = new Text(titre);
        titleText.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-fill: " + accentColor + ";" +
                        "-fx-font-family: 'Segoe UI', 'Arial';"
        );

        headerBox.getChildren().addAll(iconText, titleText);

        Region separator = new Region();
        separator.setStyle(
                "-fx-background-color: " + accentColor + ";" +
                        "-fx-opacity: 0.3;" +
                        "-fx-background-radius: 2px;"
        );
        separator.setMaxWidth(250);
        separator.setPrefHeight(3);

        Text messageText = new Text(contenu);
        messageText.setStyle(
                "-fx-font-size: 14px;" +
                        "-fx-fill: #424242;" +
                        "-fx-font-family: 'Segoe UI', 'Arial';"
        );
        messageText.setWrappingWidth(350);
        messageText.setTextAlignment(TextAlignment.CENTER);

        content.getChildren().addAll(headerBox, separator, messageText);

        // Bouton OK
        ButtonType okButtonType = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(okButtonType);

        Button okButton = (Button) dialogPane.lookupButton(okButtonType);

        // Style du bouton
        String buttonStyle =
                "-fx-background-color: " + accentColor + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10px 35px;" +
                        "-fx-background-radius: 25px;" +
                        "-fx-cursor: hand;" +
                        "-fx-font-family: 'Segoe UI', 'Arial';" +
                        "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 5, 0, 0, 2);";

        okButton.setStyle(buttonStyle);

        // Action pour arrêter le son
        okButton.setOnAction(e -> {
            stopErrorSound(); // 🛑 ARRÊTER LE SON ICI
            dialog.setResult(okButtonType);
            dialog.close();
        });

        // Effet hover
        okButton.setOnMouseEntered(e ->
                okButton.setStyle(buttonStyle.replace(accentColor, "derive(" + accentColor + ", -10%)"))
        );

        okButton.setOnMouseExited(e ->
                okButton.setStyle(buttonStyle)
        );

        dialogPane.setContent(content);

        // Animations
        ScaleTransition scaleIn = new ScaleTransition(Duration.millis(300), dialogPane);
        scaleIn.setFromX(0.7);
        scaleIn.setFromY(0.7);
        scaleIn.setToX(1);
        scaleIn.setToY(1);
        scaleIn.setInterpolator(Interpolator.EASE_OUT);
        scaleIn.play();

        FadeTransition fadeIn = new FadeTransition(Duration.millis(300), dialogPane);
        fadeIn.setFromValue(0);
        fadeIn.setToValue(1);
        fadeIn.play();

        // Animation d'erreur si nécessaire
        if (animationCallback != null && type == Alert.AlertType.ERROR) {
            Platform.runLater(() -> {
                Button btn = (Button) dialogPane.lookupButton(okButtonType);
                if (btn != null) {
                    animateErrorButton(btn);
                }
            });
        }

        // Arrêter le son si la fenêtre est fermée (bouton X)
        dialog.setOnCloseRequest(e -> stopErrorSound());

        dialog.showAndWait();
    }

    /**
     * Animation de tremblement moderne pour le bouton
     */
    private void animateErrorButton(Node button) {
        if (button == null) return;

        try {
            Timeline timeline = new Timeline(
                    new KeyFrame(Duration.millis(0), new KeyValue(button.translateXProperty(), 0)),
                    new KeyFrame(Duration.millis(50), new KeyValue(button.translateXProperty(), 10)),
                    new KeyFrame(Duration.millis(100), new KeyValue(button.translateXProperty(), -10)),
                    new KeyFrame(Duration.millis(150), new KeyValue(button.translateXProperty(), 7)),
                    new KeyFrame(Duration.millis(200), new KeyValue(button.translateXProperty(), -7)),
                    new KeyFrame(Duration.millis(250), new KeyValue(button.translateXProperty(), 4)),
                    new KeyFrame(Duration.millis(300), new KeyValue(button.translateXProperty(), -4)),
                    new KeyFrame(Duration.millis(350), new KeyValue(button.translateXProperty(), 0))
            );
            timeline.setCycleCount(1);
            timeline.play();

            // Animation de pulsation
            ScaleTransition pulse = new ScaleTransition(Duration.millis(350), button);
            pulse.setFromX(1.0);
            pulse.setFromY(1.0);
            pulse.setToX(1.1);
            pulse.setToY(1.1);
            pulse.setAutoReverse(true);
            pulse.setCycleCount(2);
            pulse.play();

        } catch (Exception e) {
            System.err.println("Erreur animation: " + e.getMessage());
        }
    }

    /**
     * Animation de succès moderne
     */
    private void animateSuccess() {
        try {
            // Animation de pulsation verte
            Timeline pulseTimeline = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(descriptionTA.scaleXProperty(), 1.0),
                            new KeyValue(descriptionTA.scaleYProperty(), 1.0),
                            new KeyValue(descriptionTA.styleProperty(),
                                    "-fx-border-color: #4caf50; -fx-border-width: 0; -fx-border-radius: 5px;")
                    ),
                    new KeyFrame(Duration.millis(200),
                            new KeyValue(descriptionTA.scaleXProperty(), 1.03),
                            new KeyValue(descriptionTA.scaleYProperty(), 1.03),
                            new KeyValue(descriptionTA.styleProperty(),
                                    "-fx-border-color: #4caf50; -fx-border-width: 3px; -fx-border-radius: 5px;")
                    ),
                    new KeyFrame(Duration.millis(400),
                            new KeyValue(descriptionTA.scaleXProperty(), 1.0),
                            new KeyValue(descriptionTA.scaleYProperty(), 1.0),
                            new KeyValue(descriptionTA.styleProperty(),
                                    "-fx-border-color: #4caf50; -fx-border-width: 0; -fx-border-radius: 5px;")
                    )
            );
            pulseTimeline.setCycleCount(2);
            pulseTimeline.play();

            // Effet de brillance
            FadeTransition glow = new FadeTransition(Duration.millis(400), descriptionTA);
            glow.setFromValue(1.0);
            glow.setToValue(0.8);
            glow.setAutoReverse(true);
            glow.setCycleCount(2);
            glow.play();

        } catch (Exception e) {
            System.err.println("Erreur animation succès: " + e.getMessage());
        }
    }

    // ================= MODIFIER =================
    @FXML
    void modifierReclamation() {
        if (selectedReclamation == null) {
            showAlert(Alert.AlertType.WARNING, "Sélection",
                    "Sélectionnez une réclamation en cliquant sur Modifier dans la carte.");
            return;
        }

        if (!controleSaisie()) return;

        try {
            selectedReclamation.setSujet(sujetTF.getText().trim());
            selectedReclamation.setDescription(descriptionTA.getText().trim());

            rs.update(selectedReclamation);

            resetForm();
            selectedReclamation = null;
            afficherMesReclamations();

        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Erreur", e.getMessage());
        }
    }

    // ================= SUPPRIMER =================
    @FXML
    void supprimerReclamation() {
        if (selectedReclamation == null) {
            showAlert(Alert.AlertType.WARNING,
                    "Sélection",
                    "Sélectionnez une réclamation en cliquant sur Supprimer dans la carte.");
            return;
        }

        rs.delete(selectedReclamation);

        showAlert(Alert.AlertType.INFORMATION,
                "Succès",
                "Réclamation supprimée.");

        selectedReclamation = null;
        afficherMesReclamations();
    }

    // ================= AFFICHER =================
    @FXML
    public void afficherMesReclamations() {
        List<Reclamation> reclamations = rs.getReclamationsByClient(clientId); // À créer si nécessaire
        vboxReclamations.getChildren().clear();

        if (reclamations.isEmpty()) {
            VBox emptyBox = new VBox(10);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setStyle("-fx-padding: 40;");
            Label emptyIcon = new Label("📭");
            emptyIcon.setStyle("-fx-font-size: 48px;");
            Label emptyText = new Label("Aucune réclamation pour le moment");
            emptyText.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8;");
            emptyBox.getChildren().addAll(emptyIcon, emptyText);
            vboxReclamations.getChildren().add(emptyBox);
            return;
        }

        for (Reclamation r : reclamations) {
            VBox card = createReclamationCard(r);
            vboxReclamations.getChildren().add(card);
        }
    }

    private VBox createReclamationCard(Reclamation r) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: white; -fx-padding: 15; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");

        // En-tête avec sujet et statut
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);

        Label sujetLabel = new Label(r.getSujet());
        sujetLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statutLabel = new Label(r.getStatut());
        String statutStyle = switch(r.getStatut()) {
            case "EN_ATTENTE" -> "-fx-background-color: #fef3c7; -fx-text-fill: #d97706;";
            case "TRAITEE" -> "-fx-background-color: #d1fae5; -fx-text-fill: #059669;";
            case "FERMEE" -> "-fx-background-color: #e2e8f0; -fx-text-fill: #64748b;";
            default -> "-fx-background-color: #e2e8f0; -fx-text-fill: #64748b;";
        };
        statutLabel.setStyle(statutStyle + " -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4 10; -fx-background-radius: 12;");

        header.getChildren().addAll(sujetLabel, spacer, statutLabel);

        // Description
        Label descLabel = new Label(r.getDescription());
        descLabel.setWrapText(true);
        descLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569; -fx-padding: 5 0;");
        descLabel.setMaxWidth(600);

        // Date et actions
        HBox footer = new HBox(10);
        footer.setAlignment(Pos.CENTER_LEFT);

        Label dateLabel = new Label("📅 " + r.getDateReclamation());
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");

        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        if (r.getStatut().equals("EN_ATTENTE")) {
            Button modifierBtn = new Button("✏️ Modifier");
            modifierBtn.setStyle("-fx-background-color: #eab308; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
            modifierBtn.setOnAction(e -> {
                selectedReclamation = r;
                sujetTF.setText(r.getSujet());
                descriptionTA.setText(r.getDescription());
            });

            Button supprimerBtn = new Button("🗑️ Supprimer");
            supprimerBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 12; -fx-background-radius: 6; -fx-cursor: hand;");
            supprimerBtn.setOnAction(e -> {
                selectedReclamation = r;
                supprimerReclamation();
            });

            footer.getChildren().addAll(dateLabel, spacer2, modifierBtn, supprimerBtn);
        } else {
            footer.getChildren().addAll(dateLabel, spacer2);
        }

        card.getChildren().addAll(header, descLabel, footer);
        return card;
    }

    // ================= RESET =================
    @FXML
    void resetForm() {
        sujetTF.clear();
        descriptionTA.clear();
        selectedReclamation = null;
    }

    // ================= Notifications =================
    // ================= Notifications modernes =================

    public void actualiserBadgeNotification() {
        int nbNonLues = reponseService.getReponsesNonLues(clientId).size();

        // Animation du badge
        if (nbNonLues > 0) {
            lblNotificationBadge.setText(String.valueOf(nbNonLues));
            lblNotificationBadge.setVisible(true);
            lblNotificationBadge.setManaged(true);

            // Effet de pulsation si nouvelles notifications
            if (!lblNotificationBadge.getStyleClass().contains("notification-pulse")) {
                lblNotificationBadge.getStyleClass().add("notification-pulse");
            }

            // Secouer légèrement l'icône pour attirer l'attention
            shakeIcon(imgNotification);
        } else {
            lblNotificationBadge.setVisible(false);
            lblNotificationBadge.setManaged(false);
            lblNotificationBadge.getStyleClass().remove("notification-pulse");
        }
    }


    private void shakeIcon(ImageView icon) {
        Timeline shake = new Timeline(
                new KeyFrame(Duration.millis(0), new KeyValue(icon.translateXProperty(), 0)),
                new KeyFrame(Duration.millis(50), new KeyValue(icon.translateXProperty(), -5)),
                new KeyFrame(Duration.millis(100), new KeyValue(icon.translateXProperty(), 5)),
                new KeyFrame(Duration.millis(150), new KeyValue(icon.translateXProperty(), -5)),
                new KeyFrame(Duration.millis(200), new KeyValue(icon.translateXProperty(), 5)),
                new KeyFrame(Duration.millis(250), new KeyValue(icon.translateXProperty(), 0))
        );
        shake.play();
    }

    private void afficherReponsesNonLues() {
        List<Reponse> nouvelles = reponseService.getReponsesNonLues(clientId);

        if (nouvelles.isEmpty()) {
            showModernNotification("Notifications", "Aucune nouvelle réponse", "info");
            return;
        }

        // Créer une fenêtre de notifications moderne
        showNotificationCenter(nouvelles);
    }
    // Supprimez la méthode openReclamationDetails(int reclamationId) et gardez seulement celle-ci
    public void openReclamationDetails(Reponse reponse) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ReclamationDetails.fxml"));
            Parent root = loader.load();

            // Récupérer le contrôleur
            ReclamationDetailsController controller = loader.getController();

            // Passer la réponse complète
            controller.setReponseDetails(reponse);

            // Afficher la fenêtre
            Stage stage = new Stage();
            stage.setTitle("Détails de la réponse - Réclamation #" + reponse.getIdReclamation());
            stage.setScene(new Scene(root));
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    private void showNotificationCenter(List<Reponse> notifications) {
        // Créer le conteneur principal
        VBox notificationContainer = new VBox(10);
        notificationContainer.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 15;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 20, 0, 0, 5);" +
                        "-fx-padding: 15;"
        );
        notificationContainer.setPrefWidth(350);
        notificationContainer.setMaxHeight(500);

        // En-tête
        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-padding: 0 0 10 0; -fx-border-color: transparent transparent #e0e0e0 transparent;");

        Label titleLabel = new Label("Notifications");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #333;");

        Label countLabel = new Label("(" + notifications.size() + " nouvelle(s))");
        countLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #ff6b6b;");

        Button markAllReadBtn = new Button("Tout marquer comme lu");
        markAllReadBtn.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-text-fill: #3498db;" +
                        "-fx-font-size: 12px;" +
                        "-fx-cursor: hand;"
        );
        markAllReadBtn.setOnAction(e -> markAllAsRead(notifications, notificationContainer));

        HBox.setHgrow(markAllReadBtn, Priority.ALWAYS);
        markAllReadBtn.setAlignment(Pos.CENTER_RIGHT);

        header.getChildren().addAll(titleLabel, countLabel, markAllReadBtn);
        notificationContainer.getChildren().add(header);

        // Liste des notifications
        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setStyle(
                "-fx-background-color: transparent;" +
                        "-fx-border-color: transparent;"
        );
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(350);

        VBox notificationsList = new VBox(10);
        notificationsList.setStyle("-fx-padding: 5;");

        for (Reponse reponse : notifications) {
            VBox notificationCard = createNotificationCard(reponse);
            notificationsList.getChildren().add(notificationCard);
        }

        scrollPane.setContent(notificationsList);
        notificationContainer.getChildren().add(scrollPane);

        // Créer la fenêtre popup
        Popup popup = new Popup();
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);
        popup.getContent().add(notificationContainer);

        // Positionner sous l'icône de notification
        Platform.runLater(() -> {
            Bounds bounds = imgNotification.localToScreen(imgNotification.getBoundsInLocal());
            if (bounds != null) {
                popup.show(imgNotification.getScene().getWindow(),
                        bounds.getMaxX() - 360,
                        bounds.getMaxY() + 5);
            } else {
                popup.show(imgNotification.getScene().getWindow());
            }
        });
    }

    private VBox createNotificationCard(Reponse reponse) {
        VBox card = new VBox(8);
        card.setStyle(
                "-fx-background-color: #f8f9fa;" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 12;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 5, 0, 0, 2);" +
                        "-fx-border-color: #e9ecef;" +
                        "-fx-border-radius: 10;"
        );

        // Effet hover
        card.setOnMouseEntered(e ->
                card.setStyle(card.getStyle() + "-fx-background-color: #f1f3f5;"));
        card.setOnMouseExited(e ->
                card.setStyle(card.getStyle().replace("-fx-background-color: #f1f3f5;", "-fx-background-color: #f8f9fa;")));

        // En-tête de la carte
        HBox headerRow = new HBox(10);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        // Icône de notification
        Label iconLabel = new Label("📬");
        iconLabel.setStyle("-fx-font-size: 20px;");

        // Titre
        Label titleLabel = new Label("Réclamation #" + reponse.getIdReclamation());
        titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #333;");

        // Badge "Nouveau"
        Label newBadge = new Label("NOUVEAU");
        newBadge.setStyle(
                "-fx-background-color: #ff4757;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 10px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 3 8;" +
                        "-fx-background-radius: 12;"
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Date
        Label dateLabel = new Label(formatDate(reponse));
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #999;");

        headerRow.getChildren().addAll(iconLabel, titleLabel, newBadge, spacer, dateLabel);

        // Contenu
        Label contentLabel = new Label(reponse.getContenu());
        contentLabel.setWrapText(true);
        contentLabel.setStyle(
                "-fx-font-size: 13px;" +
                        "-fx-text-fill: #555;" +
                        "-fx-padding: 5 0 5 0;"
        );
        contentLabel.setMaxWidth(280);

        // Boutons d'action
        HBox actionsRow = new HBox(10);
        actionsRow.setAlignment(Pos.CENTER_RIGHT);

        Button viewBtn = createActionButton("Voir détails", "#3498db");
        Button markReadBtn = createActionButton("Marquer comme lu", "#2ecc71");

        // CORRECTION ICI : Appeler openReclamationDetails avec l'objet Reponse
        viewBtn.setOnAction(e -> {
            openReclamationDetails(reponse);  // Passer l'objet reponse directement
            markNotificationAsRead(reponse, card);
        });

        markReadBtn.setOnAction(e -> markNotificationAsRead(reponse, card));

        actionsRow.getChildren().addAll(viewBtn, markReadBtn);

        card.getChildren().addAll(headerRow, contentLabel, actionsRow);

        return card;
    }


    private Button createActionButton(String text, String color) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: " + color + ";" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 11px;" +
                        "-fx-padding: 5 10;" +
                        "-fx-background-radius: 5;" +
                        "-fx-cursor: hand;"
        );

        // Effet hover
        button.setOnMouseEntered(e ->
                button.setStyle(button.getStyle() + "-fx-opacity: 0.8;"));
        button.setOnMouseExited(e ->
                button.setStyle(button.getStyle().replace("-fx-opacity: 0.8;", "")));

        return button;
    }

    private void markNotificationAsRead(Reponse reponse, VBox card) {
        reponseService.marquerCommeLue(reponse.getId());

        // Animation de disparition
        FadeTransition fade = new FadeTransition(Duration.millis(300), card);
        fade.setFromValue(1.0);
        fade.setToValue(0.0);
        fade.setOnFinished(e -> {
            VBox parent = (VBox) card.getParent();
            if (parent != null) {
                parent.getChildren().remove(card);

                // Mettre à jour le badge
                actualiserBadgeNotification();

                // Vérifier si c'est la dernière notification
                if (parent.getChildren().isEmpty()) {
                    // Fermer la popup si elle existe
                    try {
                        Popup popup = (Popup) parent.getScene().getWindow();
                        if (popup != null) {
                            popup.hide();
                        }
                    } catch (Exception ex) {
                        // Ignorer, la popup est peut-être déjà fermée
                    }
                }
            }

            showModernNotification("Succès", "Notification marquée comme lue", "success");
        });
        fade.play();
    }

    private void markAllAsRead(List<Reponse> notifications, VBox container) {
        for (Reponse r : notifications) {
            reponseService.marquerCommeLue(r.getId());
        }

        // Animation de fade out pour toutes les notifications
        VBox notificationsList = (VBox) ((ScrollPane) container.getChildren().get(1)).getContent();

        ParallelTransition parallelTransition = new ParallelTransition();

        for (Node card : notificationsList.getChildren()) {
            FadeTransition fade = new FadeTransition(Duration.millis(200), card);
            fade.setToValue(0);
            parallelTransition.getChildren().add(fade);
        }

        parallelTransition.setOnFinished(e -> {
            notificationsList.getChildren().clear();
            actualiserBadgeNotification();

            Popup popup = (Popup) container.getScene().getWindow();
            if (popup != null) {
                popup.hide();
            }

            showModernNotification("Succès", "Toutes les notifications ont été marquées comme lues", "success");
        });

        parallelTransition.play();
    }

    private void showModernNotification(String title, String message, String type) {
        // Créer une notification toast moderne
        VBox toast = new VBox(10);
        toast.setStyle(
                "-fx-background-color: " + getNotificationColor(type) + ";" +
                        "-fx-background-radius: 10;" +
                        "-fx-padding: 15 25;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 15, 0, 0, 3);"
        );

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label messageLabel = new Label(message);
        messageLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: white;");
        messageLabel.setWrapText(true);

        toast.getChildren().addAll(titleLabel, messageLabel);

        // Positionner en bas à droite
        Popup popup = new Popup();
        popup.getContent().add(toast);

        Scene scene = imgNotification.getScene();
        if (scene != null) {
            popup.show(scene.getWindow(),
                    scene.getWidth() - 320,
                    scene.getHeight() - 150);
        }

        // Disparaître après 3 secondes
        PauseTransition delay = new PauseTransition(Duration.seconds(3));
        delay.setOnFinished(e -> {
            FadeTransition fade = new FadeTransition(Duration.millis(500), toast);
            fade.setFromValue(1);
            fade.setToValue(0);
            fade.setOnFinished(evt -> popup.hide());
            fade.play();
        });
        delay.play();
    }

    private String getNotificationColor(String type) {
        switch(type) {
            case "success": return "#2ecc71";
            case "error": return "#e74c3c";
            case "warning": return "#f39c12";
            default: return "#3498db"; // info
        }
    }

    private String formatDate(Reponse reponse) {
        try {
            // Si dateReponse est de type LocalDateTime
            if (reponse.getDateReponse() != null) {
                return reponse.getDateReponse().toString(); // Simple toString
            }
            return "Date non disponible";
        } catch (Exception e) {
            return "Date inconnue";
        }
    }


    @FXML private Label lblReclamationId;

    @FXML
    private void handleFermer() {
        // Récupérer la fenêtre actuelle et la fermer
        Stage stage = (Stage) lblReclamationId.getScene().getWindow();
        stage.close();
    }
    // ================= CONTROLE =================
    private boolean controleSaisie() {
        String sujet = sujetTF.getText().trim();
        String desc = descriptionTA.getText().trim();

        if (sujet.isEmpty() || desc.isEmpty()) {
            showAlert(Alert.AlertType.WARNING,
                    "Champs manquants",
                    "Tous les champs sont obligatoires.");
            return false;
        }

        if (sujet.length() < 3 || sujet.length() > 50) {
            showAlert(Alert.AlertType.WARNING,
                    "Taille invalide",
                    "Le sujet doit contenir entre 3 et 50 caractères.");
            return false;
        }

        if (desc.length() < 10 || desc.length() > 500) {
            showAlert(Alert.AlertType.WARNING,
                    "Taille invalide",
                    "La description doit contenir entre 10 et 500 caractères.");
            return false;
        }

        return true;
    }


    // ================= ALERT =================
    private void showAlert(Alert.AlertType type,
                           String title,
                           String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
    public void setClientId(int clientId) {
        this.clientId = clientId;
        if (idUserTF != null) {
            idUserTF.setText(String.valueOf(clientId));
            idUserTF.setEditable(false);
        }
        // Recharger les réclamations pour ce client
        afficherMesReclamations();
        actualiserBadgeNotification();
    }

    // =================== RECHERCHE ===================

    @FXML private TextField rechercheField;
    @FXML
    private void rechercherReclamation() {
        String motCle = rechercheField.getText().toLowerCase().trim();
        List<Reclamation> toutesReclamations = rs.getReclamationsByClient(clientId);

        if (motCle.isEmpty()) {
            // Si la recherche est vide, afficher toutes les réclamations
            afficherMesReclamations();
            return;
        }

        // Filtrer les réclamations
        List<Reclamation> reclamationsFiltrees = toutesReclamations.stream()
                .filter(r ->
                        (r.getSujet() != null && r.getSujet().toLowerCase().contains(motCle)) ||
                                (r.getDescription() != null && r.getDescription().toLowerCase().contains(motCle)) ||
                                (r.getStatut() != null && r.getStatut().toLowerCase().contains(motCle))
                )
                .collect(Collectors.toList());

        // Afficher les résultats
        vboxReclamations.getChildren().clear();

        if (reclamationsFiltrees.isEmpty()) {
            VBox emptyBox = new VBox(10);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setStyle("-fx-padding: 40;");
            Label emptyIcon = new Label("🔍");
            emptyIcon.setStyle("-fx-font-size: 48px;");
            Label emptyText = new Label("Aucune réclamation trouvée pour \"" + motCle + "\"");
            emptyText.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8;");
            emptyBox.getChildren().addAll(emptyIcon, emptyText);
            vboxReclamations.getChildren().add(emptyBox);
        } else {
            for (Reclamation r : reclamationsFiltrees) {
                VBox card = createReclamationCard(r);
                vboxReclamations.getChildren().add(card);
            }
        }

        System.out.println("🔍 Recherche: " + motCle + " → " + reclamationsFiltrees.size() + " résultat(s)");
    }


    @FXML
    private void deconnexion() {
        try {
            // Nettoyer les ressources vocales
            cleanup();

            // Retourner à l'écran de connexion
            Parent root = FXMLLoader.load(getClass().getResource("/views/auth/login.fxml"));
            Stage stage = (Stage) btnVoice.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de se déconnecter");
        }
    }


}
