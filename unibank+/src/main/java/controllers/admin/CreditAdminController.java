package controllers.admin;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.scene.paint.Color;
import models.Credit;
import models.CreditStatus;
import models.Utilisateur;
import services.auth.EmailService;
import services.credit.ContratService;
import services.credit.CreditService;
import utils.ContractPDFGenerator;
import utils.CreditUtils;
import services.credit.NewsService;

import java.util.List;
import java.util.stream.Collectors;

public class CreditAdminController {

    private Utilisateur currentUser;
    private CreditService creditService;
    private ContratService contratService;
    private EmailService emailService;

    @FXML private ComboBox<String> creditStatusFilter;
    @FXML private VBox creditsCardsContainer;
    @FXML private Label creditsCountLabel;
    @FXML private Label creditsPendingLabel;
    @FXML private Label creditsTotalLabel;
    @FXML private Label creditsAmountLabel;
    @FXML private Label creditsAvgAmountLabel;
    @FXML private TextField creditSearchField;

    private List<Credit> allCredits;

    private Runnable onDataChanged;
    private Runnable onContratsChanged;
    private AlertCallback alertCallback;

    @FunctionalInterface
    public interface AlertCallback {
        void show(String title, String message, String type);
    }

    public void initData(Utilisateur currentUser, CreditService creditService, ContratService contratService,
                         EmailService emailService,
                         AlertCallback alertCallback, Runnable onDataChanged, Runnable onContratsChanged) {
        this.currentUser = currentUser;
        this.creditService = creditService;
        this.contratService = contratService;
        this.emailService = emailService;
        this.alertCallback = alertCallback;
        this.onDataChanged = onDataChanged;
        this.onContratsChanged = onContratsChanged;
        setupCreditFilter();
    }

    @FXML
    public void refreshCreditsData(ActionEvent event) {
        loadCreditsData();
    }

    public void setupCreditFilter() {
        creditStatusFilter.getItems().addAll("Tous", "En attente", "Approuvé", "Contrat en attente", "Rejeté", "Actif", "Complété", "Annulé");
        creditStatusFilter.setValue("Tous");
        creditStatusFilter.setOnAction(e -> filterCredits());
        if (creditSearchField != null) {
            creditSearchField.textProperty().addListener((obs, old, val) -> filterCredits());
        }
    }

    public void loadCreditsData() {
        new Thread(() -> {
            try {
                List<Credit> credits = creditService.getAllCredits();
                int pendingCount = creditService.getPendingCreditsCount();
                int totalCount = creditService.getTotalCreditsCount();
                double totalAmount = creditService.getTotalApprovedAmount();
                double avgAmount = creditService.getAverageApprovedAmount();

                Platform.runLater(() -> {
                    allCredits = credits;
                    creditsCountLabel.setText(credits.size() + " crédit(s)");
                    creditsPendingLabel.setText(String.valueOf(pendingCount));
                    creditsTotalLabel.setText(String.valueOf(totalCount));
                    creditsAmountLabel.setText(String.format("%,.0f DT", totalAmount));
                    creditsAvgAmountLabel.setText(String.format("%,.0f DT", avgAmount));
                    filterCredits();
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> creditsCountLabel.setText("Erreur de chargement"));
            }
        }).start();
    }

    public void filterCredits() {
        if (allCredits == null) return;

        String selectedFilter = creditStatusFilter.getValue();
        List<Credit> filtered;

        if ("Tous".equals(selectedFilter)) {
            filtered = allCredits;
        } else {
            CreditStatus status = switch (selectedFilter) {
                case "En attente" -> CreditStatus.PENDING;
                case "Approuvé" -> CreditStatus.APPROVED;
                case "Contrat en attente" -> CreditStatus.CONTRACT_PENDING;
                case "Rejeté" -> CreditStatus.REJECTED;
                case "Actif" -> CreditStatus.ACTIVE;
                case "Complété" -> CreditStatus.COMPLETED;
                case "Annulé" -> CreditStatus.CANCELLED;
                default -> null;
            };
            filtered = allCredits.stream()
                    .filter(c -> c.getStatut() == status)
                    .collect(Collectors.toList());
        }

        if (creditSearchField != null && creditSearchField.getText() != null && !creditSearchField.getText().trim().isEmpty()) {
            String query = creditSearchField.getText().trim().toLowerCase();
            filtered = filtered.stream().filter(c -> {
                if (c.getClientFullName() != null && c.getClientFullName().toLowerCase().contains(query)) return true;
                if (c.getClientEmail() != null && c.getClientEmail().toLowerCase().contains(query)) return true;
                if (c.getClientCin() != null && c.getClientCin().toLowerCase().contains(query)) return true;
                if (String.valueOf(c.getMontant()).contains(query)) return true;
                return false;
            }).collect(Collectors.toList());
        }

        creditsCardsContainer.getChildren().clear();
        if (filtered.isEmpty()) {
            Label emptyLabel = new Label("Aucun crédit trouvé");
            emptyLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8; -fx-padding: 40 0;");
            creditsCardsContainer.getChildren().add(emptyLabel);
        } else {
            for (Credit credit : filtered) {
                creditsCardsContainer.getChildren().add(createCreditCard(credit));
            }
        }
    }

    private HBox createCreditCard(Credit credit) {
        HBox card = new HBox(0);
        card.setStyle("-fx-background-color: white; -fx-background-radius: 14; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.06), 10, 0, 0, 2); -fx-padding: 20;");
        card.setAlignment(Pos.CENTER_LEFT);

        StackPane avatar = new StackPane();
        avatar.setPrefSize(48, 48);
        avatar.setMinSize(48, 48);
        avatar.setStyle("-fx-background-color: linear-gradient(to bottom right, #2259d6, #2c83fe); -fx-background-radius: 50;");
        String initials = "";
        if (credit.getClientPrenom() != null && !credit.getClientPrenom().isEmpty())
            initials += credit.getClientPrenom().charAt(0);
        if (credit.getClientNom() != null && !credit.getClientNom().isEmpty())
            initials += credit.getClientNom().charAt(0);
        Label avatarText = new Label(initials.toUpperCase());
        avatarText.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");
        avatar.getChildren().add(avatarText);

        VBox clientInfo = new VBox(3);
        clientInfo.setStyle("-fx-padding: 0 0 0 15;");
        clientInfo.setPrefWidth(170);
        Label nameLabel = new Label(credit.getClientFullName());
        nameLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label emailLabel = new Label(credit.getClientEmail() != null ? credit.getClientEmail() : "N/A");
        emailLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        Label cinLabel = new Label("CIN: " + (credit.getClientCin() != null ? credit.getClientCin() : "N/A"));
        cinLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        clientInfo.getChildren().addAll(nameLabel, emailLabel, cinLabel);

        VBox creditDetails = new VBox(3);
        creditDetails.setStyle("-fx-padding: 0 15;");
        creditDetails.setPrefWidth(180);
        Label amountLabel = new Label(String.format("%,.2f DT", credit.getMontant()));
        amountLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #2259d6;");
        Label durationLabel = new Label(credit.getDureeEnMois() + " mois (" + credit.getDureeEnAnnees() + " ans)");
        durationLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label monthlyLabel = new Label("Mensualité: " + String.format("%,.2f DT", credit.getMensualite()));
        monthlyLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label totalLabel = new Label("Total: " + String.format("%,.2f DT", credit.getMontantTotal()));
        totalLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label salaireLabel = new Label("Salaire: " + String.format("%,.2f DT", credit.getSalaireMensuel()));
        salaireLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        creditDetails.getChildren().addAll(amountLabel, durationLabel, monthlyLabel, totalLabel, salaireLabel);

        VBox motifBox = new VBox(3);
        motifBox.setPrefWidth(140);
        motifBox.setStyle("-fx-padding: 0 10;");
        Label motifTitle = new Label("Motif:");
        motifTitle.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #64748b;");
        Label motifText = new Label(credit.getMotifDemande() != null ? credit.getMotifDemande() : "Non spécifié");
        motifText.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        motifText.setWrapText(true);
        motifText.setMaxWidth(130);
        motifBox.getChildren().addAll(motifTitle, motifText);

        if (credit.getTypeContrat() != null) {
            Label contratTypeLabel = new Label("Contrat: " + credit.getTypeContrat().getDisplayName());
            contratTypeLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #2259d6;");
            contratTypeLabel.setWrapText(true);
            contratTypeLabel.setMaxWidth(130);
            Label datesLabel = new Label(
                    "Prise: " + (credit.getDatePrise() != null ? credit.getDatePrise().toString() : "N/A") +
                    " | Debut: " + (credit.getDateDebutPaiement() != null ? credit.getDateDebutPaiement().toString() : "N/A"));
            datesLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
            datesLabel.setWrapText(true);
            datesLabel.setMaxWidth(130);
            motifBox.getChildren().addAll(contratTypeLabel, datesLabel);
        }

        VBox statusBox = new VBox(5);
        statusBox.setAlignment(Pos.CENTER);
        statusBox.setPrefWidth(100);
        Label statusBadge = new Label(CreditUtils.getAdminStatusText(credit.getStatut()));
        statusBadge.setStyle(CreditUtils.getAdminStatusStyle(credit.getStatut()));
        statusBox.getChildren().add(statusBadge);

        if (credit.getDateCreation() != null) {
            Label dateLabel = new Label(credit.getDateCreation().toLocalDate().toString());
            dateLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
            statusBox.getChildren().add(dateLabel);
        }

        VBox actionsBox = new VBox(6);
        actionsBox.setAlignment(Pos.CENTER);
        actionsBox.setStyle("-fx-padding: 0 0 0 10;");

        if (credit.getStatut() == CreditStatus.PENDING) {
            Button approveBtn = new Button("✓ Approuver");
            approveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
            approveBtn.setOnAction(e -> handleApproveCredit(credit));

            Button rejectBtn = new Button("✗ Rejeter");
            rejectBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
            rejectBtn.setOnAction(e -> handleRejectCredit(credit));

            actionsBox.getChildren().addAll(approveBtn, rejectBtn);
        } else if (credit.getStatut() == CreditStatus.CONTRACT_PENDING) {
            Button finalizeBtn = new Button("📋 Finaliser");
            finalizeBtn.setStyle("-fx-background-color: linear-gradient(to right, #7c3aed, #a855f7); -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
            finalizeBtn.setOnAction(e -> handleFinalizeContract(credit));
            actionsBox.getChildren().add(finalizeBtn);
        } else if (credit.getStatut() == CreditStatus.ACTIVE) {
            if (credit.getContractPath() != null && !credit.getContractPath().isEmpty()) {
                Button downloadBtn = new Button("📄 Contrat");
                downloadBtn.setStyle("-fx-background-color: #2259d6; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600; -fx-padding: 8 14; -fx-background-radius: 8; -fx-cursor: hand;");
                downloadBtn.setOnAction(e -> CreditUtils.openContractUrl(credit.getContractPath()));
                actionsBox.getChildren().add(downloadBtn);
            }
        } else if (credit.getStatut() == CreditStatus.REJECTED) {
            if (credit.getMotifRejet() != null) {
                Label rejectLabel = new Label("Motif rejet:");
                rejectLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #dc2626;");
                Label rejectText = new Label(credit.getMotifRejet());
                rejectText.setStyle("-fx-font-size: 10px; -fx-text-fill: #ef4444;");
                rejectText.setWrapText(true);
                rejectText.setMaxWidth(100);
                actionsBox.getChildren().addAll(rejectLabel, rejectText);
            }
        }

        if (credit.getStatut() != CreditStatus.CANCELLED && credit.getStatut() != CreditStatus.REJECTED) {
            Button amortBtn = new Button("📅 Amortissement");
            amortBtn.setStyle("-fx-background-color: linear-gradient(to right, #0891b2, #06b6d4); -fx-text-fill: white; -fx-font-size: 10px; -fx-font-weight: 600; -fx-padding: 6 10; -fx-background-radius: 8; -fx-cursor: hand;");
            amortBtn.setOnAction(e -> showAmortizationPopup(credit));

            actionsBox.getChildren().add(amortBtn);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        card.getChildren().addAll(avatar, clientInfo, creditDetails, motifBox, spacer, statusBox, actionsBox);
        return card;
    }

    private void handleApproveCredit(Credit credit) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");

        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(420);
        content.setAlignment(Pos.CENTER);

        VBox header = new VBox(15);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 30 30 20 30;");

        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(70, 70);
        iconCircle.setStyle("-fx-background-color: #dcfce7; -fx-background-radius: 50;");
        Label approveIcon = new Label("✅");
        approveIcon.setStyle("-fx-font-size: 32px;");
        iconCircle.getChildren().add(approveIcon);

        Label titleLabel = new Label("Approuver ce crédit ?");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(iconCircle, titleLabel);

        VBox detailsBox = new VBox(10);
        detailsBox.setAlignment(Pos.CENTER);
        detailsBox.setStyle("-fx-padding: 0 30 20 30;");

        Label clientNameLabel = new Label(credit.getClientFullName());
        clientNameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #2259d6;");

        VBox infoBox = new VBox(6);
        infoBox.setStyle("-fx-background-color: #f8fafc; -fx-padding: 15; -fx-background-radius: 10;");
        infoBox.getChildren().addAll(
                createInfoRow("💰 Montant:", String.format("%,.2f DT", credit.getMontant())),
                createInfoRow("📅 Durée:", credit.getDureeEnMois() + " mois"),
                createInfoRow("💳 Mensualité:", String.format("%,.2f DT", credit.getMensualite())),
                createInfoRow("📊 Total:", String.format("%,.2f DT", credit.getMontantTotal())),
                createInfoRow("💼 Salaire:", String.format("%,.2f DT", credit.getSalaireMensuel()))
        );

        Label noteLabel = new Label("Le client sera notifie par email et devra choisir son type de contrat.");
        noteLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-text-alignment: center;");
        noteLabel.setWrapText(true);
        noteLabel.setMaxWidth(300);

        detailsBox.getChildren().addAll(clientNameLabel, infoBox, noteLabel);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.setStyle("-fx-padding: 0 30 30 30;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setPrefWidth(120);
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button confirmBtn = new Button("✓ Approuver");
        confirmBtn.setPrefWidth(140);
        confirmBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        confirmBtn.setOnAction(e -> {
            dialog.close();
            processApproval(credit);
        });

        buttons.getChildren().addAll(cancelBtn, confirmBtn);
        content.getChildren().addAll(header, detailsBox, buttons);
        mainContainer.getChildren().add(content);

        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void processApproval(Credit credit) {
        alertCallback.show("Traitement", "Approbation en cours...", "info");

        new Thread(() -> {
            try {
                boolean approved = creditService.approveCredit(credit.getIdCredit(), currentUser.getId());
                if (!approved) {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Impossible d'approuver le crédit.", "error"));
                    return;
                }

                Credit updatedCredit = creditService.getCreditById(credit.getIdCredit());
                if (updatedCredit == null) {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Crédit introuvable après approbation.", "error"));
                    return;
                }

                emailService.sendCreditApprovedEmail(
                        updatedCredit.getClientEmail(),
                        updatedCredit.getClientFullName(),
                        updatedCredit.getMontant(),
                        updatedCredit.getMensualite(),
                        updatedCredit.getDureeEnMois()
                );

                Platform.runLater(() -> {
                    alertCallback.show("Succès", "Crédit approuvé ! Le client va maintenant choisir son type de contrat.", "success");
                    loadCreditsData();
                    if (onDataChanged != null) onDataChanged.run();
                });

            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> alertCallback.show("Erreur", "Erreur lors de l'approbation: " + ex.getMessage(), "error"));
            }
        }).start();
    }

    private void handleFinalizeContract(Credit credit) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");

        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(420);
        content.setAlignment(Pos.CENTER);

        VBox header = new VBox(15);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 30 30 20 30;");

        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(70, 70);
        iconCircle.setStyle("-fx-background-color: #f3e8ff; -fx-background-radius: 50;");
        Label finalizeIcon = new Label("\uD83D\uDCCB");
        finalizeIcon.setStyle("-fx-font-size: 32px;");
        iconCircle.getChildren().add(finalizeIcon);

        Label titleLabel = new Label("Finaliser le contrat ?");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(iconCircle, titleLabel);

        VBox detailsBox = new VBox(10);
        detailsBox.setAlignment(Pos.CENTER);
        detailsBox.setStyle("-fx-padding: 0 30 20 30;");

        Label clientNameLabel = new Label(credit.getClientFullName());
        clientNameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #7c3aed;");

        VBox infoBox = new VBox(6);
        infoBox.setStyle("-fx-background-color: #f8fafc; -fx-padding: 15; -fx-background-radius: 10;");
        infoBox.getChildren().addAll(
                createInfoRow("\uD83D\uDCB0 Montant:", String.format("%,.2f DT", credit.getMontant())),
                createInfoRow("\uD83D\uDCC5 Duree:", credit.getDureeEnMois() + " mois"),
                createInfoRow("\uD83D\uDCB3 Mensualite:", String.format("%,.2f DT", credit.getMensualite())),
                createInfoRow("\uD83D\uDCCA Total:", String.format("%,.2f DT", credit.getMontantTotal())),
                createInfoRow("\uD83D\uDCBC Salaire:", String.format("%,.2f DT", credit.getSalaireMensuel())),
                createInfoRow("\uD83D\uDCCB Contrat:", credit.getTypeContrat() != null ? credit.getTypeContrat().getDisplayName() : "N/A"),
                createInfoRow("\uD83D\uDCC5 Date prise:", credit.getDatePrise() != null ? credit.getDatePrise().toString() : "N/A"),
                createInfoRow("\uD83D\uDCC5 Debut paiement:", credit.getDateDebutPaiement() != null ? credit.getDateDebutPaiement().toString() : "N/A")
        );

        Label noteLabel = new Label("Un contrat PDF sera genere et envoye par email au client.");
        noteLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-text-alignment: center;");
        noteLabel.setWrapText(true);
        noteLabel.setMaxWidth(300);

        detailsBox.getChildren().addAll(clientNameLabel, infoBox, noteLabel);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.setStyle("-fx-padding: 0 30 30 30;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setPrefWidth(120);
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button confirmBtn = new Button("\uD83D\uDCCB Finaliser");
        confirmBtn.setPrefWidth(140);
        confirmBtn.setStyle("-fx-background-color: linear-gradient(to right, #7c3aed, #a855f7); -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        confirmBtn.setOnAction(e -> {
            dialog.close();
            processFinalizeContract(credit);
        });

        buttons.getChildren().addAll(cancelBtn, confirmBtn);
        content.getChildren().addAll(header, detailsBox, buttons);
        mainContainer.getChildren().add(content);

        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void processFinalizeContract(Credit credit) {
        alertCallback.show("Traitement", "Generation du contrat en cours...", "info");

        new Thread(() -> {
            try {
                Credit updatedCredit = creditService.getCreditById(credit.getIdCredit());
                if (updatedCredit == null) {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Credit introuvable.", "error"));
                    return;
                }

                String contractPath = ContractPDFGenerator.generateContract(updatedCredit);
                if (contractPath == null) {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Impossible de generer le contrat PDF.", "error"));
                    return;
                }

                creditService.updateContractPath(updatedCredit.getIdCredit(), contractPath);

                boolean activated = creditService.activateCredit(updatedCredit.getIdCredit());
                if (!activated) {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Impossible d'activer le credit.", "error"));
                    return;
                }

                contratService.createContrat(updatedCredit, contractPath, currentUser.getId());

                emailService.sendContractEmail(
                        updatedCredit.getClientEmail(),
                        updatedCredit.getClientFullName(),
                        contractPath
                );

                Platform.runLater(() -> {
                    alertCallback.show("Succes", "Contrat finalise ! PDF genere et envoye par email au client.", "success");
                    loadCreditsData();
                    if (onContratsChanged != null) onContratsChanged.run();
                    if (onDataChanged != null) onDataChanged.run();
                });

            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> alertCallback.show("Erreur", "Erreur lors de la finalisation: " + ex.getMessage(), "error"));
            }
        }).start();
    }

    private void handleRejectCredit(Credit credit) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");

        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(420);
        content.setAlignment(Pos.CENTER);

        VBox header = new VBox(15);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 30 30 20 30;");

        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(70, 70);
        iconCircle.setStyle("-fx-background-color: #fee2e2; -fx-background-radius: 50;");
        Label rejectIcon = new Label("❌");
        rejectIcon.setStyle("-fx-font-size: 32px;");
        iconCircle.getChildren().add(rejectIcon);

        Label titleLabel = new Label("Rejeter ce crédit ?");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        header.getChildren().addAll(iconCircle, titleLabel);

        VBox detailsBox = new VBox(12);
        detailsBox.setAlignment(Pos.CENTER);
        detailsBox.setStyle("-fx-padding: 0 30 15 30;");

        Label clientNameLabel = new Label(credit.getClientFullName());
        clientNameLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 600; -fx-text-fill: #dc2626;");

        Label amountLabel = new Label(String.format("Montant: %,.2f DT | Durée: %d mois", credit.getMontant(), credit.getDureeEnMois()));
        amountLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        VBox reasonBox = new VBox(6);
        reasonBox.setStyle("-fx-padding: 0 0 5 0;");
        Label reasonLabel = new Label("Motif du rejet *");
        reasonLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #64748b;");
        TextArea reasonArea = new TextArea();
        reasonArea.setPromptText("Veuillez indiquer le motif du rejet...");
        reasonArea.setPrefRowCount(3);
        reasonArea.setMaxWidth(340);
        reasonArea.setStyle("-fx-background-color: #f8fafc; -fx-border-color: #e2e8f0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10; -fx-font-size: 13px;");
        reasonBox.getChildren().addAll(reasonLabel, reasonArea);

        detailsBox.getChildren().addAll(clientNameLabel, amountLabel, reasonBox);

        HBox buttons = new HBox(12);
        buttons.setAlignment(Pos.CENTER);
        buttons.setStyle("-fx-padding: 5 30 30 30;");

        Button cancelBtn = new Button("Annuler");
        cancelBtn.setPrefWidth(120);
        cancelBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        cancelBtn.setOnAction(e -> dialog.close());

        Button confirmBtn = new Button("✗ Rejeter");
        confirmBtn.setPrefWidth(120);
        confirmBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 20; -fx-background-radius: 8; -fx-cursor: hand;");
        confirmBtn.setDisable(true);

        reasonArea.textProperty().addListener((obs, oldVal, newVal) -> {
            confirmBtn.setDisable(newVal.trim().isEmpty());
        });

        confirmBtn.setOnAction(e -> {
            String reason = reasonArea.getText().trim();
            dialog.close();
            processRejection(credit, reason);
        });

        buttons.getChildren().addAll(cancelBtn, confirmBtn);
        content.getChildren().addAll(header, detailsBox, buttons);
        mainContainer.getChildren().add(content);

        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private void processRejection(Credit credit, String reason) {
        new Thread(() -> {
            try {
                boolean rejected = creditService.rejectCredit(credit.getIdCredit(), currentUser.getId(), reason);
                if (rejected) {
                    emailService.sendCreditRejectedEmail(
                            credit.getClientEmail(),
                            credit.getClientFullName(),
                            reason
                    );
                    Platform.runLater(() -> {
                        alertCallback.show("Succès", "Crédit rejeté. Le client a été notifié par email.", "success");
                        loadCreditsData();
                        if (onDataChanged != null) onDataChanged.run();
                    });
                } else {
                    Platform.runLater(() -> alertCallback.show("Erreur", "Impossible de rejeter le crédit.", "error"));
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                Platform.runLater(() -> alertCallback.show("Erreur", "Erreur: " + ex.getMessage(), "error"));
            }
        }).start();
    }

    private HBox createInfoRow(String label, String value) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Label lblLabel = new Label(label);
        lblLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-font-weight: 600;");
        lblLabel.setMinWidth(100);
        Label lblValue = new Label(value);
        lblValue.setStyle("-fx-font-size: 12px; -fx-text-fill: #1e293b; -fx-font-weight: bold;");
        row.getChildren().addAll(lblLabel, lblValue);
        return row;
    }

    private void showAmortizationPopup(Credit credit) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox mainContainer = new VBox();
        mainContainer.setStyle("-fx-background-color: transparent; -fx-padding: 20;");

        VBox content = new VBox(0);
        content.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 20, 0, 0, 5);");
        content.setMaxWidth(820);
        content.setMaxHeight(600);
        content.setAlignment(Pos.TOP_CENTER);

        VBox header = new VBox(8);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-padding: 25 30 15 30;");

        StackPane iconCircle = new StackPane();
        iconCircle.setPrefSize(60, 60);
        iconCircle.setStyle("-fx-background-color: #ecfeff; -fx-background-radius: 50;");
        Label icon = new Label("📅");
        icon.setStyle("-fx-font-size: 28px;");
        iconCircle.getChildren().add(icon);

        Label titleLabel = new Label("Tableau d'amortissement — " + credit.getClientFullName());
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label subtitleLabel = new Label(String.format("%,.2f DT sur %d mois à %.1f%%",
                credit.getMontant(), credit.getDureeEnMois(), credit.getTauxInteret()));
        subtitleLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b;");

        header.getChildren().addAll(iconCircle, titleLabel, subtitleLabel);

        List<CreditUtils.AmortizationRow> rows = CreditUtils.generateAmortizationSchedule(
                credit.getMontant(), credit.getDureeEnMois(), credit.getTauxInteret());

        HBox statsRow = new HBox(15);
        statsRow.setAlignment(Pos.CENTER);
        statsRow.setStyle("-fx-padding: 0 30 15 30;");

        double totalInterest = rows.stream().mapToDouble(r -> r.partInteret).sum();
        double totalPaid = rows.stream().mapToDouble(r -> r.mensualite).sum();

        statsRow.getChildren().addAll(
                createAmortStatCard("💰 Mensualité", String.format("%,.2f DT", credit.getMensualite()), "#2259d6"),
                createAmortStatCard("📊 Total intérêts", String.format("%,.2f DT", totalInterest), "#dc2626"),
                createAmortStatCard("💳 Coût total", String.format("%,.2f DT", totalPaid), "#7c3aed"),
                createAmortStatCard("📈 Taux effectif", String.format("%.2f%%", (totalInterest / credit.getMontant()) * 100), "#0891b2")
        );

        VBox tableContainer = new VBox(0);
        tableContainer.setStyle("-fx-padding: 0 30;");

        HBox tableHeader = new HBox(0);
        tableHeader.setStyle("-fx-background-color: #1e293b; -fx-background-radius: 8 8 0 0; -fx-padding: 12;");
        tableHeader.getChildren().addAll(
                createTableHeaderCell("Mois", 60),
                createTableHeaderCell("Mensualité", 120),
                createTableHeaderCell("Capital", 120),
                createTableHeaderCell("Intérêts", 120),
                createTableHeaderCell("Restant dû", 130),
                createTableHeaderCell("Cumul remboursé", 150)
        );

        VBox tableBody = new VBox(0);
        for (int i = 0; i < rows.size(); i++) {
            CreditUtils.AmortizationRow row = rows.get(i);
            HBox tableRow = new HBox(0);
            String bgColor = (i % 2 == 0) ? "#ffffff" : "#f8fafc";
            tableRow.setStyle("-fx-background-color: " + bgColor + "; -fx-padding: 8 12;");
            tableRow.getChildren().addAll(
                    createTableCell(String.valueOf(row.month), 60, false),
                    createTableCell(String.format("%,.2f", row.mensualite), 120, false),
                    createTableCell(String.format("%,.2f", row.partCapital), 120, false),
                    createTableCell(String.format("%,.2f", row.partInteret), 120, true),
                    createTableCell(String.format("%,.2f", row.capitalRestant), 130, false),
                    createTableCell(String.format("%,.2f", row.capitalRembourse), 150, false)
            );
            tableBody.getChildren().add(tableRow);
        }

        javafx.scene.control.ScrollPane scrollPane = new javafx.scene.control.ScrollPane(tableBody);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(300);
        scrollPane.setStyle("-fx-background: white; -fx-border-color: #e2e8f0; -fx-border-radius: 0 0 8 8;");

        tableContainer.getChildren().addAll(tableHeader, scrollPane);

        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 14px; -fx-font-weight: 600; -fx-padding: 12 40; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());

        VBox footer = new VBox();
        footer.setAlignment(Pos.CENTER);
        footer.setStyle("-fx-padding: 20;");
        footer.getChildren().add(closeBtn);

        content.getChildren().addAll(header, statsRow, tableContainer, footer);
        mainContainer.getChildren().add(content);

        Scene scene = new Scene(mainContainer);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    @FXML
    public void showFinancialNews(javafx.event.ActionEvent event) {
        showNewsPopup();
    }

    private void showNewsPopup() {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        VBox modal = new VBox(0);
        modal.setMaxWidth(660);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #7c3aed, #a855f7); -fx-padding: 22 30; -fx-background-radius: 16 16 0 0;");
        Label icon = new Label("\uD83D\uDCF0");
        icon.setStyle("-fx-font-size: 30px;");
        Label titleLabel = new Label("Actualit\u00e9s Financi\u00e8res");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitleLabel = new Label("Derni\u00e8res actualit\u00e9s bancaires et financi\u00e8res \u2014 Tunisie");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, titleLabel, subtitleLabel);

        VBox contentBox = new VBox(16);
        contentBox.setAlignment(Pos.CENTER);
        contentBox.setStyle("-fx-padding: 24 30;");
        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setPrefSize(40, 40);
        Label loadingLabel = new Label("Chargement des actualit\u00e9s...");
        loadingLabel.setStyle("-fx-text-fill: #64748b; -fx-font-size: 13px;");
        contentBox.getChildren().addAll(spinner, loadingLabel);

        HBox btnBox = new HBox();
        btnBox.setAlignment(Pos.CENTER);
        btnBox.setStyle("-fx-padding: 0 30 20 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 30; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        btnBox.getChildren().add(closeBtn);

        modal.getChildren().addAll(header, contentBox, btnBox);
        overlay.getChildren().add(modal);

        Scene scene = new Scene(overlay, 700, 650);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);

        new Thread(() -> {
            try {
                java.util.List<NewsService.Article> articles = NewsService.getFinancialNews();
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    contentBox.setAlignment(Pos.TOP_LEFT);

                    if (articles.isEmpty()) {
                        Label empty = new Label("Aucune actualit\u00e9 disponible pour le moment.");
                        empty.setStyle("-fx-font-size: 14px; -fx-text-fill: #94a3b8;");
                        contentBox.getChildren().add(empty);
                        return;
                    }

                    VBox newsList = new VBox(12);
                    for (NewsService.Article article : articles) {
                        VBox card = new VBox(8);
                        card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 16; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-cursor: hand;");
                        card.setOnMouseEntered(ev -> card.setStyle("-fx-background-color: #eff6ff; -fx-padding: 16; -fx-background-radius: 12; -fx-border-color: #93c5fd; -fx-border-radius: 12; -fx-cursor: hand;"));
                        card.setOnMouseExited(ev -> card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 16; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12; -fx-cursor: hand;"));
                        card.setOnMouseClicked(ev -> openUrl(article.url));

                        HBox topRow = new HBox(12);
                        topRow.setAlignment(Pos.CENTER_LEFT);
                        Label sourceLabel = new Label("\uD83D\uDCE1 " + article.sourceName);
                        sourceLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #7c3aed; -fx-font-weight: 600;");
                        Region topSpacer = new Region();
                        HBox.setHgrow(topSpacer, Priority.ALWAYS);
                        Label dateLabel = new Label("\uD83D\uDCC5 " + article.publishedAt);
                        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
                        topRow.getChildren().addAll(sourceLabel, topSpacer, dateLabel);

                        Label newsTitleLabel = new Label(article.title);
                        newsTitleLabel.setWrapText(true);
                        newsTitleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

                        Label descLabel = new Label(article.description);
                        descLabel.setWrapText(true);
                        descLabel.setMaxHeight(45);
                        descLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

                        Label linkLabel = new Label("\uD83D\uDD17 Lire l'article complet \u2192");
                        linkLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #2259d6; -fx-font-weight: 600;");

                        card.getChildren().addAll(topRow, newsTitleLabel, descLabel, linkLabel);
                        newsList.getChildren().add(card);
                    }

                    javafx.scene.control.ScrollPane scrollPane = new javafx.scene.control.ScrollPane(newsList);
                    scrollPane.setFitToWidth(true);
                    scrollPane.setPrefHeight(430);
                    scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
                    scrollPane.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);

                    Label poweredBy = new Label("Source: GNews API \u2014 Actualit\u00e9s en temps r\u00e9el");
                    poweredBy.setStyle("-fx-font-size: 10px; -fx-text-fill: #cbd5e1; -fx-padding: 6 0 0 0;");
                    poweredBy.setMaxWidth(Double.MAX_VALUE);
                    poweredBy.setAlignment(Pos.CENTER);

                    contentBox.getChildren().addAll(scrollPane, poweredBy);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    contentBox.getChildren().clear();
                    VBox errorBox = new VBox(10);
                    errorBox.setAlignment(Pos.CENTER);
                    Label errIcon = new Label("\u26A0\uFE0F");
                    errIcon.setStyle("-fx-font-size: 30px;");
                    Label errLabel = new Label("Impossible de charger les actualit\u00e9s.\nV\u00e9rifiez votre connexion internet.");
                    errLabel.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px; -fx-text-alignment: center;");
                    errLabel.setWrapText(true);
                    errorBox.getChildren().addAll(errIcon, errLabel);
                    contentBox.getChildren().add(errorBox);
                });
            }
        }).start();

        dialog.showAndWait();
    }

    private void openUrl(String url) {
        try {
            if (url != null && !url.isEmpty()) {
                java.awt.Desktop.getDesktop().browse(new java.net.URI(url));
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private VBox createAmortStatCard(String title, String value, String color) {
        VBox card = new VBox(4);
        card.setAlignment(Pos.CENTER);
        card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 12 16; -fx-background-radius: 10;");
        card.setPrefWidth(160);
        Label titleLbl = new Label(title);
        titleLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        Label valueLbl = new Label(value);
        valueLbl.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        card.getChildren().addAll(titleLbl, valueLbl);
        return card;
    }

    private Label createTableHeaderCell(String text, double width) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: white;");
        lbl.setPrefWidth(width);
        lbl.setMinWidth(width);
        return lbl;
    }

    private Label createTableCell(String text, double width, boolean isRed) {
        Label lbl = new Label(text);
        String color = isRed ? "#dc2626" : "#334155";
        lbl.setStyle("-fx-font-size: 11px; -fx-text-fill: " + color + ";");
        lbl.setPrefWidth(width);
        lbl.setMinWidth(width);
        return lbl;
    }
}
