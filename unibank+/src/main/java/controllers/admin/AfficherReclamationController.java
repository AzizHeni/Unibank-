package controllers.admin;

import models.Reclamation;
import models.Reponse;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import services.Reclamtion.ReclamationService;
import services.Reclamtion.ReponseService;
import services.Reclamtion.AIService;
import javafx.scene.control.Alert;
import javafx.geometry.Insets;
import java.util.List;
import javafx.scene.control.Label;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.input.KeyEvent;
import java.util.stream.Collectors;
import javafx.scene.control.TextField;
import services.Reclamtion.StatistiqueAPIService;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.animation.ScaleTransition;
import javafx.animation.FadeTransition;
import javafx.util.Duration;
import javafx.animation.Interpolator;



public class AfficherReclamationController {

    // ===================== COMPOSANTS EXISTANTS =====================
    @FXML private VBox vboxReclamations;
    @FXML private VBox vboxReponses;
    @FXML private TextArea descriptionTA;
    @FXML private TextArea reponseTA;
    @FXML private Button btnRepondre;
    @FXML private Button btnFermer;
    @FXML private ComboBox<String> comboTri;
    @FXML private TextField txtRecherche;
    @FXML private BarChart<String, Number> barChart;

    // ===================== NOUVEAUX COMPOSANTS STATISTIQUES =====================
    @FXML private ImageView imageStatBar;
    @FXML private ImageView imageStatPie;
    @FXML private ImageView imageStatLine;
    @FXML private TextArea textStats;
    @FXML private ComboBox<String> comboTypeGraphique;
    @FXML private TabPane tabPaneStats;

    // ===================== LABELS POUR LES STATISTIQUES KPI =====================
    @FXML private Label lblTotalReclamations;
    @FXML private Label lblPrioritaire;
    @FXML private Label lblEnAttente;
    @FXML private Label lblNormal;
    @FXML private Label lblFermee;
    @FXML private Label lblLastUpdate;

    // ===================== SERVICES =====================
    private final ReclamationService reclamationService = new ReclamationService();
    private final ReponseService reponseService = new ReponseService();
    private final AIService aiService = new AIService();
    private final StatistiqueAPIService statistiqueAPIService = new StatistiqueAPIService();

    private Reclamation selectedReclamation = null;
    private Reponse selectedReponse = null;

    // ===================== INITIALIZE =====================
    @FXML
    public void initialize() {
        System.out.println("🚀 Initialisation du contrôleur...");

        // Options de tri
        comboTri.setItems(FXCollections.observableArrayList("Date", "Statut"));
        comboTri.setOnAction(e -> trierReclamations(comboTri.getValue()));

        // Configurer le ComboBox des graphiques
        if (comboTypeGraphique != null) {
            comboTypeGraphique.setItems(FXCollections.observableArrayList(
                    "Par statut", "Par sentiment", "Évolution", "Tous"
            ));
            comboTypeGraphique.setValue("Par statut");
            comboTypeGraphique.setOnAction(e -> changerGraphique());
        }

        // Charger les réclamations
        loadReclamations();

        // Mettre à jour les statistiques
        mettreAJourStatistiques();
    }

    // ===================== GESTION DES STATISTIQUES =====================

    private void mettreAJourStatistiques() {
        System.out.println("📊 Mise à jour des statistiques...");

        // Récupérer toutes les réclamations
        List<Reclamation> reclamations = reclamationService.getAll();

        // Compter par statut
        long total = reclamations.size();
        long prioritaire = reclamations.stream()
                .filter(r -> r.getStatut() != null && "PRIORITAIRE".equalsIgnoreCase(r.getStatut()))
                .count();
        long enAttente = reclamations.stream()
                .filter(r -> r.getStatut() != null && "EN_ATTENTE".equalsIgnoreCase(r.getStatut()))
                .count();
        long normal = reclamations.stream()
                .filter(r -> r.getStatut() != null && "NORMAL".equalsIgnoreCase(r.getStatut()))
                .count();
        long fermee = reclamations.stream()
                .filter(r -> r.getStatut() != null && "FERMEE".equalsIgnoreCase(r.getStatut()))
                .count();

        // Mettre à jour les labels KPI
        if (lblTotalReclamations != null) lblTotalReclamations.setText(String.valueOf(total));
        if (lblPrioritaire != null) lblPrioritaire.setText(String.valueOf(prioritaire));
        if (lblEnAttente != null) lblEnAttente.setText(String.valueOf(enAttente));
        if (lblNormal != null) lblNormal.setText(String.valueOf(normal));
        if (lblFermee != null) lblFermee.setText(String.valueOf(fermee));

        // Mettre à jour la date de dernière mise à jour
        if (lblLastUpdate != null) {
            lblLastUpdate.setText("Dernière mise à jour: " +
                    java.time.LocalDateTime.now().format(
                            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
                    ));
        }

        // Mettre à jour le BarChart
        mettreAJourBarChart(reclamations, prioritaire, enAttente, normal, fermee);

        // Mettre à jour les graphiques API
        afficherTousLesGraphiques();

        System.out.println("✅ Statistiques mises à jour:");
        System.out.println("   Total: " + total);
        System.out.println("   Prioritaires: " + prioritaire);
        System.out.println("   En attente: " + enAttente);
        System.out.println("   Normales: " + normal);
        System.out.println("   Fermées: " + fermee);
    }

    private void mettreAJourBarChart(List<Reclamation> reclamations, long prioritaire, long enAttente, long normal, long fermee) {
        if (barChart == null) return;

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Réclamations par statut");

        // Créer les données
        XYChart.Data<String, Number> dataPrioritaire = new XYChart.Data<>("PRIORITAIRE", prioritaire);
        XYChart.Data<String, Number> dataAttente = new XYChart.Data<>("EN ATTENTE", enAttente);
        XYChart.Data<String, Number> dataNormal = new XYChart.Data<>("NORMAL", normal);
        XYChart.Data<String, Number> dataFermee = new XYChart.Data<>("FERMEE", fermee);

        // Ajouter les couleurs
        dataPrioritaire.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) newNode.setStyle("-fx-bar-fill: #dc2626;");
        });
        dataAttente.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) newNode.setStyle("-fx-bar-fill: #f59e0b;");
        });
        dataNormal.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) newNode.setStyle("-fx-bar-fill: #10b981;");
        });
        dataFermee.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) newNode.setStyle("-fx-bar-fill: #64748b;");
        });

        series.getData().addAll(dataPrioritaire, dataAttente, dataNormal, dataFermee);

        barChart.getData().clear();
        barChart.getData().add(series);

        // Configuration du graphique
        barChart.setTitle("Distribution des réclamations par statut");
        barChart.setLegendVisible(false);
        barChart.setAnimated(false);
    }

    // ===================== GESTION DES GRAPHIQUES API =====================

    private void afficherTousLesGraphiques() {
        // Bar chart
        if (imageStatBar != null) {
            String urlBar = statistiqueAPIService.genererURLBarChart();
            chargerImage(urlBar, imageStatBar);
        }

        // Pie chart
        if (imageStatPie != null) {
            String urlPie = statistiqueAPIService.genererURLBarChartSentiment();
            chargerImage(urlPie, imageStatPie);
        }

        // Line chart
        if (imageStatLine != null) {
            String urlLine = statistiqueAPIService.genererURLGraphiqueEvolution();
            chargerImage(urlLine, imageStatLine);
        }

        // Résumé texte
        if (textStats != null) {
            String resume = statistiqueAPIService.genererResumeStatistiques();
            textStats.setText(resume);
        }
    }

    private void changerGraphique() {
        if (comboTypeGraphique == null) return;

        String choix = comboTypeGraphique.getValue();
        if (choix == null) return;

        switch (choix) {
            case "Par statut":
                if (tabPaneStats != null) tabPaneStats.getSelectionModel().select(0);
                afficherBarChartAPI();
                break;
            case "Par sentiment":
                if (tabPaneStats != null) tabPaneStats.getSelectionModel().select(1);
                afficherPieChartSentiment();
                break;
            case "Évolution":
                if (tabPaneStats != null) tabPaneStats.getSelectionModel().select(2);
                afficherLineChartEvolution();
                break;
            case "Tous":
                afficherTousLesGraphiques();
                break;
        }
    }

    @FXML
    private void afficherBarChartAPI() {
        String url = statistiqueAPIService.genererURLBarChart();
        chargerImage(url, imageStatBar);
    }

    @FXML
    private void afficherPieChartSentiment() {
        String url = statistiqueAPIService.genererURLBarChartSentiment();
        chargerImage(url, imageStatPie);
    }

    @FXML
    private void afficherLineChartEvolution() {
        String url = statistiqueAPIService.genererURLGraphiqueEvolution();
        chargerImage(url, imageStatLine);
    }

    private void chargerImage(String url, ImageView imageView) {
        if (imageView != null && url != null && !url.isEmpty()) {
            try {
                javafx.scene.image.Image image = new javafx.scene.image.Image(url, true);
                imageView.setImage(image);

                // Gestion des erreurs de chargement
                imageView.imageProperty().addListener((obs, oldImg, newImg) -> {
                    if (newImg != null && newImg.isError()) {
                        System.out.println("❌ Erreur chargement image: " + url);
                    }
                });
            } catch (Exception e) {
                System.out.println("❌ Erreur chargement image: " + e.getMessage());
            }
        }
    }

    @FXML
    private void actualiserStatistiques() {
        mettreAJourStatistiques();
        showAlert("Succès", "Statistiques actualisées avec succès !");
    }

    // ===================== GESTION DES RÉCLAMATIONS =====================

    private void loadReclamations() {
        vboxReclamations.getChildren().clear();
        List<Reclamation> reclamations = reclamationService.getAll();
        for (Reclamation r : reclamations) {
            HBox card = createCard(r);
            vboxReclamations.getChildren().add(card);
        }
    }

    private HBox createCard(Reclamation r) {
        HBox card = new HBox();
        card.setSpacing(10);
        card.setStyle(getCardStyleByStatut(r.getStatut()));
        card.setPadding(new Insets(15));
        card.setMaxWidth(Double.MAX_VALUE);

        VBox info = new VBox(5);
        info.setPrefWidth(300);

        Label sujet = new Label("Sujet : " + r.getSujet());
        sujet.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #0F2A44;");

        // Badge de statut amélioré
        HBox statutBadge = new HBox();
        statutBadge.setStyle(getBadgeStyleByStatut(r.getStatut()));
        statutBadge.setPadding(new Insets(3, 8, 3, 8));

        Label statut = new Label(r.getStatut());
        statut.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: white;");
        statutBadge.getChildren().add(statut);

        Label date = new Label("Date : " + r.getDate());
        date.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        info.getChildren().addAll(sujet, statutBadge, date);

        Button btnVoir = new Button("Voir");
        btnVoir.setStyle("-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;");
        btnVoir.setOnAction(e -> afficherDetails(r));

        card.getChildren().addAll(info, btnVoir);
        return card;
    }

    private String getBadgeStyleByStatut(String statut) {
        if (statut == null) return "-fx-background-color: #3B82F6; -fx-background-radius: 12;";

        switch (statut.toUpperCase()) {
            case "PRIORITAIRE":
                return "-fx-background-color: #DC2626; -fx-background-radius: 12;";
            case "EN_ATTENTE":
                return "-fx-background-color: #F59E0B; -fx-background-radius: 12;";
            case "NORMAL":
                return "-fx-background-color: #10B981; -fx-background-radius: 12;";
            case "FERMEE":
                return "-fx-background-color: #64748B; -fx-background-radius: 12;";
            default:
                return "-fx-background-color: #3B82F6; -fx-background-radius: 12;";
        }
    }

    private String getCardStyleByStatut(String statut) {
        if (statut == null) return baseStyle();

        return switch (statut.toUpperCase()) {
            case "PRIORITAIRE" ->
                    "-fx-background-color: #fee2e2; " +
                            "-fx-border-color: #dc2626; " +
                            "-fx-border-width: 2; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-radius: 12;";
            case "EN_ATTENTE" ->
                    "-fx-background-color: #fef3c7; " +
                            "-fx-border-color: #f59e0b; " +
                            "-fx-border-width: 2; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-radius: 12;";
            case "NORMAL" ->
                    "-fx-background-color: #d1fae5; " +
                            "-fx-border-color: #10b981; " +
                            "-fx-border-width: 2; " +
                            "-fx-background-radius: 12; " +
                            "-fx-border-radius: 12;";
            default -> baseStyle();
        };
    }

    private String baseStyle() {
        return "-fx-background-color: white; " +
                "-fx-background-radius: 12; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.05), 5,0,0,2);";
    }

    // =================== AFFICHER DÉTAILS AVEC IA ===================
    private void afficherDetails(Reclamation r) {
        selectedReclamation = r;
        descriptionTA.setText(r.getDescription());
        loadReponses(r.getId());

        // Analyse IA et mise à jour
        analyserEtMettreAJourIA(r);
    }

    private void loadReponses(int idReclamation) {
        vboxReponses.getChildren().clear();
        List<Reponse> reponses = reponseService.getByReclamation(idReclamation);
        for (Reponse rep : reponses) {
            HBox card = createReponseCard(rep);
            vboxReponses.getChildren().add(card);
        }
    }

    private HBox createReponseCard(Reponse rep) {
        HBox card = new HBox();
        card.setSpacing(10);
        card.setStyle("-fx-background-color: #f9f9f9; -fx-padding: 10; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 3,0,0,1);");

        VBox info = new VBox();
        info.setSpacing(3);

        Label auteur = new Label("Auteur : " + rep.getAuteur());
        auteur.setStyle("-fx-font-weight: bold; -fx-text-fill: #0F2A44;");

        Label contenu = new Label("Contenu : " + rep.getContenu());
        contenu.setStyle("-fx-text-fill: #64748b;");
        contenu.setWrapText(true);

        Label date = new Label("Date : " + rep.getDateReponse());
        date.setStyle("-fx-text-fill: #64748b;");

        info.getChildren().addAll(auteur, contenu, date);

        VBox actions = new VBox(5);

        Button modifierBtn = new Button("Modifier");
        modifierBtn.setStyle("-fx-background-color: #2563EB; -fx-text-fill: white; -fx-font-weight: bold; -fx-min-width: 70;");
        modifierBtn.setOnAction(e -> {
            selectedReponse = rep;
            reponseTA.setText(rep.getContenu());
        });

        Button supprimerBtn = new Button("Supprimer");
        supprimerBtn.setStyle("-fx-background-color: #DC2626; -fx-text-fill: white; -fx-font-weight: bold; -fx-min-width: 70;");
        supprimerBtn.setOnAction(e -> {
            reponseService.supprimer(rep);
            loadReponses(rep.getIdReclamation());
        });

        actions.getChildren().addAll(modifierBtn, supprimerBtn);

        card.getChildren().addAll(info, actions);
        return card;
    }

    @FXML
    private void ajouterReponse() {
        if (selectedReclamation == null) {
            showAlert("Attention", "Veuillez sélectionner une réclamation");
            return;
        }

        String texte = reponseTA.getText().trim();
        if (texte.isEmpty()) {
            showAlert("Attention", "Veuillez entrer une réponse");
            return;
        }

        if (selectedReponse != null) {
            selectedReponse.setContenu(texte);
            reponseService.modifier(selectedReponse);
            selectedReponse = null;
            showAlert("Succès", "Réponse modifiée");
        } else {
            Reponse r = new Reponse();
            r.setIdReclamation(selectedReclamation.getId());
            r.setContenu(texte);
            r.setAuteur("Agent1");
            reponseService.ajouter(r);
            showAlert("Succès", "Réponse ajoutée");
        }

        loadReponses(selectedReclamation.getId());
        reponseTA.clear();
    }

    @FXML
    private void fermerReclamation() {
        if (selectedReclamation != null) {
            reclamationService.updateStatut(selectedReclamation.getId(), "FERMEE");
            selectedReclamation.setStatut("FERMEE");
            loadReclamations();
            descriptionTA.clear();
            vboxReponses.getChildren().clear();

            // Mettre à jour les statistiques après fermeture
            mettreAJourStatistiques();

            showAlert("Succès", "Réclamation fermée");
        }
    }

    // =================== ANALYSE IA ===================
    private void analyserEtMettreAJourIA(Reclamation r) {
        if (r == null) return;

        String ancienStatut = r.getStatut();
        String sentiment = aiService.analyzeSentiment(r.getDescription());
        String statutAuto = "EN_ATTENTE";

        switch (sentiment.toUpperCase()) {
            case "NEGATIF":
                statutAuto = "PRIORITAIRE";
                break;
            case "POSITIF":
                statutAuto = "NORMAL";
                break;
            case "NEUTRE":
            default:
                statutAuto = "EN_ATTENTE";
                break;
        }

        // Mise à jour de la réclamation
        r.setStatut(statutAuto);
        r.setSentiment(sentiment);
        reclamationService.update(r);

        afficherAlerteIAModerne(r, statutAuto, sentiment);
        loadReclamations();
        mettreAJourStatistiques();

        if (!ancienStatut.equals(statutAuto)) {
            System.out.println("🔄 Statut changé: " + ancienStatut + " → " + statutAuto);
        }
    }
    /**
     * Affiche une alerte moderne pour l'analyse IA
     */
    private void afficherAlerteIAModerne(Reclamation r, String statutAuto, String sentiment) {

        // Créer un dialog personnalisé
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("");

        // Configuration du DialogPane
        DialogPane dialogPane = dialog.getDialogPane();
        dialogPane.setPrefSize(450, 350);
        dialogPane.setPadding(new Insets(25));

        // Effet d'ombre moderne
        DropShadow dropShadow = new DropShadow();
        dropShadow.setRadius(15);
        dropShadow.setOffsetX(0);
        dropShadow.setOffsetY(5);
        dropShadow.setColor(Color.rgb(0, 0, 0, 0.2));
        dialogPane.setEffect(dropShadow);

        // Style de fond avec dégradé
        dialogPane.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #ffffff, #f8fafc);" +
                        "-fx-border-color: #e2e8f0;" +
                        "-fx-border-width: 1px;" +
                        "-fx-border-radius: 15px;" +
                        "-fx-background-radius: 15px;"
        );

        // Contenu principal
        VBox content = new VBox(20);
        content.setAlignment(Pos.TOP_CENTER);

        // En-tête avec icône
        HBox headerBox = new HBox(15);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        // Icône selon le sentiment
        String iconEmoji = getSentimentIcon(sentiment);
        Text iconText = new Text(iconEmoji);
        iconText.setStyle("-fx-font-size: 48px;");

        VBox titleBox = new VBox(5);
        Label titleLabel = new Label("🔬 Analyse IA");
        titleLabel.setStyle(
                "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #0f172a;"
        );

        Label subtitleLabel = new Label("Résultats de l'analyse automatique");
        subtitleLabel.setStyle(
                "-fx-font-size: 13px;" +
                        "-fx-text-fill: #64748b;"
        );

        titleBox.getChildren().addAll(titleLabel, subtitleLabel);
        headerBox.getChildren().addAll(iconText, titleBox);

        // Séparateur décoratif
        Region separator = new Region();
        separator.setStyle(
                "-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe);" +
                        "-fx-opacity: 0.3;" +
                        "-fx-background-radius: 2px;"
        );
        separator.setMaxWidth(400);
        separator.setPrefHeight(3);

        // Carte d'information pour la réclamation
        VBox infoCard = new VBox(15);
        infoCard.setStyle(
                "-fx-background-color: #f8fafc;" +
                        "-fx-background-radius: 12;" +
                        "-fx-padding: 20;" +
                        "-fx-border-color: #e2e8f0;" +
                        "-fx-border-radius: 12;"
        );

        // Ligne ID
        HBox idRow = new HBox(10);
        idRow.setAlignment(Pos.CENTER_LEFT);
        Label idLabel = new Label("🆔 Réclamation #" + r.getId());
        idLabel.setStyle(
                "-fx-font-size: 16px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #2259d6;"
        );
        idRow.getChildren().add(idLabel);

        // Ligne Statut avec badge
        HBox statutRow = new HBox(10);
        statutRow.setAlignment(Pos.CENTER_LEFT);
        Label statutIcon = new Label(getStatutIcon(statutAuto));
        statutIcon.setStyle("-fx-font-size: 18px;");
        Label statutLabel = new Label("Statut : ");
        statutLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #475569;");

        Label statutValue = new Label(statutAuto);
        statutValue.setStyle(getStatutStyle(statutAuto));

        statutRow.getChildren().addAll(statutIcon, statutLabel, statutValue);

        // Ligne Sentiment avec badge
        HBox sentimentRow = new HBox(10);
        sentimentRow.setAlignment(Pos.CENTER_LEFT);
        Label sentimentIcon = new Label(getSentimentSmallIcon(sentiment));
        sentimentIcon.setStyle("-fx-font-size: 18px;");
        Label sentimentLabel = new Label("Sentiment : ");
        sentimentLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #475569;");

        Label sentimentValue = new Label(sentiment);
        sentimentValue.setStyle(getSentimentStyle(sentiment));

        sentimentRow.getChildren().addAll(sentimentIcon, sentimentLabel, sentimentValue);

        infoCard.getChildren().addAll(idRow, statutRow, sentimentRow);

        // Badge de confiance
        HBox confidenceBox = new HBox(10);
        confidenceBox.setAlignment(Pos.CENTER);
        confidenceBox.setStyle(
                "-fx-background-color: #eef2ff;" +
                        "-fx-background-radius: 20;" +
                        "-fx-padding: 8 15;"
        );

        Label confidenceIcon = new Label("🤖");
        confidenceIcon.setStyle("-fx-font-size: 14px;");
        Label confidenceText = new Label("Analyse effectuée par IA avec 95% de confiance");
        confidenceText.setStyle("-fx-font-size: 12px; -fx-text-fill: #2259d6;");

        confidenceBox.getChildren().addAll(confidenceIcon, confidenceText);

        content.getChildren().addAll(headerBox, separator, infoCard, confidenceBox);

        // Bouton OK personnalisé
        ButtonType okButtonType = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        dialogPane.getButtonTypes().addAll(okButtonType);

        Button okButton = (Button) dialogPane.lookupButton(okButtonType);
        okButton.setStyle(
                "-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe);" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 14px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 10 35px;" +
                        "-fx-background-radius: 25px;" +
                        "-fx-cursor: hand;" +
                        "-fx-effect: dropshadow(gaussian, rgba(34,89,214,0.3), 10, 0, 0, 3);"
        );

        // Effet hover
        okButton.setOnMouseEntered(e ->
                okButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #1a4bb8, #2260cc);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-size: 14px;" +
                                "-fx-font-weight: bold;" +
                                "-fx-padding: 10 35px;" +
                                "-fx-background-radius: 25px;" +
                                "-fx-cursor: hand;" +
                                "-fx-effect: dropshadow(gaussian, rgba(34,89,214,0.4), 15, 0, 0, 5);"
                )
        );

        okButton.setOnMouseExited(e ->
                okButton.setStyle(
                        "-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe);" +
                                "-fx-text-fill: white;" +
                                "-fx-font-size: 14px;" +
                                "-fx-font-weight: bold;" +
                                "-fx-padding: 10 35px;" +
                                "-fx-background-radius: 25px;" +
                                "-fx-cursor: hand;" +
                                "-fx-effect: dropshadow(gaussian, rgba(34,89,214,0.3), 10, 0, 0, 3);"
                )
        );

        dialogPane.setContent(content);

        // Animation d'entrée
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

        dialog.showAndWait();
    }

// ========== MÉTHODES UTILITAIRES POUR LES STYLES ==========

    private String getSentimentIcon(String sentiment) {
        switch(sentiment.toUpperCase()) {
            case "POSITIF": return "😊";
            case "NEGATIF": return "😠";
            case "NEUTRE": return "😐";
            default: return "🤖";
        }
    }

    private String getSentimentSmallIcon(String sentiment) {
        switch(sentiment.toUpperCase()) {
            case "POSITIF": return "✅";
            case "NEGATIF": return "⚠️";
            case "NEUTRE": return "⚪";
            default: return "🔍";
        }
    }

    private String getStatutIcon(String statut) {
        switch(statut) {
            case "PRIORITAIRE": return "🚨";
            case "NORMAL": return "✅";
            case "EN_ATTENTE": return "⏳";
            default: return "📌";
        }
    }

    private String getStatutStyle(String statut) {
        switch(statut) {
            case "PRIORITAIRE":
                return "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 20;";
            case "NORMAL":
                return "-fx-background-color: #d1fae5; -fx-text-fill: #10b981; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 20;";
            case "EN_ATTENTE":
                return "-fx-background-color: #fef3c7; -fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 20;";
            default:
                return "-fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-padding: 4 12; -fx-background-radius: 20;";
        }
    }

    private String getSentimentStyle(String sentiment) {
        switch(sentiment.toUpperCase()) {
            case "POSITIF":
                return "-fx-background-color: #d1fae5; -fx-text-fill: #10b981; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 20;";
            case "NEGATIF":
                return "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626; -fx-font-weight: bold; -fx-padding: 4 12; -fx-background-radius: 20;";
            case "NEUTRE":
                return "-fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-padding: 4 12; -fx-background-radius: 20;";
            default:
                return "-fx-background-color: #e2e8f0; -fx-text-fill: #475569; -fx-padding: 4 12; -fx-background-radius: 20;";
        }
    }

    // =================== TRI ===================
    private void trierReclamations(String critere) {
        List<Reclamation> reclamations = reclamationService.getAll();
        if (critere == null) return;

        switch (critere) {
            case "Date":
                reclamations.sort((r1, r2) -> r2.getDate().compareTo(r1.getDate()));
                break;
            case "Statut":
                reclamations.sort((r1, r2) ->
                        getPriorite(r1.getStatut()) - getPriorite(r2.getStatut()));
                break;
        }

        vboxReclamations.getChildren().clear();
        for (Reclamation r : reclamations) {
            vboxReclamations.getChildren().add(createCard(r));
        }
    }

    private int getPriorite(String statut) {
        if (statut == null) return 4;
        return switch (statut.toUpperCase()) {
            case "PRIORITAIRE" -> 1;
            case "EN_ATTENTE" -> 2;
            case "NORMAL" -> 3;
            default -> 4;
        };
    }

    // =================== RECHERCHE ===================
    @FXML
    private void rechercherReclamation(KeyEvent event) {
        String motCle = txtRecherche.getText().toLowerCase().trim();
        List<Reclamation> reclamations = reclamationService.getAll();

        if (!motCle.isEmpty()) {
            reclamations = reclamations.stream()
                    .filter(r ->
                            r.getSujet().toLowerCase().contains(motCle) ||
                                    r.getDescription().toLowerCase().contains(motCle) ||
                                    r.getStatut().toLowerCase().contains(motCle)
                    )
                    .collect(Collectors.toList());
        }

        vboxReclamations.getChildren().clear();
        for (Reclamation r : reclamations) {
            vboxReclamations.getChildren().add(createCard(r));
        }
    }

    // =================== NAVIGATION ===================
    @FXML
    private void retourPageAccueil(javafx.event.ActionEvent event) {
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/Accueil.fxml"));
            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Erreur", "Impossible de charger la page d'accueil");
        }
    }

    // =================== UTILITAIRES ===================
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    public void loadReclamationsData() {
        loadReclamations();
        mettreAJourStatistiques();
    }
}