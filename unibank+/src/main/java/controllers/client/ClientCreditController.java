package controllers.client;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import models.Contrat;
import models.Credit;
import models.CreditStatus;
import models.Utilisateur;
import services.credit.ContratService;
import services.credit.CreditService;
import services.credit.NewsService;
import utils.CreditUtils;
import utils.ValidationUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class ClientCreditController {

    @FXML private Slider montantSlider;
    @FXML private Slider dureeSlider;
    @FXML private Label montantDisplayLabel;
    @FXML private Label dureeDisplayLabel;
    @FXML private Label tauxDisplayLabel;
    @FXML private Label mensualiteLabel;
    @FXML private Label montantTotalLabel;
    @FXML private Label coutCreditLabel;
    @FXML private TextArea motifDemandeArea;
    @FXML private TextField salaireField;
    @FXML private Label motifErrorLabel;
    @FXML private Label salaireErrorLabel;
    @FXML private Button submitCreditBtn;
    @FXML private Label creditSubmitMessage;
    @FXML private VBox myCreditsContainer;

    private Utilisateur currentUser;
    private CreditService creditService;
    private ContratService contratService;
    private Credit editingCredit = null;

    private static final double TAUX_INTERET = 7.50;
    private static final int CREDITS_PER_PAGE = 2;
    private int currentCreditsPage = 0;
    private List<Credit> allMyCredits = new java.util.ArrayList<>();

    private ClientContratController contratController;

    public void initData(Utilisateur currentUser, CreditService creditService, ContratService contratService) {
        this.currentUser = currentUser;
        this.creditService = creditService;
        this.contratService = contratService;
        this.contratController = new ClientContratController(creditService);
        setupCreditSimulator();
    }

    @FXML
    public void handleRefreshCredits(ActionEvent event) {
        loadMyCredits();
    }

    private void setupCreditSimulator() {
        if (montantSlider != null) {
            montantSlider.valueProperty().addListener((obs, old, val) -> {
                double montant = CreditUtils.roundMontant(val.doubleValue());
                montantDisplayLabel.setText(String.format("%,.0f DT", montant));
                updateSimulation();
            });
        }
        if (dureeSlider != null) {
            dureeSlider.valueProperty().addListener((obs, old, val) -> {
                int annees = val.intValue();
                dureeDisplayLabel.setText(annees + " ans (" + (annees * 12) + " mois)");
                updateSimulation();
            });
        }
        if (tauxDisplayLabel != null) {
            tauxDisplayLabel.setText(String.format("%.2f %%", TAUX_INTERET));
        }
        updateSimulation();
    }

    private void updateSimulation() {
        if (montantSlider == null || dureeSlider == null) return;
        double montant = CreditUtils.roundMontant(montantSlider.getValue());
        int annees = (int) dureeSlider.getValue();
        int mois = annees * 12;

        double mensualite = CreditUtils.calculateMensualite(montant, mois, TAUX_INTERET);
        double montantTotal = CreditUtils.calculateMontantTotal(mensualite, mois);
        double coutCredit = CreditUtils.calculateCoutCredit(montantTotal, montant);

        if (mensualiteLabel != null) mensualiteLabel.setText(String.format("%,.2f DT", mensualite));
        if (montantTotalLabel != null) montantTotalLabel.setText(String.format("%,.2f DT", montantTotal));
        if (coutCreditLabel != null) coutCreditLabel.setText(String.format("%,.2f DT", coutCredit));
    }

    @FXML
    public void handleSubmitCredit(ActionEvent event) {
        clearValidationErrors();
        boolean isValid = true;

        String salaireText = salaireField != null ? salaireField.getText().trim() : "";
        double salaire = 0;

        ValidationUtils.ValidationResult salaireValidation = CreditUtils.validateSalaire(salaireText);
        if (!salaireValidation.isValid()) {
            showFieldError(salaireErrorLabel, salaireValidation.getErrorMessage());
            isValid = false;
        } else {
            salaire = Double.parseDouble(salaireText.trim());
        }

        String motif = motifDemandeArea != null ? motifDemandeArea.getText() : "";
        ValidationUtils.ValidationResult motifValidation = CreditUtils.validateMotif(motif);
        if (!motifValidation.isValid()) {
            showFieldError(motifErrorLabel, motifValidation.getErrorMessage());
            isValid = false;
        }

        double montant = CreditUtils.roundMontant(montantSlider.getValue());
        int annees = (int) dureeSlider.getValue();
        int mois = annees * 12;
        double mensualite = CreditUtils.calculateMensualite(montant, mois, TAUX_INTERET);

        if (isValid && salaire > 0) {
            ValidationUtils.ValidationResult capacityValidation = CreditUtils.validateSalaryCapacity(salaire, mensualite);
            if (!capacityValidation.isValid()) {
                showFieldError(salaireErrorLabel, capacityValidation.getErrorMessage());
                isValid = false;
            }
        }

        if (!isValid) {
            creditSubmitMessage.setText("Veuillez corriger les erreurs ci-dessus.");
            creditSubmitMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
            return;
        }

        if (editingCredit == null && creditService.hasActiveOrPendingCredit(currentUser.getIdUtilisateur())) {
            creditSubmitMessage.setText("Vous avez deja un credit en cours ou en attente. Veuillez attendre sa finalisation.");
            creditSubmitMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
            return;
        }

        final double finalSalaire = salaire;

        if (editingCredit != null) {
            editingCredit.setMontant(montant);
            editingCredit.setTauxInteret(TAUX_INTERET);
            editingCredit.setDureeEnMois(mois);
            editingCredit.setMotifDemande(motif.trim());
            editingCredit.setSalaireMensuel(finalSalaire);
            editingCredit.calculatePayments();

            submitCreditBtn.setDisable(true);
            creditSubmitMessage.setText("Modification en cours...");
            creditSubmitMessage.setStyle("-fx-text-fill: #2259d6; -fx-font-size: 13px;");

            Credit creditToUpdate = editingCredit;
            new Thread(() -> {
                boolean success = creditService.updateCreditRequest(creditToUpdate);
                Platform.runLater(() -> {
                    submitCreditBtn.setDisable(false);
                    if (success) {
                        creditSubmitMessage.setText("Demande modifiee avec succes !");
                        creditSubmitMessage.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-font-weight: 600;");
                        resetCreditForm();
                        loadMyCredits();
                    } else {
                        creditSubmitMessage.setText("Erreur lors de la modification. Veuillez reessayer.");
                        creditSubmitMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    }
                });
            }).start();
        } else {
            Credit credit = new Credit();
            credit.setIdClient(currentUser.getIdUtilisateur());
            credit.setMontant(montant);
            credit.setTauxInteret(TAUX_INTERET);
            credit.setDureeEnMois(mois);
            credit.setMotifDemande(motif.trim());
            credit.setSalaireMensuel(finalSalaire);
            credit.calculatePayments();

            submitCreditBtn.setDisable(true);
            creditSubmitMessage.setText("Envoi en cours...");
            creditSubmitMessage.setStyle("-fx-text-fill: #2259d6; -fx-font-size: 13px;");

            new Thread(() -> {
                boolean success = creditService.createCreditRequest(credit);
                Platform.runLater(() -> {
                    submitCreditBtn.setDisable(false);
                    if (success) {
                        creditSubmitMessage.setText("Demande soumise avec succes ! Vous serez notifie par email.");
                        creditSubmitMessage.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-font-weight: 600;");
                        resetCreditForm();
                        loadMyCredits();
                    } else {
                        creditSubmitMessage.setText("Erreur lors de la soumission. Veuillez reessayer.");
                        creditSubmitMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                    }
                });
            }).start();
        }
    }

    private void clearValidationErrors() {
        Label[] errorLabels = {salaireErrorLabel, motifErrorLabel};
        for (Label l : errorLabels) {
            if (l != null) {
                l.setVisible(false);
                l.setManaged(false);
            }
        }
        if (creditSubmitMessage != null) creditSubmitMessage.setText("");
    }

    private void showFieldError(Label label, String message) {
        if (label != null) {
            label.setText(message);
            label.setVisible(true);
            label.setManaged(true);
        }
    }

    private void resetCreditForm() {
        editingCredit = null;
        if (motifDemandeArea != null) motifDemandeArea.clear();
        if (salaireField != null) salaireField.clear();
        if (tauxDisplayLabel != null) tauxDisplayLabel.setText(String.format("%.2f %%", TAUX_INTERET));
        clearValidationErrors();
    }

    private void handleModifyCredit(Credit credit) {
        editingCredit = credit;
        montantSlider.setValue(credit.getMontant());
        dureeSlider.setValue(credit.getDureeEnMois() / 12.0);
        if (salaireField != null) salaireField.setText(String.valueOf(credit.getSalaireMensuel()));
        if (motifDemandeArea != null) motifDemandeArea.setText(credit.getMotifDemande());
        creditSubmitMessage.setText("Mode modification - Credit #CRD-" + String.format("%06d", credit.getIdCredit()));
        creditSubmitMessage.setStyle("-fx-text-fill: #d97706; -fx-font-size: 13px; -fx-font-weight: 600;");
    }

    private void handleCancelCredit(Credit credit) {
        Alert confirmDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmDialog.setTitle("Annuler la demande");
        confirmDialog.setHeaderText("Annuler la demande de credit ?");
        confirmDialog.setContentText("Etes-vous sur de vouloir annuler la demande CRD-" + String.format("%06d", credit.getIdCredit()) + " de " + String.format("%,.2f DT", credit.getMontant()) + " ?");
        confirmDialog.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                new Thread(() -> {
                    boolean success = creditService.cancelCredit(credit.getIdCredit(), currentUser.getIdUtilisateur());
                    Platform.runLater(() -> {
                        if (success) {
                            creditSubmitMessage.setText("Demande annulee avec succes.");
                            creditSubmitMessage.setStyle("-fx-text-fill: #059669; -fx-font-size: 13px; -fx-font-weight: 600;");
                            loadMyCredits();
                        } else {
                            creditSubmitMessage.setText("Erreur lors de l'annulation.");
                            creditSubmitMessage.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 13px;");
                        }
                    });
                }).start();
            }
        });
    }

    public void loadMyCredits() {
        if (myCreditsContainer == null) return;
        new Thread(() -> {
            List<Credit> credits = creditService.getCreditsForClient(currentUser.getIdUtilisateur());
            Platform.runLater(() -> {
                allMyCredits = credits;
                currentCreditsPage = 0;
                renderCreditsPage();
            });
        }).start();
    }

    private void renderCreditsPage() {
        myCreditsContainer.getChildren().clear();
        if (allMyCredits.isEmpty()) {
            VBox emptyBox = new VBox(15);
            emptyBox.setAlignment(Pos.CENTER);
            emptyBox.setPadding(new Insets(40));
            Label emptyIcon = new Label("\uD83D\uDCE5");
            emptyIcon.setStyle("-fx-font-size: 45px;");
            Label emptyText = new Label("Aucune demande de credit");
            emptyText.setStyle("-fx-font-size: 15px; -fx-text-fill: #94a3b8;");
            emptyBox.getChildren().addAll(emptyIcon, emptyText);
            myCreditsContainer.getChildren().add(emptyBox);
            return;
        }

        int totalPages = (int) Math.ceil((double) allMyCredits.size() / CREDITS_PER_PAGE);
        if (currentCreditsPage >= totalPages) currentCreditsPage = totalPages - 1;
        if (currentCreditsPage < 0) currentCreditsPage = 0;

        int start = currentCreditsPage * CREDITS_PER_PAGE;
        int end = Math.min(start + CREDITS_PER_PAGE, allMyCredits.size());

        for (int i = start; i < end; i++) {
            myCreditsContainer.getChildren().add(createCreditCard(allMyCredits.get(i)));
        }

        if (totalPages > 1) {
            HBox paginationBar = new HBox(12);
            paginationBar.setAlignment(Pos.CENTER);
            paginationBar.setStyle("-fx-padding: 15 0 5 0;");

            Button prevBtn = new Button("\u2190 Precedent");
            prevBtn.setStyle("-fx-background-color: " + (currentCreditsPage > 0 ? "#2259d6" : "#e2e8f0") + "; -fx-text-fill: " + (currentCreditsPage > 0 ? "white" : "#94a3b8") + "; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
            prevBtn.setDisable(currentCreditsPage == 0);
            prevBtn.setOnAction(e -> { currentCreditsPage--; renderCreditsPage(); });

            Label pageInfo = new Label("Page " + (currentCreditsPage + 1) + " / " + totalPages);
            pageInfo.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #475569;");

            Button nextBtn = new Button("Suivant \u2192");
            nextBtn.setStyle("-fx-background-color: " + (currentCreditsPage < totalPages - 1 ? "#2259d6" : "#e2e8f0") + "; -fx-text-fill: " + (currentCreditsPage < totalPages - 1 ? "white" : "#94a3b8") + "; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
            nextBtn.setDisable(currentCreditsPage >= totalPages - 1);
            nextBtn.setOnAction(e -> { currentCreditsPage++; renderCreditsPage(); });

            paginationBar.getChildren().addAll(prevBtn, pageInfo, nextBtn);
            myCreditsContainer.getChildren().add(paginationBar);
        }
    }

    private Node createCreditCard(Credit credit) {
        VBox card = new VBox(12);
        card.setStyle("-fx-background-color: #f8fafc; -fx-padding: 20; -fx-background-radius: 12; -fx-border-color: #e2e8f0; -fx-border-radius: 12;");

        HBox topRow = new HBox(15);
        topRow.setAlignment(Pos.CENTER_LEFT);

        VBox amountBox = new VBox(2);
        HBox.setHgrow(amountBox, Priority.ALWAYS);
        Label amountLabel = new Label(String.format("%,.2f DT", credit.getMontant()));
        amountLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label refLabel = new Label("Ref: CRD-" + String.format("%06d", credit.getIdCredit()));
        refLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
        amountBox.getChildren().addAll(amountLabel, refLabel);

        Label statusBadge = new Label(CreditUtils.getClientStatusText(credit.getStatut()));
        statusBadge.setStyle(CreditUtils.getClientStatusStyle(credit.getStatut()));
        topRow.getChildren().addAll(amountBox, statusBadge);

        HBox detailsRow = new HBox(20);
        detailsRow.setAlignment(Pos.CENTER_LEFT);
        detailsRow.getChildren().addAll(
                createDetailItem("Mensualite", String.format("%,.2f DT", credit.getMensualite())),
                createDetailItem("Duree", credit.getDureeEnMois() + " mois"),
                createDetailItem("Taux", String.format("%.2f%%", credit.getTauxEffectif())),
                createDetailItem("Total", String.format("%,.2f DT", credit.getMontantTotal()))
        );

        HBox extraRow = new HBox(20);
        extraRow.setAlignment(Pos.CENTER_LEFT);
        extraRow.getChildren().add(createDetailItem("Salaire", String.format("%,.2f DT", credit.getSalaireMensuel())));

        if (credit.getStatut() == CreditStatus.CONTRACT_PENDING || credit.getStatut() == CreditStatus.ACTIVE) {
            if (credit.getTypeContrat() != null) {
                extraRow.getChildren().addAll(
                        createDetailItem("Contrat", credit.getTypeContrat().getDisplayName()),
                        createDetailItem("Date prise", credit.getDatePrise() != null ? credit.getDatePrise().toString() : "N/A"),
                        createDetailItem("Debut paiement", credit.getDateDebutPaiement() != null ? credit.getDateDebutPaiement().toString() : "N/A")
                );
            }
        }

        String dateStr = credit.getDateCreation() != null ?
                credit.getDateCreation().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) : "-";
        Label dateLabel = new Label("Soumis le: " + dateStr);
        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");

        card.getChildren().addAll(topRow, detailsRow, extraRow, dateLabel);

        // Amortization & Currency buttons (for all non-cancelled credits)
        if (credit.getStatut() != CreditStatus.CANCELLED) {
            HBox toolsRow = new HBox(8);
            toolsRow.setAlignment(Pos.CENTER_LEFT);
            toolsRow.setStyle("-fx-padding: 2 0 0 0;");

            Button amortBtn = new Button();
            HBox amortGraphic = new HBox(5);
            amortGraphic.setAlignment(Pos.CENTER);
            Label amortIcon = new Label("\uD83D\uDCC5");
            amortIcon.setStyle("-fx-font-size: 11px;");
            Label amortText = new Label("Tableau d'amortissement");
            amortText.setStyle("-fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600;");
            amortGraphic.getChildren().addAll(amortIcon, amortText);
            amortBtn.setGraphic(amortGraphic);
            amortBtn.setStyle("-fx-background-color: #0891b2; -fx-padding: 7 14; -fx-background-radius: 7; -fx-cursor: hand;");
            amortBtn.setOnAction(e -> showAmortizationPopup(credit));

            toolsRow.getChildren().add(amortBtn);
            card.getChildren().add(toolsRow);
        }

        if (credit.getStatut() == CreditStatus.PENDING) {
            HBox actionRow = new HBox(10);
            actionRow.setAlignment(Pos.CENTER_LEFT);
            actionRow.setStyle("-fx-padding: 5 0 0 0;");

            Button modifyBtn = new Button();
            HBox modifyGraphic = new HBox(6);
            modifyGraphic.setAlignment(Pos.CENTER);
            Label modIcon = new Label("✏️");
            modIcon.setStyle("-fx-font-size: 12px;");
            Label modText = new Label("Modifier");
            modText.setStyle("-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 600;");
            modifyGraphic.getChildren().addAll(modIcon, modText);
            modifyBtn.setGraphic(modifyGraphic);
            modifyBtn.setStyle("-fx-background-color: #d97706; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
            modifyBtn.setOnAction(e -> handleModifyCredit(credit));

            Button cancelBtn = new Button();
            HBox cancelGraphic = new HBox(6);
            cancelGraphic.setAlignment(Pos.CENTER);
            Label canIcon = new Label("❌");
            canIcon.setStyle("-fx-font-size: 12px;");
            Label canText = new Label("Annuler");
            canText.setStyle("-fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 600;");
            cancelGraphic.getChildren().addAll(canIcon, canText);
            cancelBtn.setGraphic(cancelGraphic);
            cancelBtn.setStyle("-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-size: 12px; -fx-font-weight: 600; -fx-padding: 8 16; -fx-background-radius: 8; -fx-cursor: hand;");
            cancelBtn.setOnAction(e -> handleCancelCredit(credit));

            actionRow.getChildren().addAll(modifyBtn, cancelBtn);
            card.getChildren().add(actionRow);
        }

        if (credit.getStatut() == CreditStatus.APPROVED && credit.getTypeContrat() == null) {
            HBox contractActionRow = new HBox(10);
            contractActionRow.setAlignment(Pos.CENTER_LEFT);
            contractActionRow.setStyle("-fx-padding: 5 0 0 0;");

            VBox infoBox = new VBox(6);
            infoBox.setStyle("-fx-background-color: #dbeafe; -fx-padding: 12; -fx-background-radius: 8; -fx-border-color: #93c5fd; -fx-border-radius: 8;");
            Label infoLabel = new Label("Votre demande a ete approuvee ! Veuillez choisir votre type de contrat pour continuer.");
            infoLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #1e40af; -fx-wrap-text: true;");
            infoLabel.setWrapText(true);
            infoBox.getChildren().add(infoLabel);

            Button contractBtn = new Button();
            HBox contractGraphic = new HBox(6);
            contractGraphic.setAlignment(Pos.CENTER);
            Label contractIcon = new Label("\uD83D\uDCDD");
            contractIcon.setStyle("-fx-font-size: 13px;");
            Label contractText = new Label("Choisir votre contrat");
            contractText.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: 600;");
            contractGraphic.getChildren().addAll(contractIcon, contractText);
            contractBtn.setGraphic(contractGraphic);
            contractBtn.setStyle("-fx-background-color: linear-gradient(to right, #7c3aed, #a855f7); -fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;");
            contractBtn.setOnAction(e -> {
                contratController.showContractDialog(credit, this::loadMyCredits);
            });

            card.getChildren().addAll(infoBox, contractBtn);
        }

        if (credit.getStatut() == CreditStatus.CONTRACT_PENDING) {
            HBox waitBox = new HBox(8);
            waitBox.setAlignment(Pos.CENTER_LEFT);
            waitBox.setStyle("-fx-background-color: #f3e8ff; -fx-padding: 10; -fx-background-radius: 8; -fx-border-color: #d8b4fe; -fx-border-radius: 8;");
            Label waitIcon = new Label("\uD83D\uDCCB");
            waitIcon.setStyle("-fx-font-size: 12px;");
            Label waitText = new Label("Contrat soumis - En attente de finalisation par l'administration.");
            waitText.setStyle("-fx-font-size: 12px; -fx-text-fill: #7c3aed; -fx-font-weight: 600;");
            waitText.setWrapText(true);
            HBox.setHgrow(waitText, Priority.ALWAYS);
            waitBox.getChildren().addAll(waitIcon, waitText);
            card.getChildren().add(waitBox);
        }

        if (credit.getStatut() == CreditStatus.REJECTED && credit.getMotifRejet() != null) {
            HBox rejectBox = new HBox(8);
            rejectBox.setAlignment(Pos.CENTER_LEFT);
            rejectBox.setStyle("-fx-background-color: #fee2e2; -fx-padding: 10; -fx-background-radius: 8;");
            Label rejectIcon = new Label("\u274C");
            rejectIcon.setStyle("-fx-font-size: 12px;");
            Label rejectText = new Label("Motif: " + credit.getMotifRejet());
            rejectText.setStyle("-fx-font-size: 12px; -fx-text-fill: #dc2626;");
            rejectText.setWrapText(true);
            HBox.setHgrow(rejectText, Priority.ALWAYS);
            rejectBox.getChildren().addAll(rejectIcon, rejectText);
            card.getChildren().add(rejectBox);
        }

        if (credit.getStatut() == CreditStatus.ACTIVE && credit.getContractPath() != null) {
            VBox contratBox = new VBox(10);
            contratBox.setStyle("-fx-background-color: #f0fdf4; -fx-padding: 15; -fx-background-radius: 10; -fx-border-color: #bbf7d0; -fx-border-radius: 10;");

            HBox contratHeader = new HBox(8);
            contratHeader.setAlignment(Pos.CENTER_LEFT);
            Label contratIcon = new Label("\uD83D\uDCC4");
            contratIcon.setStyle("-fx-font-size: 16px;");
            Label contratTitle = new Label("Votre Contrat");
            contratTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #16a34a;");
            contratHeader.getChildren().addAll(contratIcon, contratTitle);

            Contrat contrat = contratService.getContratByCredit(credit.getIdCredit());

            VBox contratInfo = new VBox(4);
            if (contrat != null) {
                Label numContrat = new Label("N Contrat: " + contrat.getNumeroContrat());
                numContrat.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");

                HBox datesRow = new HBox(20);
                datesRow.setAlignment(Pos.CENTER_LEFT);
                Label debut = new Label("Debut: " + (contrat.getDateDebut() != null ? contrat.getDateDebut().toString() : "N/A"));
                debut.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                Label fin = new Label("Fin: " + (contrat.getDateFin() != null ? contrat.getDateFin().toString() : "N/A"));
                fin.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                datesRow.getChildren().addAll(debut, fin);

                HBox amountsRow = new HBox(20);
                amountsRow.setAlignment(Pos.CENTER_LEFT);
                Label totalContrat = new Label("Total: " + String.format("%,.2f DT", contrat.getMontantTotal()));
                totalContrat.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                Label mensContrat = new Label("Mensualite: " + String.format("%,.2f DT", contrat.getMensualite()));
                mensContrat.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
                amountsRow.getChildren().addAll(totalContrat, mensContrat);

                contratInfo.getChildren().addAll(numContrat, datesRow, amountsRow);
            }

            Button downloadBtn = new Button();
            HBox downloadGraphic = new HBox(8);
            downloadGraphic.setAlignment(Pos.CENTER);
            Label dlIcon = new Label("\uD83D\uDCC4");
            dlIcon.setStyle("-fx-font-size: 13px;");
            Label dlText = new Label("Voir le contrat");
            dlText.setStyle("-fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: 600;");
            downloadGraphic.getChildren().addAll(dlIcon, dlText);
            downloadBtn.setGraphic(downloadGraphic);
            downloadBtn.setStyle("-fx-background-color: linear-gradient(to right, #2259d6, #2c83fe); -fx-text-fill: white; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 20; -fx-background-radius: 8; -fx-cursor: hand;");
            downloadBtn.setOnAction(e -> CreditUtils.openContractUrl(credit.getContractPath()));

            contratBox.getChildren().addAll(contratHeader, contratInfo, downloadBtn);
            card.getChildren().add(contratBox);
        }

        return card;
    }

    private VBox createDetailItem(String label, String value) {
        VBox item = new VBox(2);
        Label labelNode = new Label(label);
        labelNode.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label valueNode = new Label(value);
        valueNode.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1e293b;");
        item.getChildren().addAll(labelNode, valueNode);
        return item;
    }

    // ==================== AMORTIZATION SCHEDULE POPUP ====================
    private void showAmortizationPopup(Credit credit) {
        Stage dialog = new Stage();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.APPLICATION_MODAL);

        VBox overlay = new VBox();
        overlay.setAlignment(Pos.CENTER);
        overlay.setStyle("-fx-background-color: rgba(0,0,0,0.4);");

        VBox modal = new VBox(0);
        modal.setMaxWidth(820);
        modal.setMaxHeight(650);
        modal.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.2), 25, 0, 0, 8);");

        // Header
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setStyle("-fx-background-color: linear-gradient(to bottom right, #0891b2, #06b6d4); -fx-padding: 22 30; -fx-background-radius: 16 16 0 0;");
        Label icon = new Label("\uD83D\uDCC5");
        icon.setStyle("-fx-font-size: 30px;");
        Label title = new Label("Tableau d'Amortissement");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitle = new Label(String.format("Cr\u00e9dit CRD-%06d \u2014 %,.2f DT sur %d mois \u00e0 %.2f%%",
                credit.getIdCredit(), credit.getMontant(), credit.getDureeEnMois(), credit.getTauxEffectif()));
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, title, subtitle);

        // Summary cards
        HBox summaryRow = new HBox(10);
        summaryRow.setAlignment(Pos.CENTER);
        summaryRow.setStyle("-fx-padding: 18 30 0 30;");
        double coutCredit = credit.getMontantTotal() - credit.getMontant();
        summaryRow.getChildren().addAll(
            createAmortStatCard("Capital emprunt\u00e9", String.format("%,.2f DT", credit.getMontant()), "#2259d6"),
            createAmortStatCard("Co\u00fbt du cr\u00e9dit", String.format("%,.2f DT", coutCredit), "#dc2626"),
            createAmortStatCard("Total \u00e0 rembourser", String.format("%,.2f DT", credit.getMontantTotal()), "#16a34a"),
            createAmortStatCard("Mensualit\u00e9", String.format("%,.2f DT", credit.getMensualite()), "#7c3aed")
        );

        // Table
        List<CreditUtils.AmortizationRow> schedule = CreditUtils.generateAmortizationSchedule(
                credit.getMontant(), credit.getDureeEnMois(), credit.getTauxEffectif());

        // Table header
        HBox tableHeader = new HBox(0);
        tableHeader.setAlignment(Pos.CENTER_LEFT);
        tableHeader.setStyle("-fx-background-color: #1e293b; -fx-padding: 10 16; -fx-background-radius: 8 8 0 0;");
        tableHeader.getChildren().addAll(
            createTableHeaderCell("Mois", 55),
            createTableHeaderCell("Mensualit\u00e9", 115),
            createTableHeaderCell("Capital", 115),
            createTableHeaderCell("Int\u00e9r\u00eats", 115),
            createTableHeaderCell("Capital restant", 130),
            createTableHeaderCell("Capital rembours\u00e9", 130)
        );

        VBox tableBody = new VBox(0);
        for (CreditUtils.AmortizationRow row : schedule) {
            boolean isEven = row.month % 2 == 0;
            HBox rowBox = new HBox(0);
            rowBox.setAlignment(Pos.CENTER_LEFT);
            String bgColor = isEven ? "#f8fafc" : "white";
            rowBox.setStyle("-fx-padding: 8 16; -fx-background-color: " + bgColor + ";");
            rowBox.getChildren().addAll(
                createTableCell(String.valueOf(row.month), 55, "-fx-font-weight: 600; -fx-text-fill: #1e293b;"),
                createTableCell(String.format("%,.2f", row.mensualite), 115, "-fx-text-fill: #475569;"),
                createTableCell(String.format("%,.2f", row.partCapital), 115, "-fx-text-fill: #2259d6; -fx-font-weight: 500;"),
                createTableCell(String.format("%,.2f", row.partInteret), 115, "-fx-text-fill: #dc2626;"),
                createTableCell(String.format("%,.2f", row.capitalRestant), 130, "-fx-text-fill: #475569;"),
                createTableCell(String.format("%,.2f", row.capitalRembourse), 130, "-fx-text-fill: #16a34a; -fx-font-weight: 500;")
            );
            tableBody.getChildren().add(rowBox);
        }

        ScrollPane scrollPane = new ScrollPane(tableBody);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: #e2e8f0;");
        scrollPane.setPrefHeight(320);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        VBox tableBox = new VBox(0);
        tableBox.setStyle("-fx-padding: 18 30;");
        tableBox.getChildren().addAll(tableHeader, scrollPane);

        // Close button
        HBox btnBox = new HBox(12);
        btnBox.setAlignment(Pos.CENTER_RIGHT);
        btnBox.setStyle("-fx-padding: 0 30 20 30;");
        Button closeBtn = new Button("Fermer");
        closeBtn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #64748b; -fx-font-size: 13px; -fx-font-weight: 600; -fx-padding: 10 24; -fx-background-radius: 8; -fx-cursor: hand;");
        closeBtn.setOnAction(e -> dialog.close());
        btnBox.getChildren().add(closeBtn);

        modal.getChildren().addAll(header, summaryRow, tableBox, btnBox);
        overlay.getChildren().add(modal);
        overlay.setOnMouseClicked(e -> { if (e.getTarget() == overlay) dialog.close(); });

        Scene scene = new Scene(overlay, 880, 680);
        scene.setFill(Color.TRANSPARENT);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private VBox createAmortStatCard(String label, String value, String color) {
        VBox card = new VBox(3);
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(170);
        card.setStyle("-fx-background-color: white; -fx-padding: 12 10; -fx-background-radius: 10; -fx-border-color: #e2e8f0; -fx-border-radius: 10;");
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + color + ";");
        Label nameLabel = new Label(label);
        nameLabel.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8; -fx-font-weight: 500;");
        card.getChildren().addAll(valueLabel, nameLabel);
        return card;
    }

    private Label createTableHeaderCell(String text, double width) {
        Label label = new Label(text);
        label.setPrefWidth(width);
        label.setMinWidth(width);
        label.setStyle("-fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: 600;");
        return label;
    }

    private Label createTableCell(String text, double width, String extraStyle) {
        Label label = new Label(text);
        label.setPrefWidth(width);
        label.setMinWidth(width);
        label.setStyle("-fx-font-size: 11px; " + extraStyle);
        return label;
    }

    // ==================== FINANCIAL NEWS POPUP ====================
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
        Label title = new Label("Actualit\u00e9s Financi\u00e8res");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: white;");
        Label subtitle = new Label("Derni\u00e8res actualit\u00e9s bancaires et financi\u00e8res");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: rgba(255,255,255,0.85);");
        header.getChildren().addAll(icon, title, subtitle);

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
                        Region spacer = new Region();
                        HBox.setHgrow(spacer, Priority.ALWAYS);
                        Label dateLabel = new Label("\uD83D\uDCC5 " + article.publishedAt);
                        dateLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #94a3b8;");
                        topRow.getChildren().addAll(sourceLabel, spacer, dateLabel);

                        Label titleLabel = new Label(article.title);
                        titleLabel.setWrapText(true);
                        titleLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

                        Label descLabel = new Label(article.description);
                        descLabel.setWrapText(true);
                        descLabel.setMaxHeight(45);
                        descLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

                        Label linkLabel = new Label("\uD83D\uDD17 Lire l'article complet \u2192");
                        linkLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #2259d6; -fx-font-weight: 600;");

                        card.getChildren().addAll(topRow, titleLabel, descLabel, linkLabel);
                        newsList.getChildren().add(card);
                    }

                    ScrollPane scrollPane = new ScrollPane(newsList);
                    scrollPane.setFitToWidth(true);
                    scrollPane.setPrefHeight(430);
                    scrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent; -fx-border-color: transparent;");
                    scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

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
}
