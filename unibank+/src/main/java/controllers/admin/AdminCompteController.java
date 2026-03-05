package controllers.admin;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Compte;
import models.TransactionBancaire;
import models.TransactionType;
import services.auth.GrokService;
import services.compte.CompteService;
import services.compte.TransactionService;
import utils.FormValidationUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class AdminCompteController {

    @FXML private Label comptesCountLabel;
    @FXML private Label totalComptesLabel;
    @FXML private Label activeComptesLabel;
    @FXML private Label totalSoldeLabel;
    @FXML private VBox comptesCardsContainer;
    @FXML private ComboBox<String> compteTypeFilter;
    @FXML private ComboBox<String> compteStatusFilter;
    @FXML private TextField compteSearchField;

    private CompteService compteService;
    private TransactionService transactionService;
    private List<Compte> allComptes;

    public void initData(CompteService compteService, TransactionService transactionService) {
        this.compteService = compteService;
        this.transactionService = transactionService;
        setupCompteFilters();
    }

    private void setupCompteFilters() {
        if (compteTypeFilter != null) {
            compteTypeFilter.getItems().addAll("Tous", "COURANT", "EPARGNE");
            compteTypeFilter.setValue("Tous");
            compteTypeFilter.setOnAction(e -> filterComptes());
        }
        if (compteStatusFilter != null) {
            compteStatusFilter.getItems().addAll("Tous", "Actif", "Inactif");
            compteStatusFilter.setValue("Tous");
            compteStatusFilter.setOnAction(e -> filterComptes());
        }
        if (compteSearchField != null) {
            compteSearchField.textProperty().addListener((obs, old, val) -> filterComptes());
        }
    }

    public void filterComptes() {
        if (allComptes == null) return;

        List<Compte> filtered = allComptes;

        String typeVal = compteTypeFilter != null ? compteTypeFilter.getValue() : "Tous";
        if (typeVal != null && !"Tous".equals(typeVal)) {
            final String tv = typeVal;
            filtered = filtered.stream()
                    .filter(c -> tv.equals(c.getTypeCompte().name()))
                    .collect(Collectors.toList());
        }

        String statusVal = compteStatusFilter != null ? compteStatusFilter.getValue() : "Tous";
        if ("Actif".equals(statusVal)) {
            filtered = filtered.stream().filter(Compte::isEstActif).collect(Collectors.toList());
        } else if ("Inactif".equals(statusVal)) {
            filtered = filtered.stream().filter(c -> !c.isEstActif()).collect(Collectors.toList());
        }

        if (compteSearchField != null && compteSearchField.getText() != null && !compteSearchField.getText().trim().isEmpty()) {
            String query = compteSearchField.getText().trim().toLowerCase();
            filtered = filtered.stream().filter(c -> {
                if (c.getFullName() != null && c.getFullName().toLowerCase().contains(query)) return true;
                if (c.getEmailClient() != null && c.getEmailClient().toLowerCase().contains(query)) return true;
                if (c.getNumeroCompte() != null && c.getNumeroCompte().toLowerCase().contains(query)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        comptesCardsContainer.getChildren().clear();
        if (filtered.isEmpty()) {
            Label empty = new Label("Aucun compte bancaire");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 14px; -fx-padding: 30;");
            comptesCardsContainer.getChildren().add(empty);
        } else {
            for (Compte c : filtered) {
                comptesCardsContainer.getChildren().add(createCompteCard(c));
            }
        }
    }

    @FXML
    public void refreshComptesData(ActionEvent event) {
        loadComptesData();
    }

    public void loadComptesData() {
        new Thread(() -> {
            try {
                List<Compte> comptes = compteService.getAllComptes();
                int total = compteService.getTotalComptes();
                int actifs = compteService.getActiveComptes();
                double totalSolde = compteService.getTotalSolde();

                Platform.runLater(() -> {
                    comptesCountLabel.setText(comptes.size() + " compte(s)");
                    totalComptesLabel.setText(String.valueOf(total));
                    activeComptesLabel.setText(String.valueOf(actifs));
                    totalSoldeLabel.setText(String.format("%.2f DT", totalSolde));
                    allComptes = comptes;
                    filterComptes();
                });
            } catch (Exception e) {
                Platform.runLater(() -> comptesCountLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    private VBox createCompteCard(Compte c) {
        VBox card = new VBox(10);
        card.setStyle("-fx-background-color: white; -fx-padding: 18; -fx-background-radius: 12; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.04), 8, 0, 0, 2);");

        HBox top = new HBox(12);
        top.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(getInitials(c));
        avatar.setMinSize(40, 40);
        avatar.setMaxSize(40, 40);
        avatar.setAlignment(Pos.CENTER);
        avatar.setStyle("-fx-background-color: #dbeafe; -fx-background-radius: 20; -fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2259d6;");

        VBox nameBox = new VBox(2);
        Label nameLabel = new Label(c.getFullName().trim());
        nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        Label emailLabel = new Label(c.getEmailClient());
        emailLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        nameBox.getChildren().addAll(nameLabel, emailLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label soldeLabel = new Label(String.format("%.2f DT", c.getSolde()));
        soldeLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #2259d6;");

        top.getChildren().addAll(avatar, nameBox, spacer, soldeLabel);

        HBox bottom = new HBox(15);
        bottom.setAlignment(Pos.CENTER_LEFT);

        Label numLabel = new Label("N\u00b0 " + c.getNumeroCompte());
        numLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        String typeName = c.getTypeCompte().name().equals("COURANT") ? "Courant" : "Epargne";
        Label typeLabel = new Label(typeName);
        typeLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: white; -fx-background-color: #2259d6; -fx-padding: 3 10; -fx-background-radius: 10;");

        Label statusLabel = new Label(c.isEstActif() ? "Actif" : "Inactif");
        String statusColor = c.isEstActif() ? "#16a34a" : "#dc2626";
        statusLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: " + statusColor + "; -fx-font-weight: 600;");

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRENCH);
        Label dateLabel = new Label("Ouvert le " + c.getDateCreation().format(fmt));
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");

        Region spacer2 = new Region();
        HBox.setHgrow(spacer2, Priority.ALWAYS);

        Button toggleBtn = new Button(c.isEstActif() ? "Desactiver" : "Activer");
        String btnColor = c.isEstActif() ? "#dc2626" : "#16a34a";
        toggleBtn.setStyle("-fx-background-color: " + btnColor + "; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        toggleBtn.setOnAction(e -> handleToggle(c));

        Button depositBtn = new Button("+ Depot");
        depositBtn.setStyle("-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        depositBtn.setOnAction(e -> handleDeposit(c));

        Button statsBtn = new Button("📊 Stats");
        statsBtn.setStyle("-fx-background-color: #7c3aed; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        statsBtn.setOnAction(e -> showStatsPopup(c));

        Button rapportBtn = new Button("🤖 Rapport IA");
        rapportBtn.setStyle("-fx-background-color: #0891b2; -fx-text-fill: white; -fx-font-size: 11px; -fx-padding: 6 14; -fx-background-radius: 6; -fx-cursor: hand;");
        rapportBtn.setOnAction(e -> showRapportPopup(c));

        bottom.getChildren().addAll(numLabel, typeLabel, statusLabel, dateLabel, spacer2, statsBtn, rapportBtn, depositBtn, toggleBtn);

        card.getChildren().addAll(top, bottom);
        return card;
    }

    private void handleToggle(Compte c) {
        new Thread(() -> {
            try {
                compteService.toggleActive(c.getIdCompte());
                Platform.runLater(this::loadComptesData);
            } catch (Exception e) {
                Platform.runLater(() -> comptesCountLabel.setText("Erreur"));
            }
        }).start();
    }

    private void handleDeposit(Compte c) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(420);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #2259d6, #2c83fe); -fx-padding: 28 30; -fx-background-radius: 16 16 0 0;");

        Label iconLabel = new Label("💰");
        iconLabel.setStyle("-fx-font-size: 36px;");

        Label titleLabel = new Label("Effectuer un Depot");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label subtitleLabel = new Label(c.getFullName().trim());
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: rgba(255,255,255,0.85);");

        header.getChildren().addAll(iconLabel, titleLabel, subtitleLabel);

        VBox infoBox = new VBox(8);
        infoBox.setStyle("-fx-padding: 16 30; -fx-background-color: #f0f9ff;");

        HBox accountRow = new HBox(10);
        accountRow.setAlignment(Pos.CENTER_LEFT);
        Label accountIcon = new Label("🏦");
        accountIcon.setStyle("-fx-font-size: 14px;");
        Label accountInfo = new Label("Compte: " + c.getNumeroCompte());
        accountInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #1e293b; -fx-font-weight: 500;");
        accountRow.getChildren().addAll(accountIcon, accountInfo);

        HBox soldeRow = new HBox(10);
        soldeRow.setAlignment(Pos.CENTER_LEFT);
        Label soldeIcon = new Label("📊");
        soldeIcon.setStyle("-fx-font-size: 14px;");
        Label soldeInfo = new Label("Solde actuel: " + String.format("%.2f DT", c.getSolde()));
        soldeInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #16a34a; -fx-font-weight: 600;");
        soldeRow.getChildren().addAll(soldeIcon, soldeInfo);

        infoBox.getChildren().addAll(accountRow, soldeRow);

        VBox formBox = new VBox(16);
        formBox.setStyle("-fx-padding: 24 30;");

        VBox montantBox = new VBox(8);
        Label montantTitle = new Label("Montant du depot (DT)");
        montantTitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #374151; -fx-font-weight: 600;");

        TextField montantInput = new TextField();
        montantInput.setPromptText("Saisir le montant...");
        montantInput.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 14 16; -fx-font-size: 16px; -fx-font-weight: 500;");
        montantInput.setPrefHeight(48);

        FormValidationUtils.addMontantLiveValidation(montantInput);

        montantBox.getChildren().addAll(montantTitle, montantInput);

        VBox descBox = new VBox(8);
        Label descTitle = new Label("Description (optionnel)");
        descTitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #374151; -fx-font-weight: 600;");

        TextField descInput = new TextField("Depot administratif");
        descInput.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 12 16; -fx-font-size: 13px;");

        descBox.getChildren().addAll(descTitle, descInput);

        VBox feedbackBox = new VBox();
        feedbackBox.setAlignment(Pos.CENTER);

        formBox.getChildren().addAll(montantBox, descBox, feedbackBox);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding: 0 30 24 30;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button confirmBtn = new Button("Confirmer le depot");
        confirmBtn.setStyle("-fx-background-color: linear-gradient(to right, #16a34a, #22c55e); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");

        confirmBtn.setOnAction(e -> {
            if (!FormValidationUtils.validateMontant(montantInput, montantInput.getText())) {
                return;
            }

            double montant = Double.parseDouble(montantInput.getText().trim());
            String desc = descInput.getText().trim().isEmpty() ? "Depot administratif" : descInput.getText().trim();
            confirmBtn.setDisable(true);
            cancelBtn.setDisable(true);

            new Thread(() -> {
                try {
                    transactionService.effectuerDepot(c.getIdCompte(), montant, desc);
                    Platform.runLater(() -> {
                        FormValidationUtils.showInlineSuccess(feedbackBox, "Depot de " + String.format("%.2f DT", montant) + " effectue!");
                        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1.5));
                        pause.setOnFinished(ev -> {
                            dialog.close();
                            loadComptesData();
                        });
                        pause.play();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        FormValidationUtils.showInlineError(feedbackBox, "Erreur: " + ex.getMessage());
                        confirmBtn.setDisable(false);
                        cancelBtn.setDisable(false);
                    });
                }
            }).start();
        });

        buttons.getChildren().addAll(cancelBtn, confirmBtn);

        modal.getChildren().addAll(header, infoBox, formBox, buttons);

        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) dialog.close();
        });

        Scene scene = new Scene(overlay, 500, 520);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        Platform.runLater(() -> montantInput.requestFocus());

        dialog.showAndWait();
    }

    // ==================== STATISTICS POPUP ====================
    private void showStatsPopup(Compte c) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(480);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        // Header
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #7c3aed, #a855f7); -fx-padding: 24 30; -fx-background-radius: 16 16 0 0;");
        Label icon = new Label("📊");
        icon.setStyle("-fx-font-size: 32px;");
        Label title = new Label("Statistiques des Transactions");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitle = new Label(c.getFullName().trim() + " — " + c.getNumeroCompte());
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, title, subtitle);

        VBox contentBox = new VBox(20);
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setStyle("-fx-padding: 30;");
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(40, 40);
        Label loadingLabel = new Label("Chargement des statistiques...");
        loadingLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        contentBox.getChildren().addAll(spinner, loadingLabel);

        // Buttons
        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding: 0 30 24 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        buttons.getChildren().add(closeBtn);

        modal.getChildren().addAll(header, contentBox, buttons);
        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        Scene scene = new Scene(overlay, 540, 550);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        new Thread(() -> {
            try {
                int depotCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.DEPOT);
                int retraitCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.RETRAIT);
                int virementCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.VIREMENT);
                double depotTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.DEPOT);
                double retraitTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.RETRAIT);
                double virementTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.VIREMENT);
                int totalCount = depotCount + retraitCount + virementCount;

                Platform.runLater(() -> {
                    contentBox.getChildren().clear();

                    if (totalCount == 0) {
                        Label noData = new Label("Aucune transaction trouvée pour ce compte.");
                        noData.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 14px;");
                        contentBox.getChildren().add(noData);
                        return;
                    }

                    double depotPct = (totalCount > 0) ? (depotCount * 100.0 / totalCount) : 0;
                    double retraitPct = (totalCount > 0) ? (retraitCount * 100.0 / totalCount) : 0;
                    double virementPct = (totalCount > 0) ? (virementCount * 100.0 / totalCount) : 0;

                    // Pie chart
                    StackPane chartPane = new StackPane();
                    chartPane.setPrefSize(180, 180);
                    chartPane.setMaxSize(180, 180);

                    double startAngle = 0;
                    if (depotPct > 0) {
                        Arc depotArc = createArc(startAngle, depotPct * 3.6, "#16a34a");
                        chartPane.getChildren().add(depotArc);
                        startAngle += depotPct * 3.6;
                    }
                    if (retraitPct > 0) {
                        Arc retraitArc = createArc(startAngle, retraitPct * 3.6, "#dc2626");
                        chartPane.getChildren().add(retraitArc);
                        startAngle += retraitPct * 3.6;
                    }
                    if (virementPct > 0) {
                        Arc virementArc = createArc(startAngle, virementPct * 3.6, "#2259d6");
                        chartPane.getChildren().add(virementArc);
                    }

                    // Center circle for donut look
                    javafx.scene.shape.Circle centerCircle = new javafx.scene.shape.Circle(50);
                    centerCircle.setFill(Color.WHITE);
                    Label centerLabel = new Label(totalCount + "\ntotal");
                    centerLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-text-alignment: center;");
                    centerLabel.setAlignment(Pos.CENTER);
                    chartPane.getChildren().addAll(centerCircle, centerLabel);

                    // Legend
                    VBox legend = new VBox(10);
                    legend.setAlignment(Pos.CENTER_LEFT);
                    legend.getChildren().addAll(
                        createLegendItem("Dépôts", depotCount, depotPct, depotTotal, "#16a34a"),
                        createLegendItem("Retraits", retraitCount, retraitPct, retraitTotal, "#dc2626"),
                        createLegendItem("Virements", virementCount, virementPct, virementTotal, "#2259d6")
                    );

                    HBox chartRow = new HBox(30);
                    chartRow.setAlignment(Pos.CENTER);
                    chartRow.getChildren().addAll(chartPane, legend);

                    // Summary bar
                    Label summaryLabel = new Label(String.format("Solde actuel: %.2f DT", c.getSolde()));
                    summaryLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b; -fx-padding: 12 16; -fx-background-color: #f0f9ff; -fx-background-radius: 8;");
                    summaryLabel.setMaxWidth(Double.MAX_VALUE);
                    summaryLabel.setAlignment(Pos.CENTER);

                    contentBox.getChildren().addAll(chartRow, summaryLabel);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    Label err = new Label("Erreur: " + e.getMessage());
                    err.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    contentBox.getChildren().add(err);
                });
            }
        }).start();

        dialog.showAndWait();
    }

    private Arc createArc(double startAngle, double length, String color) {
        Arc arc = new Arc(90, 90, 85, 85, startAngle, length);
        arc.setType(ArcType.ROUND);
        arc.setFill(Color.web(color));
        arc.setStroke(Color.WHITE);
        arc.setStrokeWidth(2);
        return arc;
    }

    private HBox createLegendItem(String label, int count, double pct, double total, String color) {
        HBox item = new HBox(10);
        item.setAlignment(Pos.CENTER_LEFT);

        Label dot = new Label("●");
        dot.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 16px;");

        VBox info = new VBox(2);
        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        Label detailLabel = new Label(count + " (" + String.format("%.1f%%", pct) + ") — " + String.format("%.2f DT", total));
        detailLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        info.getChildren().addAll(nameLabel, detailLabel);

        item.getChildren().addAll(dot, info);
        return item;
    }

    // ==================== AI REPORT POPUP ====================
    private void showRapportPopup(Compte c) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(550);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        // Header
        VBox headerBox = new VBox(6);
        headerBox.setAlignment(Pos.CENTER);
        headerBox.setStyle("-fx-background-color: linear-gradient(to bottom right, #0891b2, #06b6d4); -fx-padding: 24 30; -fx-background-radius: 16 16 0 0;");
        Label aiIcon = new Label("🤖");
        aiIcon.setStyle("-fx-font-size: 32px;");
        Label titleLabel = new Label("Rapport IA — Analyse du Compte");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitleLabel = new Label(c.getFullName().trim() + " — " + c.getNumeroCompte());
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        headerBox.getChildren().addAll(aiIcon, titleLabel, subtitleLabel);

        // Content area
        VBox contentArea = new VBox(16);
        contentArea.setStyle("-fx-padding: 24 30;");
        contentArea.setAlignment(Pos.CENTER);

        ProgressIndicator progress = new ProgressIndicator();
        progress.setPrefSize(45, 45);
        Label statusLabel = new Label("Analyse en cours avec l'IA...");
        statusLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        Label hint = new Label("Cela peut prendre quelques secondes");
        hint.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        contentArea.getChildren().addAll(progress, statusLabel, hint);

        // Buttons
        HBox btnBox = new HBox(12);
        btnBox.setAlignment(Pos.CENTER_RIGHT);
        btnBox.setStyle("-fx-padding: 0 30 24 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        btnBox.getChildren().add(closeBtn);

        modal.getChildren().addAll(headerBox, contentArea, btnBox);
        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        Scene scene = new Scene(overlay, 620, 550);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        // Fetch data and call Grok AI in background
        new Thread(() -> {
            try {
                // Gather account data
                List<TransactionBancaire> transactions = transactionService.getTransactionsByCompteId(c.getIdCompte());
                int depotCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.DEPOT);
                int retraitCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.RETRAIT);
                int virementCount = transactionService.getTransactionCountByCompteAndType(c.getIdCompte(), TransactionType.VIREMENT);
                double depotTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.DEPOT);
                double retraitTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.RETRAIT);
                double virementTotal = transactionService.getTotalByCompteAndType(c.getIdCompte(), TransactionType.VIREMENT);
                int totalTx = depotCount + retraitCount + virementCount;

                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                StringBuilder lastTx = new StringBuilder();
                int limit = Math.min(10, transactions.size());
                for (int i = 0; i < limit; i++) {
                    TransactionBancaire t = transactions.get(i);
                    lastTx.append("- ").append(t.getType().name())
                           .append(": ").append(String.format("%.2f DT", t.getMontant()))
                           .append(" le ").append(t.getDateCreation().format(fmt))
                           .append(" (").append(t.getDescription() != null ? t.getDescription() : "").append(")\n");
                }

                String prompt = String.format("""
                    Analyse ce compte bancaire et génère un rapport professionnel:

                    CLIENT: %s
                    EMAIL: %s
                    N° COMPTE: %s
                    TYPE: %s
                    SOLDE ACTUEL: %.2f DT
                    STATUT: %s
                    DATE OUVERTURE: %s

                    RÉSUMÉ TRANSACTIONS:
                    - Total transactions: %d
                    - Dépôts: %d (total: %.2f DT)
                    - Retraits: %d (total: %.2f DT)
                    - Virements: %d (total: %.2f DT)

                    DERNIÈRES TRANSACTIONS:
                    %s

                    Génère un rapport avec:
                    1. Évaluation de l'activité du client (actif, modéré, inactif)
                    2. Analyse des habitudes de transaction
                    3. Observations sur le solde et la santé financière
                    4. Recommandations (faut-il contacter le client pour améliorer son engagement?)
                    """,
                    c.getFullName().trim(), c.getEmailClient(), c.getNumeroCompte(),
                    c.getTypeCompte().name(), c.getSolde(), c.isEstActif() ? "Actif" : "Inactif",
                    c.getDateCreation().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    totalTx, depotCount, depotTotal, retraitCount, retraitTotal,
                    virementCount, virementTotal,
                    lastTx.length() > 0 ? lastTx.toString() : "Aucune transaction"
                );

                String report = GrokService.chat(prompt);

                Platform.runLater(() -> {
                    contentArea.getChildren().clear();
                    contentArea.setAlignment(Pos.TOP_LEFT);

                    TextArea reportArea = new TextArea(report);
                    reportArea.setWrapText(true);
                    reportArea.setEditable(false);
                    reportArea.setPrefHeight(350);
                    reportArea.setStyle("-fx-font-size: 13px; -fx-font-family: 'System'; -fx-control-inner-background: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8;");

                    contentArea.getChildren().add(reportArea);
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    contentArea.getChildren().clear();
                    Label err = new Label("Erreur: " + e.getMessage());
                    err.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    err.setWrapText(true);
                    contentArea.getChildren().add(err);
                });
            }
        }).start();

        dialog.showAndWait();
    }

    private String getInitials(Compte c) {
        String initials = "";
        if (c.getPrenomClient() != null && !c.getPrenomClient().isEmpty()) initials += c.getPrenomClient().charAt(0);
        if (c.getNomClient() != null && !c.getNomClient().isEmpty()) initials += c.getNomClient().charAt(0);
        return initials.toUpperCase();
    }
}
