package controllers.client;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;

import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Compte;
import models.TransactionBancaire;
import models.TransactionType;
import models.TypeCompte;
import models.Utilisateur;
import services.compte.CompteService;
import services.compte.TransactionService;
import utils.FormValidationUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ClientCompteController {

    @FXML private Label compteStatusLabel;
    @FXML private Label soldeLabel;
    @FXML private Label numeroCompteLabel;
    @FXML private Label typeCompteLabel;
    @FXML private Label dateOuvertureLabel;
    @FXML private Label totalEntreesLabel;
    @FXML private Label totalSortiesLabel;
    @FXML private Label nbTransactionsLabel;
    @FXML private VBox recentTransactionsContainer;
    @FXML private VBox compteContent;
    @FXML private VBox noCompteView;
    @FXML private Button editCompteBtn;
    @FXML private DatePicker extraitDebutPicker;
    @FXML private DatePicker extraitFinPicker;

    private Utilisateur currentUser;
    private CompteService compteService;
    private TransactionService transactionService;
    private Compte compte;
    private List<TransactionBancaire> allTransactionsForExtrait;

    public void initData(Utilisateur user, CompteService compteService, TransactionService transactionService) {
        this.currentUser = user;
        this.compteService = compteService;
        this.transactionService = transactionService;
    }

    public void loadCompteData() {
        new Thread(() -> {
            try {
                compte = compteService.getCompteByUserId(currentUser.getIdUtilisateur());
                if (compte == null) {
                    Platform.runLater(() -> {
                        compteContent.setVisible(false);
                        compteContent.setManaged(false);
                        noCompteView.setVisible(true);
                        noCompteView.setManaged(true);
                        compteStatusLabel.setText("Aucun compte");
                        if (editCompteBtn != null) {
                            editCompteBtn.setVisible(false);
                            editCompteBtn.setManaged(false);
                        }
                    });
                    return;
                }

                double entrees = transactionService.getDepotsByCompte(compte.getIdCompte());
                double sorties = transactionService.getRetraitsByCompte(compte.getIdCompte());
                List<TransactionBancaire> recent = transactionService.getTransactionsByCompteId(compte.getIdCompte());
                int nbTrans = recent.size();

                Platform.runLater(() -> {
                    compteContent.setVisible(true);
                    compteContent.setManaged(true);
                    noCompteView.setVisible(false);
                    noCompteView.setManaged(false);
                    if (editCompteBtn != null) {
                        editCompteBtn.setVisible(true);
                        editCompteBtn.setManaged(true);
                    }

                    soldeLabel.setText(String.format("%.2f DT", compte.getSolde()));
                    numeroCompteLabel.setText(compte.getNumeroCompte());
                    typeCompteLabel.setText(compte.getTypeCompte().name().equals("COURANT") ? "Compte Courant" : "Compte Epargne");

                    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.FRENCH);
                    dateOuvertureLabel.setText(compte.getDateCreation().format(fmt));

                    totalEntreesLabel.setText(String.format("%.2f DT", entrees));
                    totalSortiesLabel.setText(String.format("%.2f DT", sorties));
                    nbTransactionsLabel.setText(String.valueOf(nbTrans));
                    compteStatusLabel.setText(compte.isEstActif() ? "Compte actif" : "Compte inactif");
                    allTransactionsForExtrait = recent;

                    displayRecentTransactions(recent);
                });
            } catch (Exception e) {
                Platform.runLater(() -> compteStatusLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    public Compte getCompte() {
        return compte;
    }

    @FXML
    public void handleExportExtrait(ActionEvent event) {
        if (compte == null || allTransactionsForExtrait == null) {
            utils.AlertUtils.showWarning("Export PDF", "Aucune donnée à exporter.");
            return;
        }
        LocalDate debut = extraitDebutPicker != null ? extraitDebutPicker.getValue() : null;
        LocalDate fin = extraitFinPicker != null ? extraitFinPicker.getValue() : null;
        utils.TransactionPDFExporter.exportExtrait(
            soldeLabel.getScene().getWindow(),
            currentUser, compte, allTransactionsForExtrait, debut, fin
        );
    }

    @FXML
    public void handleEditCompte(ActionEvent event) {
        if (compte == null) return;

        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(440);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #2259d6, #2c83fe); -fx-padding: 28 30; -fx-background-radius: 16 16 0 0;");

        Label iconLabel = new Label("⚙");
        iconLabel.setStyle("-fx-font-size: 36px;");

        Label titleLabel = new Label("Modifier mon compte");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");

        Label subtitleLabel = new Label(compte.getNumeroCompte());
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: rgba(255,255,255,0.85);");

        header.getChildren().addAll(iconLabel, titleLabel, subtitleLabel);

        VBox infoBox = new VBox(8);
        infoBox.setStyle("-fx-padding: 16 30; -fx-background-color: #f0f9ff;");

        HBox soldeRow = new HBox(10);
        soldeRow.setAlignment(Pos.CENTER_LEFT);
        Label soldeIcon = new Label("💰");
        soldeIcon.setStyle("-fx-font-size: 14px;");
        Label soldeInfo = new Label("Solde actuel: " + String.format("%.2f DT", compte.getSolde()));
        soldeInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: #16a34a; -fx-font-weight: 600;");
        soldeRow.getChildren().addAll(soldeIcon, soldeInfo);

        HBox statusRow = new HBox(10);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        Label statusIcon = new Label("📋");
        statusIcon.setStyle("-fx-font-size: 14px;");
        String statusText = compte.isEstActif() ? "Actif" : "Inactif";
        String statusColor = compte.isEstActif() ? "#16a34a" : "#dc2626";
        Label statusInfo = new Label("Statut: " + statusText);
        statusInfo.setStyle("-fx-font-size: 13px; -fx-text-fill: " + statusColor + "; -fx-font-weight: 600;");
        statusRow.getChildren().addAll(statusIcon, statusInfo);

        infoBox.getChildren().addAll(soldeRow, statusRow);

        VBox formBox = new VBox(16);
        formBox.setStyle("-fx-padding: 24 30;");

        VBox typeBox = new VBox(8);
        Label typeTitle = new Label("Type de compte");
        typeTitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #374151; -fx-font-weight: 600;");

        ComboBox<String> typeInput = new ComboBox<>(FXCollections.observableArrayList("Compte Courant", "Compte Epargne"));
        typeInput.getSelectionModel().select(compte.getTypeCompte() == TypeCompte.COURANT ? "Compte Courant" : "Compte Epargne");
        typeInput.setMaxWidth(Double.MAX_VALUE);
        typeInput.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 10; -fx-background-radius: 10; -fx-padding: 4; -fx-font-size: 14px;");
        typeInput.setPrefHeight(44);

        typeBox.getChildren().addAll(typeTitle, typeInput);

        VBox feedbackBox = new VBox();
        feedbackBox.setAlignment(Pos.CENTER);

        formBox.getChildren().addAll(typeBox, feedbackBox);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.setStyle("-fx-padding: 0 30 24 30;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button saveBtn = new Button("Enregistrer");
        saveBtn.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 28; -fx-background-radius: 10; -fx-cursor: hand;");

        saveBtn.setOnAction(e -> {
            String selectedType = typeInput.getSelectionModel().getSelectedItem();
            TypeCompte newType = "Compte Courant".equals(selectedType) ? TypeCompte.COURANT : TypeCompte.EPARGNE;

            if (newType == compte.getTypeCompte()) {
                FormValidationUtils.showInlineError(feedbackBox, "Aucune modification detectee");
                return;
            }

            saveBtn.setDisable(true);
            cancelBtn.setDisable(true);

            new Thread(() -> {
                try {
                    compteService.updateTypeCompte(compte.getIdCompte(), newType);
                    Platform.runLater(() -> {
                        FormValidationUtils.showInlineSuccess(feedbackBox, "Type de compte modifie avec succes!");
                        javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1.5));
                        pause.setOnFinished(ev -> {
                            dialog.close();
                            loadCompteData();
                        });
                        pause.play();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> {
                        FormValidationUtils.showInlineError(feedbackBox, "Erreur: " + ex.getMessage());
                        saveBtn.setDisable(false);
                        cancelBtn.setDisable(false);
                    });
                }
            }).start();
        });

        buttons.getChildren().addAll(cancelBtn, saveBtn);

        modal.getChildren().addAll(header, infoBox, formBox, buttons);

        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> {
            if (e.getTarget() == overlay) dialog.close();
        });

        Scene scene = new Scene(overlay, 500, 480);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void displayRecentTransactions(List<TransactionBancaire> transactions) {
        recentTransactionsContainer.getChildren().clear();
        if (transactions.isEmpty()) {
            Label empty = new Label("Aucune transaction");
            empty.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
            recentTransactionsContainer.getChildren().add(empty);
            return;
        }

        int limit = Math.min(transactions.size(), 5);
        for (int i = 0; i < limit; i++) {
            recentTransactionsContainer.getChildren().add(createTransactionRow(transactions.get(i)));
        }
    }

    private HBox createTransactionRow(TransactionBancaire t) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #f8fafc; -fx-padding: 12; -fx-background-radius: 8;");

        String icon;
        String color;
        String sign;
        boolean isIncoming = t.getType() == TransactionType.VIREMENT
                && t.getIdCompteDestination() != null
                && compte != null
                && t.getIdCompteDestination() == compte.getIdCompte();

        if (t.getType() == TransactionType.DEPOT || isIncoming) {
            icon = "\u2193";
            color = "#16a34a";
            sign = "+";
        } else {
            icon = "\u2191";
            color = "#dc2626";
            sign = "-";
        }

        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: " + color + "; -fx-font-weight: bold;");

        VBox info = new VBox(2);
        Label typeLabel = new Label(getTransactionLabel(t, isIncoming));
        typeLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 500; -fx-text-fill: #1e293b;");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        Label dateLabel = new Label(t.getDateCreation().format(fmt));
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        info.getChildren().addAll(typeLabel, dateLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label montantLabel = new Label(sign + String.format("%.2f DT", t.getMontant()));
        montantLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");

        row.getChildren().addAll(iconLabel, info, spacer, montantLabel);
        return row;
    }

    private String getTransactionLabel(TransactionBancaire t, boolean isIncoming) {
        switch (t.getType()) {
            case VIREMENT:
                if (isIncoming) {
                    return "Virement recu de " + (t.getSourceNomClient() != null ? t.getSourceNomClient() : "");
                }
                return "Virement vers " + (t.getDestinationNomClient() != null ? t.getDestinationNomClient() : "");
            case RETRAIT:
                return "Retrait";
            case DEPOT:
                return "Depot";
            default:
                return t.getType().name();
        }
    }
}
